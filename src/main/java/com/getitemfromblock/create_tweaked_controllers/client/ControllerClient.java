package com.getitemfromblock.create_tweaked_controllers.client;

import com.getitemfromblock.create_tweaked_controllers.Packets;
import com.getitemfromblock.create_tweaked_controllers.TweakedControllers;
import com.getitemfromblock.create_tweaked_controllers.TweakedLecternBlockEntity;
import com.mojang.blaze3d.platform.InputConstants;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Options;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;

import java.util.Optional;

public class ControllerClient {
    private enum Mode { IDLE, ACTIVE, BIND }

    private static final int PACKET_RATE = 5;
    private static Mode mode = Mode.IDLE;
    private static BlockPos lectern;
    private static BlockPos link;
    private static short lastButtons;
    private static int lastAxes;
    private static int cooldown;
    /** Set after entering bind mode until every input is released. */
    private static boolean waitForRelease;

    public static void toggle() {
        if (mode != Mode.IDLE) {
            stop();
            return;
        }
        mode = Mode.ACTIVE;
        status(Component.translatableWithFallback("create_tweaked_controllers.status.active",
            "Controller active (Esc to stop)"));
    }

    public static void toggleBind(BlockPos pos) {
        if (mode != Mode.IDLE) {
            stop();
            return;
        }
        mode = Mode.BIND;
        link = pos;
        waitForRelease = true;
        status(Component.translatable("create_tweaked_controllers.tweaked_linked_controller.press_keybind"));
    }

    public static void lecternTick(TweakedLecternBlockEntity be) {
        LocalPlayer player = Minecraft.getInstance().player;
        if (player == null || be.getLevel() != player.level())
            return;
        boolean mine = player.getUUID().equals(be.user);
        if (mine && !player.getUUID().equals(be.prevUser) && mode == Mode.IDLE) {
            mode = Mode.ACTIVE;
            lectern = be.getBlockPos();
            status(Component.translatableWithFallback("create_tweaked_controllers.status.active",
            "Controller active (Esc to stop)"));
        } else if (!mine && be.getBlockPos().equals(lectern)) {
            stop();
        }
    }

    public static void tick(Minecraft mc) {
        if (mode == Mode.IDLE)
            return;
        LocalPlayer player = mc.player;
        if (player == null || mc.level == null) {
            reset();
            return;
        }
        if (player.isSpectator() || mc.gui.screen() != null || InputConstants.isKeyDown(InputConstants.KEY_ESCAPE)
            || lectern == null && !player.getMainHandItem().is(TweakedControllers.CONTROLLER)) {
            stop();
            return;
        }

        Gamepad input = Gamepad.read();
        if (!Gamepad.connected())
            suppressMovement(mc.options);

        if (mode == Mode.BIND) {
            int channel = input.pressedChannel();
            if (waitForRelease) {
                waitForRelease = channel >= 0;
            } else if (channel >= 0) {
                ClientPlayNetworking.send(new Packets.Bind(channel, link));
                status(Component.translatable("create_tweaked_controllers.tweaked_linked_controller.key_bound",
                    Component.translatable(Gamepad.channelKey(channel))));
                mode = Mode.IDLE;
            }
            return;
        }

        short buttons = input.encodeButtons();
        int axes = input.encodeAxes();
        if (cooldown > 0)
            cooldown--;
        if (buttons != lastButtons || axes != lastAxes || cooldown == 0 && !input.idle()) {
            send(buttons, axes);
            cooldown = PACKET_RATE;
        }
    }

    private static void send(short buttons, int axes) {
        ClientPlayNetworking.send(new Packets.Input(buttons, axes, Optional.ofNullable(lectern)));
        lastButtons = buttons;
        lastAxes = axes;
    }

    private static void stop() {
        if (Minecraft.getInstance().player != null) {
            if (lastButtons != 0 || lastAxes != 0)
                send((short) 0, 0);
            if (lectern != null)
                ClientPlayNetworking.send(new Packets.StopLectern(lectern));
            status(Component.translatableWithFallback("create_tweaked_controllers.status.idle", "Controller off"));
        }
        reset();
    }

    private static void reset() {
        mode = Mode.IDLE;
        lectern = null;
        lastButtons = 0;
        lastAxes = 0;
        cooldown = 0;
    }

    private static void suppressMovement(Options options) {
        for (KeyMapping key : new KeyMapping[]{options.keyUp, options.keyDown, options.keyLeft, options.keyRight,
            options.keyJump, options.keyShift, options.keySprint})
            key.setDown(false);
    }

    private static void status(Component message) {
        Minecraft.getInstance().player.sendOverlayMessage(message);
    }
}
