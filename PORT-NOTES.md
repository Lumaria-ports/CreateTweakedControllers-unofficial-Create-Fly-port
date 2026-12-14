# Create: Tweaked Controllers, port notes

Source: https://github.com/getItemFromBlock/Create-Tweaked-Controllers, branch `dev-1.21`,
commit `d003314ac60a4c040e9b91cac38869fc3e38e555`. Ported to 26.3 Fabric on Create Fly 26.3-6.0.9-3.

Jar: `build/libs/create-tweaked-controllers-fly-26.3-1.2.7.jar`

License: MIT (`LICENSE` in the upstream repo, checked; copyright (c) 2023 getItemFromBlock). No art is stored in this
folder: the build reads assets from `../TweakedControllers-upstream`. The jar does contain them. The repo's MIT
license covers them as far as it says, but it was not checked whether any texture started from Create's own
(All Rights Reserved) art.

## Tested (server GameTest, 4 of 4 pass)

- Controller placed on an empty lectern through a real right-click; a second right-click takes it into use.
- Lectern input drives Redstone Link receivers: button = 15, stick = 7 and 15, release = 0, the opposite stick
  direction does not drive the other channel, and the signal times out when packets stop.
- Sneak-click takes the controller out, leaving a plain lectern, with its frequencies kept.
- Held controller: binding from a Redstone Link, trigger signal = 11, release.
- Frequency menu has all 50 slots and saves them on close.
- The crafting recipe loads.

## Tested (client GameTest, passes; throwaway run folder `build/clientgametest`)

A singleplayer test world, with the keyboard standing in for a gamepad: bind mode from a Redstone Link, the frequency
screen and its tooltip, driving a link from the hand and from a lectern, release, Esc leaving the lectern. Screenshots
checked: item in first person, inventory icon, screen, lectern from front, side and corner.

Fixed because of it:

- The item showed as a missing model: a 26.3 model may use only one texture atlas. The item models now use their own
  items-atlas sprite of Create's antenna texture. (Adding the block texture itself to the items atlas breaks Create's
  Redstone Link model.)
- Right-clicking a link's frequency slot put the controller in as the frequency (`LinkHandlerMixin`).
- The frequency screen was taller than the smallest GUI height; now 238.
- The controller on the lectern was sunk inside it.
- First-person pose moved so more of the controller is in view.

## Not tested

A real gamepad (SDL reading, button and axis order, stick directions). Multiplayer with a second player or a dedicated
server with a real client. Third person, dropped item and item frame poses.

## Not ported

Custom input profiles and mouse input, Controllable, ComputerCraft peripheral, full-precision axes, the animated 3D
controller model (it shows as a still model), the two-page GUI (replaced by one plain page), client config, and
non-English text for the two new status lines.

## Code notes

- Written fresh on the pattern of Create Fly's own linked controller, not a line-by-line conversion.
- 26.3 has no GLFW: gamepads are read through `org.lwjgl.sdl.SDLGamepad`.
- In tests, a Redstone Link placed with `setBlock` has no link behaviour until the block entity is loaded once, before
  its first tick (see `ControllerTests.receiver`).
