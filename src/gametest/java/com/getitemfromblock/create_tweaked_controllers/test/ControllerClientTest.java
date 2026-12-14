package com.getitemfromblock.create_tweaked_controllers.test;

import com.getitemfromblock.create_tweaked_controllers.TweakedControllerItem;
import com.getitemfromblock.create_tweaked_controllers.TweakedControllers;
import com.getitemfromblock.create_tweaked_controllers.TweakedLecternBlockEntity;
import com.zurrtum.create.AllBlocks;
import com.zurrtum.create.api.behaviour.BlockEntityBehaviour;
import com.zurrtum.create.content.redstone.link.RedstoneLinkBlock;
import com.zurrtum.create.content.redstone.link.ServerLinkBehaviour;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestServerContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.ProblemReporter;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LecternBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.TagValueInput;

/** Plays through the client side with the keyboard stand-in (no gamepad attached) and takes pictures. */
public class ControllerClientTest implements FabricClientGameTest {
    private static final int Y = -60;
    private static final BlockPos LECTERN = new BlockPos(0, Y, 0);
    private static final BlockPos LINK = new BlockPos(3, Y, 0);

    private static void check(boolean condition, String what) {
        if (!condition)
            throw new AssertionError(what);
    }

    private static ServerLinkBehaviour link(ServerLevel level) {
        return BlockEntityBehaviour.get(level, LINK, ServerLinkBehaviour.TYPE);
    }

    private static int received(TestServerContext server) {
        return server.computeOnServer(s -> {
            ServerLevel level = s.overworld();
            BlockState state = level.getBlockState(LINK);
            int max = 0;
            for (Direction direction : Direction.values())
                max = Math.max(max, state.getSignal(level, LINK, direction));
            return max;
        });
    }

    private static ItemStack held(TestServerContext server) {
        return server.computeOnServer(s -> s.getPlayerList().getPlayers().getFirst().getMainHandItem().copy());
    }

    private static String screen(ClientGameTestContext context) {
        return context.computeOnClient(mc -> mc.gui.screen() == null ? "none" : mc.gui.screen().getClass().getSimpleName());
    }

    @Override
    public void runTest(ClientGameTestContext context) {
        try (TestSingleplayerContext world = context.worldBuilder().create()) {
            TestServerContext server = world.getServer();
            world.getConnection().waitForChunksRender();
            server.runCommand("gamemode creative @p");
            server.runCommand("time set noon");
            context.runOnClient(mc -> mc.gui.hud.getChat().clearMessages(true));
            server.runCommand("tp @p 0.5 -60 1.9 180 38");
            server.runOnServer(s -> {
                ServerLevel level = s.overworld();
                level.setBlockAndUpdate(LINK, AllBlocks.REDSTONE_LINK.defaultBlockState()
                    .setValue(RedstoneLinkBlock.FACING, Direction.UP).setValue(RedstoneLinkBlock.RECEIVER, true));
                BlockEntity be = level.getBlockEntity(LINK);
                be.loadWithComponents(TagValueInput.create(ProblemReporter.DISCARDING, level.registryAccess(),
                    be.saveWithoutMetadata(level.registryAccess())));
                level.setBlockAndUpdate(LECTERN,
                    Blocks.LECTERN.defaultBlockState().setValue(LecternBlock.FACING, Direction.SOUTH));
            });
            context.waitTicks(20);
            server.runOnServer(s -> {
                link(s.overworld()).setFrequency(true, new ItemStack(Items.DIAMOND));
                link(s.overworld()).setFrequency(false, new ItemStack(Items.DIAMOND));
            });

            // The item in hand and in the hotbar
            server.runCommand("item replace entity @p weapon.mainhand with create_tweaked_controllers:tweaked_linked_controller");
            server.runCommand("tp @p 0.5 -60 6 180 0");
            context.waitTicks(30);
            context.takeScreenshot("01_item_in_hand");

            // Bind the A button (Space) by right-clicking the link
            server.runCommand("tp @p 3.5 -60 2.0 180 45");
            context.waitTicks(20);
            context.getInput().pressKey(options -> options.keyUse);
            context.waitTicks(10);
            context.takeScreenshot("02_bind_mode");
            context.getInput().holdKey(options -> options.keyJump);
            context.waitTicks(8);
            context.getInput().releaseKey(options -> options.keyJump);
            context.waitTicks(10);
            check(!held(server).isEmpty() && TweakedControllerItem.getFrequencyItems(held(server)).getItem(0)
                .is(Items.DIAMOND), "bind mode did not copy the link's frequency to the A button");

            // Frequency screen
            server.runCommand("tp @p 0.5 -60 8 180 -20");
            context.waitTicks(20);
            context.getInput().holdKey(options -> options.keyShift);
            context.waitTicks(5);
            context.getInput().pressKey(options -> options.keyUse);
            context.waitTicks(10);
            context.getInput().releaseKey(options -> options.keyShift);
            context.waitTicks(10);
            check(screen(context).equals("ControllerScreen"), "frequency screen did not open: " + screen(context));
            context.takeScreenshot("03_frequency_screen");
            double[] slot = context.computeOnClient(mc -> {
                int scale = mc.getWindow().getGuiScale();
                int left = (mc.getWindow().getGuiScaledWidth() - 176) / 2;
                int top = (mc.getWindow().getGuiScaledHeight() - 238) / 2;
                return new double[]{(left + 16) * scale, (top + 25) * scale};
            });
            context.getInput().setCursorPos(slot[0], slot[1]);
            context.waitTicks(5);
            context.takeScreenshot("04_frequency_tooltip");
            context.setScreen(() -> null);
            context.waitTicks(10);

            // Drive the link from the hand: right-click, hold Space
            context.getInput().pressKey(options -> options.keyUse);
            context.waitTicks(10);
            context.getInput().holdKey(options -> options.keyJump);
            context.waitTicks(10);
            context.takeScreenshot("05_active");
            check(received(server) == 15, "held controller: expected 15, got " + received(server));
            context.getInput().releaseKey(options -> options.keyJump);
            context.waitTicks(10);
            check(received(server) == 0, "released Space: expected 0, got " + received(server));
            context.getInput().pressKey(options -> options.keyUse);
            context.waitTicks(10);

            // Put it on the lectern
            server.runCommand("tp @p 0.5 -60 1.9 180 38");
            context.waitTicks(20);
            context.getInput().pressKey(options -> options.keyUse);
            context.waitTicks(20);
            check(server.computeOnServer(s -> s.overworld().getBlockState(LECTERN).is(TweakedControllers.LECTERN)),
                "right-click did not put the controller on the lectern");
            server.runCommand("item replace entity @p weapon.mainhand with air");
            context.waitTicks(10);
            context.takeScreenshot("06_lectern_front");

            // Use the lectern
            context.getInput().pressKey(options -> options.keyUse);
            context.waitTicks(15);
            context.getInput().holdKey(options -> options.keyJump);
            context.waitTicks(10);
            context.takeScreenshot("07_lectern_in_use");
            check(received(server) == 15, "lectern: expected 15, got " + received(server));
            context.getInput().releaseKey(options -> options.keyJump);
            context.waitTicks(10);
            check(received(server) == 0, "lectern release: expected 0, got " + received(server));
            context.getInput().pressKey(com.mojang.blaze3d.platform.InputConstants.KEY_ESCAPE);
            context.waitTicks(10);
            context.setScreen(() -> null);
            context.waitTicks(10);
            check(server.computeOnServer(s -> ((TweakedLecternBlockEntity) s.overworld().getBlockEntity(LECTERN)).user
                == null), "Esc did not leave the lectern");

            // Lectern from the side and behind
            server.runCommand("tp @p 2.3 -60 0.5 90 35");
            context.waitTicks(20);
            context.takeScreenshot("08_lectern_side");
            server.runCommand("tp @p 1.6 -59.5 1.6 135 35");
            context.waitTicks(20);
            context.takeScreenshot("09_lectern_corner");

            // Icon in the inventory
            server.runCommand("item replace entity @p weapon.mainhand with create_tweaked_controllers:tweaked_linked_controller");
            context.waitTicks(10);
            context.getInput().pressKey(options -> options.keyInventory);
            context.waitTicks(10);
            context.takeScreenshot("10_inventory_icon");
            context.setScreen(() -> null);
        }
    }
}
