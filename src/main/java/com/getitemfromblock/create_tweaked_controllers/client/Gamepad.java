package com.getitemfromblock.create_tweaked_controllers.client;

import com.mojang.blaze3d.platform.InputConstants;
import org.lwjgl.sdl.SDLGamepad;
import org.lwjgl.sdl.SDLInit;

import java.nio.IntBuffer;
import java.util.Arrays;

/**
 * 15 buttons and 6 axes, numbered as in the original mod (GLFW order). Reads the first gamepad through SDL;
 * without one, the keyboard stands in (WASD left stick, arrows right stick, Space A, left Shift B).
 */
public class Gamepad {
    /** SDL button index for each of the original mod's button numbers. */
    private static final int[] SDL_BUTTONS = {0, 1, 2, 3, 9, 10, 4, 6, 5, 7, 8, 11, 14, 12, 13};

    public final boolean[] buttons = new boolean[15];
    /** Left X, left Y, right X, right Y in -1..1 (down is positive), left and right trigger in 0..1. */
    public final float[] axes = new float[6];
    private static long pad;

    public static Gamepad read() {
        Gamepad state = new Gamepad();
        if (!open()) {
            state.readKeyboard();
            return state;
        }
        for (int i = 0; i < 15; i++)
            state.buttons[i] = SDLGamepad.SDL_GetGamepadButton(pad, SDL_BUTTONS[i]);
        for (int i = 0; i < 6; i++)
            state.axes[i] = Math.max(-1, SDLGamepad.SDL_GetGamepadAxis(pad, i) / 32767f);
        return state;
    }

    public static boolean connected() {
        return pad != 0 && SDLGamepad.SDL_GamepadConnected(pad);
    }

    private static boolean open() {
        if (connected())
            return true;
        if (pad != 0) {
            SDLGamepad.SDL_CloseGamepad(pad);
            pad = 0;
        }
        if (SDLInit.SDL_WasInit(SDLInit.SDL_INIT_GAMEPAD) == 0 && !SDLInit.SDL_InitSubSystem(SDLInit.SDL_INIT_GAMEPAD))
            return false;
        IntBuffer ids = SDLGamepad.SDL_GetGamepads();
        if (ids != null && ids.remaining() > 0)
            pad = SDLGamepad.SDL_OpenGamepad(ids.get(ids.position()));
        return pad != 0;
    }

    private void readKeyboard() {
        axes[0] = key(InputConstants.KEY_D) - key(InputConstants.KEY_A);
        axes[1] = key(InputConstants.KEY_S) - key(InputConstants.KEY_W);
        axes[2] = key(InputConstants.KEY_RIGHT) - key(InputConstants.KEY_LEFT);
        axes[3] = key(InputConstants.KEY_DOWN) - key(InputConstants.KEY_UP);
        buttons[0] = InputConstants.isKeyDown(InputConstants.KEY_SPACE);
        buttons[1] = InputConstants.isKeyDown(InputConstants.KEY_LSHIFT);
    }

    private static int key(int key) {
        return InputConstants.isKeyDown(key) ? 1 : 0;
    }

    public short encodeButtons() {
        int result = 0;
        for (int i = 0; i < 15; i++)
            if (buttons[i])
                result |= 1 << i;
        return (short) result;
    }

    public int encodeAxes() {
        int result = 0;
        for (int i = 0; i < 4; i++) {
            int value = Math.min(15, Math.round(Math.abs(axes[i]) * 15));
            if (value > 0 && axes[i] < 0)
                value |= 0x10;
            result |= value << i * 5;
        }
        for (int i = 4; i < 6; i++)
            result |= Math.clamp(Math.round(axes[i] * 15), 0, 15) << (i == 4 ? 20 : 24);
        return result;
    }

    /** The channel a firm press points at, for binding. -1 if none. */
    public int pressedChannel() {
        for (int i = 0; i < 15; i++)
            if (buttons[i])
                return i;
        for (int i = 0; i < 4; i++)
            if (Math.abs(axes[i]) > 0.8f)
                return 15 + i * 2 + (axes[i] < 0 ? 1 : 0);
        for (int i = 4; i < 6; i++)
            if (axes[i] > 0.5f)
                return 15 + i + 4;
        return -1;
    }

    public static String channelKey(int channel) {
        return "create_tweaked_controllers.gui_gamepad_"
            + (channel < 15 ? "button_" + channel : "axis_" + (channel - 15));
    }

    public boolean idle() {
        return encodeButtons() == 0 && encodeAxes() == 0;
    }

    public void clear() {
        Arrays.fill(buttons, false);
        Arrays.fill(axes, 0);
    }
}
