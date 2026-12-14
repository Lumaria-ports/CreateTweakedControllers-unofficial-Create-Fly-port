package com.getitemfromblock.create_tweaked_controllers;

import com.zurrtum.create.AllMenuTypes;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.creativetab.v1.CreativeModeTabEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.event.player.UseBlockCallback;
import net.fabricmc.fabric.api.object.builder.v1.block.entity.FabricBlockEntityTypeBuilder;
import net.minecraft.core.Registry;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import com.zurrtum.create.foundation.gui.menu.MenuType;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.ItemContainerContents;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;

public class TweakedControllers implements ModInitializer {
    public static final String ID = "create_tweaked_controllers";

    public static DataComponentType<ItemContainerContents> ITEMS_COMPONENT;
    public static TweakedControllerItem CONTROLLER;
    public static TweakedLecternBlock LECTERN;
    public static BlockEntityType<TweakedLecternBlockEntity> LECTERN_ENTITY;
    public static MenuType<ItemStack> MENU;

    public static Identifier id(String path) {
        return Identifier.fromNamespaceAndPath(ID, path);
    }

    @Override
    public void onInitialize() {
        ITEMS_COMPONENT = Registry.register(BuiltInRegistries.DATA_COMPONENT_TYPE, id("tweaked_controller_items"),
            DataComponentType.<ItemContainerContents>builder().persistent(ItemContainerContents.CODEC)
                .networkSynchronized(ItemContainerContents.STREAM_CODEC).build());

        ResourceKey<Block> blockKey = ResourceKey.create(Registries.BLOCK, id("tweaked_lectern_controller"));
        LECTERN = Registry.register(BuiltInRegistries.BLOCK, blockKey,
            new TweakedLecternBlock(BlockBehaviour.Properties.ofFullCopy(Blocks.LECTERN).setId(blockKey)));
        LECTERN_ENTITY = Registry.register(BuiltInRegistries.BLOCK_ENTITY_TYPE, id("tweaked_lectern_controller"),
            FabricBlockEntityTypeBuilder.create(TweakedLecternBlockEntity::new, LECTERN).build());

        ResourceKey<Item> itemKey = ResourceKey.create(Registries.ITEM, id("tweaked_linked_controller"));
        CONTROLLER = Registry.register(BuiltInRegistries.ITEM, itemKey,
            new TweakedControllerItem(new Item.Properties().setId(itemKey).stacksTo(1)));

        // Create Fly's own menu registry takes ids in the create namespace
        MENU = AllMenuTypes.register("tweaked_linked_controller_addon", TweakedControllerMenu::new);

        Packets.register();
        UseBlockCallback.EVENT.register(TweakedControllerItem::useOnBlockFirst);
        ServerTickEvents.END_LEVEL_TICK.register(ServerHandler::tick);
        ServerLifecycleEvents.SERVER_STOPPED.register(server -> ServerHandler.clear());
        CreativeModeTabEvents.modifyOutputEvent(CreativeModeTabs.REDSTONE_BLOCKS)
            .register(entries -> entries.accept(CONTROLLER));
    }
}
