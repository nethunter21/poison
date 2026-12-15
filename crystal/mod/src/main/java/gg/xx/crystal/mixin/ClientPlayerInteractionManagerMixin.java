package gg.xx.crystal.mixin;

import gg.xx.crystal.feature.Stats;
import gg.xx.crystal.feature.Target;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.client.network.ClientPlayerInteractionManager;
import net.minecraft.entity.Entity;
import net.minecraft.entity.decoration.EndCrystalEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.Items;
import net.minecraft.util.ActionResult;
import net.minecraft.util.Hand;
import net.minecraft.util.hit.BlockHitResult;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Counts your own crystal places / hits for the HUD and remembers who you hit for the Target HUD. */
@Mixin(ClientPlayerInteractionManager.class)
public class ClientPlayerInteractionManagerMixin {
    @org.spongepowered.asm.mixin.Unique private boolean xx$crystal;

    @Inject(method = "interactBlock", at = @At("HEAD"))
    private void xx$placeHead(ClientPlayerEntity player, Hand hand, BlockHitResult hit, CallbackInfoReturnable<ActionResult> cir) {
        xx$crystal = player.getStackInHand(hand).isOf(Items.END_CRYSTAL);
    }

    @Inject(method = "interactBlock", at = @At("RETURN"))
    private void xx$place(ClientPlayerEntity player, Hand hand, BlockHitResult hit, CallbackInfoReturnable<ActionResult> cir) {
        if (xx$crystal && cir.getReturnValue().isAccepted()) Stats.placed();
        xx$crystal = false;
    }

    @Inject(method = "attackEntity", at = @At("HEAD"))
    private void xx$attack(PlayerEntity player, Entity target, CallbackInfo ci) {
        if (target instanceof EndCrystalEntity) Stats.broke();
        Target.attacked(target);
    }
}
