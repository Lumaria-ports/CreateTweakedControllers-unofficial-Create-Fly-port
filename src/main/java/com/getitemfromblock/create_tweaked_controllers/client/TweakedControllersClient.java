package com.getitemfromblock.create_tweaked_controllers.client;

import com.getitemfromblock.create_tweaked_controllers.TweakedControllerItem;
import com.getitemfromblock.create_tweaked_controllers.TweakedControllers;
import com.getitemfromblock.create_tweaked_controllers.TweakedLecternBlockEntity;
import com.zurrtum.create.client.AllMenuScreens;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderers;

public class TweakedControllersClient implements ClientModInitializer {
    @Override
    public void onInitializeClient() {
        TweakedControllerItem.toggleActive = ControllerClient::toggle;
        TweakedControllerItem.toggleBind = ControllerClient::toggleBind;
        TweakedLecternBlockEntity.clientTick = ControllerClient::lecternTick;
        AllMenuScreens.register(TweakedControllers.MENU, ControllerScreen::create);
        BlockEntityRenderers.register(TweakedControllers.LECTERN_ENTITY, LecternRenderer::new);
        ClientTickEvents.START_CLIENT_TICK.register(ControllerClient::tick);
    }
}
