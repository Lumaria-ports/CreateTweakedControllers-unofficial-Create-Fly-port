package com.getitemfromblock.create_tweaked_controllers;

import com.zurrtum.create.catnip.data.Couple;
import com.zurrtum.create.content.redstone.link.RedstoneLinkNetworkHandler.Frequency;
import com.zurrtum.create.content.redstone.link.ServerLinkBehaviour;
import com.zurrtum.create.api.behaviour.BlockEntityBehaviour;
import com.zurrtum.create.foundation.item.ItemHelper;
import com.zurrtum.create.infrastructure.items.ItemStackHandler;
import io.netty.buffer.ByteBuf;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.core.BlockPos;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;

import java.util.Optional;

public class Packets {
    /** Gamepad state: buttons as bits, axes packed. A position means "from a lectern". */
    public record Input(short buttons, int axes, Optional<BlockPos> lectern) implements CustomPacketPayload {
        public static final Type<Input> TYPE = new Type<>(TweakedControllers.id("input"));
        public static final StreamCodec<ByteBuf, Input> CODEC = StreamCodec.composite(
            ByteBufCodecs.SHORT, Input::buttons,
            ByteBufCodecs.INT, Input::axes,
            ByteBufCodecs.optional(BlockPos.STREAM_CODEC), Input::lectern,
            Input::new);

        @Override
        public Type<Input> type() {
            return TYPE;
        }
    }

    public record Bind(int channel, BlockPos link) implements CustomPacketPayload {
        public static final Type<Bind> TYPE = new Type<>(TweakedControllers.id("bind"));
        public static final StreamCodec<ByteBuf, Bind> CODEC = StreamCodec.composite(
            ByteBufCodecs.VAR_INT, Bind::channel,
            BlockPos.STREAM_CODEC, Bind::link,
            Bind::new);

        @Override
        public Type<Bind> type() {
            return TYPE;
        }
    }

    public record StopLectern(BlockPos pos) implements CustomPacketPayload {
        public static final Type<StopLectern> TYPE = new Type<>(TweakedControllers.id("stop_lectern"));
        public static final StreamCodec<ByteBuf, StopLectern> CODEC =
            BlockPos.STREAM_CODEC.map(StopLectern::new, StopLectern::pos);

        @Override
        public Type<StopLectern> type() {
            return TYPE;
        }
    }

    public static void register() {
        PayloadTypeRegistry.serverboundPlay().register(Input.TYPE, Input.CODEC);
        PayloadTypeRegistry.serverboundPlay().register(Bind.TYPE, Bind.CODEC);
        PayloadTypeRegistry.serverboundPlay().register(StopLectern.TYPE, StopLectern.CODEC);
        ServerPlayNetworking.registerGlobalReceiver(Input.TYPE, (packet, context) -> input(context.player(), packet));
        ServerPlayNetworking.registerGlobalReceiver(Bind.TYPE, (packet, context) -> bind(context.player(), packet));
        ServerPlayNetworking.registerGlobalReceiver(StopLectern.TYPE, (packet, context) -> {
            ServerPlayer player = context.player();
            if (player.level().isLoaded(packet.pos())
                && player.level().getBlockEntity(packet.pos()) instanceof TweakedLecternBlockEntity be)
                be.tryStopUsing(player);
        });
    }

    public static void input(ServerPlayer player, Input packet) {
        if (player.isSpectator())
            return;
        if (packet.lectern().isPresent()) {
            BlockPos pos = packet.lectern().get();
            if (player.level().isLoaded(pos)
                && player.level().getBlockEntity(pos) instanceof TweakedLecternBlockEntity be && be.isUsedBy(player))
                drive(player, be.getController(), packet);
            return;
        }
        held(player).ifPresent(stack -> drive(player, stack, packet));
    }

    private static void drive(ServerPlayer player, ItemStack controller, Input packet) {
        ServerHandler.receive(player.level(), player.blockPosition(), player.getUUID(), controller, packet.buttons(),
            packet.axes());
    }

    private static Optional<ItemStack> held(ServerPlayer player) {
        ItemStack stack = player.getMainHandItem();
        return stack.is(TweakedControllers.CONTROLLER) ? Optional.of(stack) : Optional.empty();
    }

    public static void bind(ServerPlayer player, Bind packet) {
        if (player.isSpectator() || packet.channel() < 0 || packet.channel() >= TweakedControllerItem.CHANNELS
            || !player.level().isLoaded(packet.link()))
            return;
        held(player).ifPresent(stack -> {
            ServerLinkBehaviour link =
                BlockEntityBehaviour.get(player.level(), packet.link(), ServerLinkBehaviour.TYPE);
            if (link == null)
                return;
            ItemStackHandler items = TweakedControllerItem.getFrequencyItems(stack);
            Couple<Frequency> key = link.getNetworkKey();
            items.setItem(packet.channel() * 2, key.getFirst().getStack().copy());
            items.setItem(packet.channel() * 2 + 1, key.getSecond().getStack().copy());
            stack.set(TweakedControllers.ITEMS_COMPONENT, ItemHelper.containerContentsFromHandler(items));
        });
    }
}
