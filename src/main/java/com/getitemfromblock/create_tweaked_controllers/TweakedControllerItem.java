package com.getitemfromblock.create_tweaked_controllers;

import com.zurrtum.create.AllBlocks;
import com.zurrtum.create.catnip.data.Couple;
import com.zurrtum.create.content.redstone.link.RedstoneLinkNetworkHandler.Frequency;
import com.zurrtum.create.foundation.gui.menu.MenuBase;
import com.zurrtum.create.foundation.gui.menu.MenuProvider;
import com.zurrtum.create.foundation.item.ItemHelper;
import com.zurrtum.create.infrastructure.items.ItemStackHandler;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.ItemContainerContents;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LecternBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;

import java.util.function.Consumer;

public class TweakedControllerItem extends Item implements MenuProvider {
    /** 15 buttons, then 10 axis directions. Two frequency slots each. */
    public static final int CHANNELS = 25;

    /** Client hooks, filled in by the client entrypoint. */
    public static Runnable toggleActive = () -> {};
    public static Consumer<BlockPos> toggleBind = pos -> {};

    public TweakedControllerItem(Properties properties) {
        super(properties);
    }

    public static InteractionResult useOnBlockFirst(Player player, Level level, InteractionHand hand, BlockHitResult hit) {
        ItemStack stack = player.getItemInHand(hand);
        if (player.isSpectator() || !player.mayBuild() || !(stack.getItem() instanceof TweakedControllerItem item))
            return InteractionResult.PASS;
        BlockPos pos = hit.getBlockPos();
        BlockState state = level.getBlockState(pos);
        if (player.isShiftKeyDown()) {
            if (state.is(TweakedControllers.LECTERN)) {
                if (!level.isClientSide())
                    TweakedControllers.LECTERN.withBlockEntityDo(level, pos,
                        be -> be.swapControllers(stack, player, hand, state));
                return InteractionResult.SUCCESS;
            }
        } else {
            if (state.is(AllBlocks.REDSTONE_LINK)) {
                if (level.isClientSide())
                    toggleBind.accept(pos);
                player.getCooldowns().addCooldown(stack, 2);
                return InteractionResult.SUCCESS;
            }
            if (state.is(Blocks.LECTERN) && !state.getValue(LecternBlock.HAS_BOOK)) {
                if (!level.isClientSide()) {
                    ItemStack placed = player.isCreative() ? stack.copy() : stack.split(1);
                    TweakedControllers.LECTERN.replaceLectern(state, level, pos, placed);
                }
                return InteractionResult.SUCCESS;
            }
            if (state.is(TweakedControllers.LECTERN))
                return InteractionResult.PASS;
        }
        return item.use(level, player, hand);
    }

    @Override
    public InteractionResult use(Level level, Player player, InteractionHand hand) {
        if (hand != InteractionHand.MAIN_HAND)
            return InteractionResult.PASS;
        if (player.isShiftKeyDown()) {
            if (!level.isClientSide() && player instanceof ServerPlayer serverPlayer && player.mayBuild())
                openHandledScreen(serverPlayer);
            return InteractionResult.SUCCESS;
        }
        if (level.isClientSide())
            toggleActive.run();
        player.getCooldowns().addCooldown(player.getItemInHand(hand), 2);
        return InteractionResult.SUCCESS;
    }

    public static ItemStackHandler getFrequencyItems(ItemStack stack) {
        ItemStackHandler inventory = new ItemStackHandler(CHANNELS * 2);
        if (stack.has(TweakedControllers.ITEMS_COMPONENT))
            ItemHelper.fillItemStackHandler(
                stack.getOrDefault(TweakedControllers.ITEMS_COMPONENT, ItemContainerContents.EMPTY), inventory);
        return inventory;
    }

    public static Couple<Frequency> toFrequency(ItemStack controller, int channel) {
        ItemStackHandler items = getFrequencyItems(controller);
        return Couple.create(Frequency.of(items.getItem(channel * 2)), Frequency.of(items.getItem(channel * 2 + 1)));
    }

    @Override
    public MenuBase<?> createMenu(int id, Inventory inventory, Player player, RegistryFriendlyByteBuf extraData) {
        ItemStack held = player.getMainHandItem();
        ItemStack.STREAM_CODEC.encode(extraData, held);
        return new TweakedControllerMenu(id, inventory, held);
    }

    @Override
    public Component getDisplayName() {
        return components().getOrDefault(DataComponents.ITEM_NAME, CommonComponents.EMPTY);
    }
}
