package com.getitemfromblock.create_tweaked_controllers;

import com.zurrtum.create.AllSoundEvents;
import com.zurrtum.create.foundation.blockEntity.SmartBlockEntity;
import com.zurrtum.create.api.behaviour.BlockEntityBehaviour;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.UUIDUtil;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.ItemContainerContents;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.LecternBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.Vec3;

import java.util.List;
import java.util.UUID;
import java.util.function.Consumer;

public class TweakedLecternBlockEntity extends SmartBlockEntity {
    /** Client hook: the lectern tells the client who uses it. */
    public static Consumer<TweakedLecternBlockEntity> clientTick = be -> {};

    private ItemContainerContents controllerData = ItemContainerContents.EMPTY;
    public UUID user;
    public UUID prevUser; // client only
    private boolean deactivatedThisTick;

    public TweakedLecternBlockEntity(BlockPos pos, BlockState state) {
        super(TweakedControllers.LECTERN_ENTITY, pos, state);
    }

    @Override
    public void preRemoveSideEffects(BlockPos pos, BlockState state) {
        super.preRemoveSideEffects(pos, state);
        dropController(state);
    }

    @Override
    public void addBehaviours(List<BlockEntityBehaviour<?>> behaviours) {
    }

    @Override
    protected void write(ValueOutput view, boolean clientPacket) {
        super.write(view, clientPacket);
        view.store("ControllerData", ItemContainerContents.CODEC, controllerData);
        if (user != null)
            view.store("User", UUIDUtil.CODEC, user);
    }

    @Override
    public void writeSafe(ValueOutput view) {
        super.writeSafe(view);
        view.store("ControllerData", ItemContainerContents.CODEC, controllerData);
    }

    @Override
    protected void read(ValueInput view, boolean clientPacket) {
        super.read(view, clientPacket);
        controllerData = view.read("ControllerData", ItemContainerContents.CODEC).orElse(ItemContainerContents.EMPTY);
        user = view.read("User", UUIDUtil.CODEC).orElse(null);
    }

    public ItemStack getController() {
        ItemStack stack = TweakedControllers.CONTROLLER.getDefaultInstance();
        stack.set(TweakedControllers.ITEMS_COMPONENT, controllerData);
        return stack;
    }

    public boolean isUsedBy(Player player) {
        return user != null && user.equals(player.getUUID());
    }

    public void tryStartUsing(Player player) {
        if (!deactivatedThisTick && user == null && playerInRange(player, level, worldPosition)) {
            user = player.getUUID();
            sendData();
        }
    }

    public void tryStopUsing(Player player) {
        if (isUsedBy(player))
            stopUsing();
    }

    private void stopUsing() {
        user = null;
        deactivatedThisTick = true;
        sendData();
    }

    @Override
    public void tick() {
        super.tick();
        if (level.isClientSide()) {
            clientTick.accept(this);
            prevUser = user;
            return;
        }
        deactivatedThisTick = false;
        if (user == null)
            return;
        if (!(level.getPlayerByUUID(user) instanceof Player player) || !player.isAlive()
            || !playerInRange(player, level, worldPosition))
            stopUsing();
    }

    public void setController(ItemStack controller) {
        controllerData = controller.getOrDefault(TweakedControllers.ITEMS_COMPONENT, ItemContainerContents.EMPTY);
        AllSoundEvents.CONTROLLER_PUT.playOnServer(level, worldPosition);
        notifyUpdate();
    }

    public void swapControllers(ItemStack stack, Player player, InteractionHand hand, BlockState state) {
        ItemStack incoming = stack.copy();
        stack.setCount(0);
        if (player.getItemInHand(hand).isEmpty())
            player.setItemInHand(hand, getController());
        else
            dropController(state);
        setController(incoming);
    }

    public void dropController(BlockState state) {
        if (user != null)
            stopUsing();
        Direction direction = state.getValue(LecternBlock.FACING);
        ItemEntity item = new ItemEntity(level, worldPosition.getX() + 0.5 + 0.25 * direction.getStepX(),
            worldPosition.getY() + 1, worldPosition.getZ() + 0.5 + 0.25 * direction.getStepZ(), getController());
        item.setDefaultPickUpDelay();
        level.addFreshEntity(item);
        controllerData = ItemContainerContents.EMPTY;
    }

    public static boolean playerInRange(Player player, Level level, BlockPos pos) {
        double reach = 0.4 * player.getAttributeValue(Attributes.BLOCK_INTERACTION_RANGE);
        return player.getEyePosition().distanceToSqr(Vec3.atCenterOf(pos)) < reach * reach;
    }
}
