package com.getitemfromblock.create_tweaked_controllers;

import com.zurrtum.create.foundation.gui.menu.HeldItemGhostItemMenu;
import com.zurrtum.create.foundation.item.ItemHelper;
import com.zurrtum.create.infrastructure.items.ItemStackHandler;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;

public class TweakedControllerMenu extends HeldItemGhostItemMenu {
    public TweakedControllerMenu(int id, Inventory inventory, ItemStack controller) {
        super(TweakedControllers.MENU, id, inventory, controller);
    }

    @Override
    protected ItemStackHandler createGhostInventory() {
        return TweakedControllerItem.getFrequencyItems(contentHolder);
    }

    @Override
    protected void addSlots() {
        addPlayerSlots(8, 148);
        for (int channel = 0; channel < TweakedControllerItem.CHANNELS; channel++) {
            int x = 8 + channel % 9 * 18;
            int y = 17 + channel / 9 * 38;
            addSlot(new Slot(ghostInventory, channel * 2, x, y));
            addSlot(new Slot(ghostInventory, channel * 2 + 1, x, y + 18));
        }
    }

    @Override
    protected void saveData(ItemStack controller) {
        controller.set(TweakedControllers.ITEMS_COMPONENT, ItemHelper.containerContentsFromHandler(ghostInventory));
    }

    @Override
    protected boolean allowRepeats() {
        return true;
    }
}
