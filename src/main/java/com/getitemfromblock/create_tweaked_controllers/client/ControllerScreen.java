package com.getitemfromblock.create_tweaked_controllers.client;

import com.getitemfromblock.create_tweaked_controllers.TweakedControllerItem;
import com.getitemfromblock.create_tweaked_controllers.TweakedControllerMenu;
import com.zurrtum.create.client.foundation.gui.menu.AbstractSimiContainerScreen;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import com.zurrtum.create.foundation.gui.menu.MenuType;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;

import java.util.ArrayList;
import java.util.List;

/** Frequency slots for all 25 channels: each column of two is one button or axis direction. */
public class ControllerScreen extends AbstractSimiContainerScreen<TweakedControllerMenu> {
    public ControllerScreen(TweakedControllerMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title, 176, 238);
    }

    public static ControllerScreen create(Minecraft mc, MenuType<ItemStack> type, int syncId, Inventory inventory,
        Component title, RegistryFriendlyByteBuf extraData) {
        return type.create(ControllerScreen::new, syncId, inventory, title, getStack(extraData));
    }

    @Override
    public void extractBackground(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTicks) {
        super.extractBackground(graphics, mouseX, mouseY, partialTicks);
        graphics.fill(leftPos, topPos, leftPos + imageWidth, topPos + 130, 0xFFC6C6C6);
        graphics.text(font, title, leftPos + 8, topPos + 5, 0xFF404040, false);
        for (Slot slot : menu.slots)
            if (slot.container != menu.playerInventory)
                graphics.fill(leftPos + slot.x - 1, topPos + slot.y - 1, leftPos + slot.x + 17,
                    topPos + slot.y + 17, 0xFF8B8B8B);
        renderPlayerInventory(graphics, leftPos, topPos + 130);
    }

    @Override
    protected void extractTooltip(GuiGraphicsExtractor graphics, int x, int y) {
        if (!menu.getCarried().isEmpty() || hoveredSlot == null || hoveredSlot.container == menu.playerInventory) {
            super.extractTooltip(graphics, x, y);
            return;
        }
        List<Component> lines = new ArrayList<>();
        if (hoveredSlot.hasItem())
            lines.addAll(getTooltipFromContainerItem(hoveredSlot.getItem()));
        int slot = hoveredSlot.getContainerSlot();
        if (slot < TweakedControllerItem.CHANNELS * 2)
            lines.add(Component.translatable(
                "create_tweaked_controllers.tweaked_linked_controller.frequency_slot_" + (slot % 2 + 1),
                Component.translatable(Gamepad.channelKey(slot / 2))).withStyle(ChatFormatting.GOLD));
        graphics.setComponentTooltipForNextFrame(font, lines, x, y);
    }
}
