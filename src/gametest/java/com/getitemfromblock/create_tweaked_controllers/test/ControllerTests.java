package com.getitemfromblock.create_tweaked_controllers.test;

import com.getitemfromblock.create_tweaked_controllers.Packets;
import com.getitemfromblock.create_tweaked_controllers.TweakedControllerItem;
import com.getitemfromblock.create_tweaked_controllers.TweakedControllerMenu;
import com.getitemfromblock.create_tweaked_controllers.TweakedControllers;
import com.getitemfromblock.create_tweaked_controllers.TweakedLecternBlockEntity;
import com.zurrtum.create.AllBlocks;
import com.zurrtum.create.api.behaviour.BlockEntityBehaviour;
import com.zurrtum.create.content.redstone.link.RedstoneLinkBlock;
import com.zurrtum.create.content.redstone.link.ServerLinkBehaviour;
import com.zurrtum.create.foundation.item.ItemHelper;
import com.zurrtum.create.infrastructure.items.ItemStackHandler;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceKey;
import net.minecraft.util.ProblemReporter;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.storage.TagValueInput;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

import java.util.Optional;

public class ControllerTests {
    private static final BlockPos LECTERN = new BlockPos(2, 2, 2);
    private static final BlockPos LINK_A = new BlockPos(5, 2, 2);
    private static final BlockPos LINK_B = new BlockPos(5, 2, 5);

    /** A redstone link receiver on a stone. Tune it to (item, item) after a tick. */
    private static void receiver(GameTestHelper helper, BlockPos pos) {
        helper.setBlock(pos.below(), Blocks.STONE);
        helper.setBlock(pos, AllBlocks.REDSTONE_LINK.defaultBlockState()
            .setValue(RedstoneLinkBlock.FACING, Direction.UP).setValue(RedstoneLinkBlock.RECEIVER, true));
        // Create Fly makes the link behaviour when the block entity is loaded, which setBlock never does
        BlockEntity be = helper.getLevel().getBlockEntity(helper.absolutePos(pos));
        be.loadWithComponents(TagValueInput.create(ProblemReporter.DISCARDING, helper.getLevel().registryAccess(),
            be.saveWithoutMetadata(helper.getLevel().registryAccess())));
    }

    private static void tune(GameTestHelper helper, BlockPos pos, Item frequency) {
        ServerLinkBehaviour link = link(helper, pos);
        link.setFrequency(true, new ItemStack(frequency));
        link.setFrequency(false, new ItemStack(frequency));
    }

    private static ServerLinkBehaviour link(GameTestHelper helper, BlockPos pos) {
        return BlockEntityBehaviour.get(helper.getLevel(), helper.absolutePos(pos), ServerLinkBehaviour.TYPE);
    }

    private static int strength(GameTestHelper helper, BlockPos pos) {
        BlockPos at = helper.absolutePos(pos);
        int max = 0;
        for (Direction direction : Direction.values())
            max = Math.max(max, helper.getLevel().getBlockState(at).getSignal(helper.getLevel(), at, direction));
        return max;
    }

    private static void expect(GameTestHelper helper, BlockPos pos, int wanted, String what) {
        int got = strength(helper, pos);
        helper.assertTrue(got == wanted, what + ": expected " + wanted + ", got " + got);
    }

    private static ServerPlayer player(GameTestHelper helper) {
        ServerPlayer player = helper.makeMockServerPlayerInLevel();
        Vec3 at = helper.absoluteVec(new Vec3(1.5, 2, 2.5));
        player.snapTo(at.x, at.y, at.z);
        return player;
    }

    /** Right-click through the game mode, so the mod's use-block hook runs. */
    private static void click(GameTestHelper helper, ServerPlayer player, BlockPos pos) {
        BlockPos at = helper.absolutePos(pos);
        player.gameMode.useItemOn(player, helper.getLevel(), player.getMainHandItem(), InteractionHand.MAIN_HAND,
            new BlockHitResult(Vec3.atCenterOf(at), Direction.UP, at, false));
    }

    /** Channel 0 (A button) on diamonds, channel 15 (left stick +X) on emeralds. */
    private static ItemStack controller() {
        ItemStack stack = TweakedControllers.CONTROLLER.getDefaultInstance();
        ItemStackHandler items = TweakedControllerItem.getFrequencyItems(stack);
        items.setItem(0, new ItemStack(Items.DIAMOND));
        items.setItem(1, new ItemStack(Items.DIAMOND));
        items.setItem(30, new ItemStack(Items.EMERALD));
        items.setItem(31, new ItemStack(Items.EMERALD));
        stack.set(TweakedControllers.ITEMS_COMPONENT, ItemHelper.containerContentsFromHandler(items));
        return stack;
    }

    private static TweakedLecternBlockEntity lectern(GameTestHelper helper) {
        return (TweakedLecternBlockEntity) helper.getLevel().getBlockEntity(helper.absolutePos(LECTERN));
    }

    private static Packets.Input input(GameTestHelper helper, int buttons, int axes, boolean fromLectern) {
        return new Packets.Input((short) buttons, axes,
            fromLectern ? Optional.of(helper.absolutePos(LECTERN)) : Optional.empty());
    }

    @GameTest(maxTicks = 200)
    public void lecternDrivesRedstoneLinks(GameTestHelper helper) {
        receiver(helper, LINK_A);
        receiver(helper, LINK_B);
        helper.setBlock(LECTERN.below(), Blocks.STONE);
        helper.setBlock(LECTERN, Blocks.LECTERN);
        ServerPlayer player = player(helper);
        player.setItemInHand(InteractionHand.MAIN_HAND, controller());

        click(helper, player, LECTERN);
        helper.assertBlockPresent(TweakedControllers.LECTERN, LECTERN);
        player.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
        helper.startSequence()
            .thenIdle(2)
            .thenExecute(() -> {
                tune(helper, LINK_A, Items.DIAMOND);
                tune(helper, LINK_B, Items.EMERALD);
                click(helper, player, LECTERN);
                helper.assertTrue(lectern(helper).isUsedBy(player), "lectern was not taken into use");
                // A button plus left stick +X at 7/15
                Packets.input(player, input(helper, 1, 7, true));
            })
            .thenIdle(5)
            .thenExecute(() -> {
                expect(helper, LINK_A, 15, "button");
                expect(helper, LINK_B, 7, "analog axis");
                Packets.input(player, input(helper, 0, 15, true));
            })
            .thenIdle(5)
            .thenExecute(() -> {
                expect(helper, LINK_A, 0, "released button");
                expect(helper, LINK_B, 15, "full axis");
                // Stick pushed the other way must not drive the +X channel
                Packets.input(player, input(helper, 1, 0x10 | 15, true));
            })
            .thenIdle(5)
            .thenExecute(() -> {
                expect(helper, LINK_A, 15, "button again");
                expect(helper, LINK_B, 0, "opposite axis direction");
                // No more packets: the signal must time out by itself
            })
            .thenIdle(40)
            .thenExecute(() -> {
                expect(helper, LINK_A, 0, "timeout");
                // Sneak-click takes the controller back out, leaving a plain lectern
                player.setShiftKeyDown(true);
                click(helper, player, LECTERN);
                helper.assertBlockPresent(Blocks.LECTERN, LECTERN);
                var dropped = helper.getEntities(EntityTypes.ITEM).stream().map(ItemEntity::getItem)
                    .filter(stack -> stack.is(TweakedControllers.CONTROLLER)).findFirst();
                helper.assertTrue(dropped.isPresent(), "emptied lectern did not drop the controller");
                helper.assertTrue(!TweakedControllerItem.getFrequencyItems(dropped.get()).getItem(30).isEmpty(),
                    "dropped controller lost its frequencies");
                player.discard();
            })
            .thenSucceed();
    }

    @GameTest(maxTicks = 100)
    public void heldControllerBindsAndTransmits(GameTestHelper helper) {
        BlockPos pos = new BlockPos(2, 2, 6);
        receiver(helper, pos);
        ServerPlayer player = player(helper);
        player.setItemInHand(InteractionHand.MAIN_HAND, TweakedControllers.CONTROLLER.getDefaultInstance());

        TweakedControllerMenu menu = new TweakedControllerMenu(1, player.getInventory(), player.getMainHandItem());
        helper.assertTrue(menu.slots.size() == 36 + 50, "menu has " + menu.slots.size() + " slots");
        menu.slots.get(36).set(new ItemStack(Items.STONE));
        menu.removed(player);
        helper.assertTrue(TweakedControllerItem.getFrequencyItems(player.getMainHandItem()).getItem(0)
            .is(Items.STONE), "closing the menu did not save the frequencies");

        helper.startSequence()
            .thenIdle(2)
            .thenExecute(() -> {
                tune(helper, pos, Items.GOLD_INGOT);
                // Bind the right trigger (channel 24) from the link
                Packets.bind(player, new Packets.Bind(24, helper.absolutePos(pos)));
                helper.assertTrue(TweakedControllerItem.getFrequencyItems(player.getMainHandItem()).getItem(48)
                    .is(Items.GOLD_INGOT), "bind did not copy the frequency");
                Packets.input(player, input(helper, 0, 11 << 24, false));
            })
            .thenIdle(5)
            .thenExecute(() -> {
                expect(helper, pos, 11, "trigger axis from a held controller");
                Packets.input(player, input(helper, 0, 0, false));
            })
            .thenIdle(5)
            .thenExecute(() -> {
                expect(helper, pos, 0, "released trigger");
                player.discard();
            })
            .thenSucceed();
    }

    @GameTest
    public void recipeLoads(GameTestHelper helper) {
        var key = ResourceKey.create(Registries.RECIPE, TweakedControllers.id("tweaked_linked_controller"));
        helper.assertTrue(helper.getLevel().getServer().getRecipeManager().byKey(key).isPresent(),
            "controller recipe missing");
        helper.succeed();
    }
}
