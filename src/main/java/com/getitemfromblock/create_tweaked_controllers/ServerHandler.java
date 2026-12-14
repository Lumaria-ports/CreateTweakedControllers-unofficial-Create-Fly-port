package com.getitemfromblock.create_tweaked_controllers;

import com.zurrtum.create.Create;
import com.zurrtum.create.catnip.data.Couple;
import com.zurrtum.create.content.redstone.link.IRedstoneLinkable;
import com.zurrtum.create.content.redstone.link.RedstoneLinkNetworkHandler.Frequency;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.ItemStack;

import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.UUID;

/** Keeps a short-lived redstone link transmitter for every channel a player is driving. */
public class ServerHandler {
    private static final int TIMEOUT = 30;
    private static final Map<ServerLevel, Map<UUID, Map<Couple<Frequency>, Entry>>> ACTIVE = new HashMap<>();

    /** Forget everything when a server stops, so nothing carries into the next world. */
    public static void clear() {
        ACTIVE.clear();
    }

    public static void tick(ServerLevel level) {
        var players = ACTIVE.get(level);
        if (players == null)
            return;
        players.values().removeIf(channels -> {
            channels.values().removeIf(entry -> {
                if (--entry.timeout > 0)
                    return false;
                Create.REDSTONE_LINK_NETWORK_HANDLER.removeFromNetwork(level, entry);
                return true;
            });
            return channels.isEmpty();
        });
    }

    /**
     * Channels 0-14 are buttons (strength 0 or 15). Channels 15-24 are axis directions: sticks are packed as sign
     * and magnitude in 5 bits, triggers as 4 bits. Channels sharing a frequency send the strongest of them.
     */
    public static void receive(ServerLevel level, BlockPos pos, UUID user, ItemStack controller, short buttons,
        int axes) {
        Map<Couple<Frequency>, Integer> wanted = new LinkedHashMap<>();
        for (int i = 0; i < TweakedControllerItem.CHANNELS; i++)
            wanted.merge(TweakedControllerItem.toFrequency(controller, i), strength(i, buttons, axes), Math::max);
        apply(level, pos, user, wanted);
    }

    private static int strength(int channel, short buttons, int axes) {
        if (channel < 15)
            return (buttons & 1 << channel) != 0 ? 15 : 0;
        int i = channel - 15;
        if (i >= 8)
            return axes >>> (i == 8 ? 20 : 24) & 0xf;
        int axis = axes >>> (i / 2 * 5) & 0x1f;
        return (i % 2 == 1) == ((axis & 0x10) != 0) ? axis & 0xf : 0;
    }

    private static void apply(ServerLevel level, BlockPos pos, UUID user, Map<Couple<Frequency>, Integer> wanted) {
        var channels = ACTIVE.computeIfAbsent(level, $ -> new HashMap<>())
            .computeIfAbsent(user, $ -> new HashMap<>());
        wanted.forEach((key, strength) -> {
            // Unbound channels would all share the empty frequency
            if (key.getFirst().getStack().isEmpty() && key.getSecond().getStack().isEmpty())
                return;
            Entry entry = channels.get(key);
            if (entry == null) {
                if (strength == 0)
                    return;
                entry = new Entry(pos, key, strength);
                channels.put(key, entry);
                Create.REDSTONE_LINK_NETWORK_HANDLER.addToNetwork(level, entry);
                return;
            }
            entry.pos = pos;
            entry.strength = strength;
            entry.timeout = TIMEOUT;
            Create.REDSTONE_LINK_NETWORK_HANDLER.updateNetworkOf(level, entry);
        });
    }

    /** One frequency a player is transmitting on. */
    private static class Entry implements IRedstoneLinkable {
        private final Couple<Frequency> key;
        private BlockPos pos;
        private int strength;
        private int timeout = TIMEOUT;

        private Entry(BlockPos pos, Couple<Frequency> key, int strength) {
            this.pos = pos;
            this.key = key;
            this.strength = strength;
        }

        @Override
        public int getTransmittedStrength() {
            return isAlive() ? strength : 0;
        }

        @Override
        public boolean isAlive() {
            return timeout > 0;
        }

        @Override
        public BlockPos getLocation() {
            return pos;
        }

        @Override
        public void setReceivedStrength(int power) {
        }

        @Override
        public boolean isListening() {
            return false;
        }

        @Override
        public Couple<Frequency> getNetworkKey() {
            return key;
        }
    }
}
