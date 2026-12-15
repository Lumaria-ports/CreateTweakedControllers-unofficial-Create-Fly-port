> [!IMPORTANT]
> **This is an unofficial Minecraft 26.3 (Fabric / Create Fly) port, made with AI.**
> The porting work was done by **Claude**, an AI model by
> Anthropic, directed by the owner of this repository. Treat the code as AI-written: it has not
> had a line-by-line human review.
>
> It is not made or endorsed by the original author. Please report problems with this port here, not to them.
>
> - **Started from:** [getItemFromBlock/Create-Tweaked-Controllers](https://github.com/getItemFromBlock/Create-Tweaked-Controllers), 1.21.1 port by McArctic
> - **Changes:** ported to Fabric 26.3 and Create Fly
> - **Testing:** beta: automated server and client tests; not yet tried with a real gamepad
> - **Art:** the original mod's, added at build time. The controller item textures reuse part of Create's linked controller (a file
>   older than Create's 21 September 2025 license change).
> - **License:** MIT, as before (see `LICENSE`)
> - **Modified:** December 2026

# Create: Tweaked Controllers, unofficial Create Fly port (Minecraft 26.3, Fabric)

A port of [Create: Tweaked Controllers](https://github.com/getItemFromBlock/Create-Tweaked-Controllers)
by **getItemFromBlock** to Minecraft 26.3 Fabric on [Create Fly](https://github.com/ZurrTum/Create-Fly).

**This port was made with AI** (Claude). It is not made or endorsed by the original author. Please do not report its
bugs upstream.

License: MIT, the same as the original. See [LICENSE](LICENSE), copyright (c) 2023 getItemFromBlock.

**Status: beta.** Tested with automated server and client tests, with the keyboard standing in. Not yet tried with
a real gamepad.

## Credits

- **getItemFromBlock**: the original mod.
- **McArctic**: the original 1.21.1 port.
- **xiewuzhiying** and **LogicWheat**: Chinese translations.
- **AsseyGithub**: Korean translations.

## What it does

- Tweaked Linked Controller: 15 gamepad buttons and 10 analog axis directions, each on its own Redstone Link
  frequency. Sticks and triggers give signal strength 1 to 15.
- Sneak right-click opens the frequency screen. Right-click a Redstone Link, then press a button or push a stick,
  to copy the link's frequency.
- Right-click to start controlling, Esc (or right-click again) to stop.
- Put it on an empty lectern to use it from there. Sneak right-click the lectern to take it back.
- Without a gamepad: WASD is the left stick, arrow keys the right stick, Space is A, left Shift is B.

## Requires

Minecraft 26.3, Fabric Loader 0.20.1 or newer, Fabric API, Create Fly 26.3-6.0.9-3. Java 25.
Install on both client and server.

## Not ported

Custom input profiles (mouse and keyboard remapping), Controllable support, ComputerCraft peripheral, full-precision
axes, the animated 3D controller, the original two-page GUI, client settings.

## Building

The textures, models and language files are not copied into this repository. The build reads them from an
upstream checkout next to this folder, named `TweakedControllers-upstream`:

```sh
git clone -b dev-1.21 https://github.com/getItemFromBlock/Create-Tweaked-Controllers ../TweakedControllers-upstream
./gradlew build          # jar in build/libs
./gradlew runGametest    # headless server tests
./gradlew runClientGametest  # opens a game window, takes screenshots
```

Built against upstream commit `d003314ac60a4c040e9b91cac38869fc3e38e555`.
