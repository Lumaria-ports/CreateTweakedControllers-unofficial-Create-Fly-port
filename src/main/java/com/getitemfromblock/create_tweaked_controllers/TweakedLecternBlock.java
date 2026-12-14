package com.getitemfromblock.create_tweaked_controllers;

import com.zurrtum.create.AllSoundEvents;
import com.zurrtum.create.foundation.block.IBE;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LecternBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;

public class TweakedLecternBlock extends LecternBlock implements IBE<TweakedLecternBlockEntity> {
    public TweakedLecternBlock(Properties properties) {
        super(properties);
        registerDefaultState(defaultBlockState().setValue(HAS_BOOK, true));
    }

    @Override
    public Class<TweakedLecternBlockEntity> getBlockEntityClass() {
        return TweakedLecternBlockEntity.class;
    }

    @Override
    public BlockEntityType<? extends TweakedLecternBlockEntity> getBlockEntityType() {
        return TweakedControllers.LECTERN_ENTITY;
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return IBE.super.newBlockEntity(pos, state);
    }

    @Override
    protected InteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player,
        InteractionHand hand, BlockHitResult hit) {
        if (!player.isShiftKeyDown() && TweakedLecternBlockEntity.playerInRange(player, level, pos)) {
            if (!level.isClientSide())
                withBlockEntityDo(level, pos, be -> be.tryStartUsing(player));
            return InteractionResult.SUCCESS;
        }
        if (player.isShiftKeyDown()) {
            if (!level.isClientSide())
                replaceWithLectern(state, level, pos);
            return InteractionResult.SUCCESS;
        }
        return InteractionResult.TRY_WITH_EMPTY_HAND;
    }

    @Override
    public int getAnalogOutputSignal(BlockState state, Level level, BlockPos pos, Direction direction) {
        return 15;
    }

    public void replaceLectern(BlockState lectern, Level level, BlockPos pos, ItemStack controller) {
        level.setBlockAndUpdate(pos, defaultBlockState().setValue(FACING, lectern.getValue(FACING))
            .setValue(POWERED, lectern.getValue(POWERED)));
        withBlockEntityDo(level, pos, be -> be.setController(controller));
    }

    public void replaceWithLectern(BlockState state, Level level, BlockPos pos) {
        AllSoundEvents.CONTROLLER_TAKE.playOnServer(level, pos);
        level.setBlockAndUpdate(pos, Blocks.LECTERN.defaultBlockState().setValue(FACING, state.getValue(FACING))
            .setValue(POWERED, state.getValue(POWERED)));
    }

    @Override
    protected ItemStack getCloneItemStack(LevelReader level, BlockPos pos, BlockState state, boolean includeData) {
        return Items.LECTERN.getDefaultInstance();
    }
}
