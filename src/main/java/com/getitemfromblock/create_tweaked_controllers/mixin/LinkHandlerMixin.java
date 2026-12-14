package com.getitemfromblock.create_tweaked_controllers.mixin;

import com.getitemfromblock.create_tweaked_controllers.TweakedControllerItem;
import com.zurrtum.create.client.content.redstone.link.LinkHandler;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.BlockHitResult;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Right-clicking a Redstone Link's frequency slot puts the held item into it. Create leaves its own linked
 * controller out of that, and ours has to be left out too, or bind mode overwrites the link's frequency.
 */
@Mixin(LinkHandler.class)
public class LinkHandlerMixin {
    @Inject(method = "onBlockActivated", at = @At("HEAD"), cancellable = true)
    private static void skipTweakedController(Level level, LocalPlayer player, InteractionHand hand,
        BlockHitResult hit, CallbackInfoReturnable<InteractionResult> cir) {
        if (player.getItemInHand(hand).getItem() instanceof TweakedControllerItem)
            cir.setReturnValue(null);
    }
}
