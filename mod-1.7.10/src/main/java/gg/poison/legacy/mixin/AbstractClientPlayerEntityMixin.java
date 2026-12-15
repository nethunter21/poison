package gg.poison.legacy.mixin;

import gg.poison.legacy.cosmetics.Wardrobe;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.AbstractClientPlayerEntity;
import net.minecraft.util.Identifier;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Locker capes: only for YOUR OWN player, client side. */
@Mixin(AbstractClientPlayerEntity.class)
public abstract class AbstractClientPlayerEntityMixin {
    // legacy yarn swaps the names: getSkinId() is the CAPE texture getter here
    @Inject(method = "getSkinId()Lnet/minecraft/util/Identifier;", at = @At("HEAD"), cancellable = true)
    private void poison$cape(CallbackInfoReturnable<Identifier> cir) {
        if ((Object) this != MinecraftClient.getInstance().field_3805) return;
        Identifier id = Wardrobe.cape();
        if (id != null) cir.setReturnValue(id);
    }

    @Inject(method = "canRenderCapeTexture", at = @At("HEAD"), cancellable = true)
    private void poison$hasCape(CallbackInfoReturnable<Boolean> cir) {
        if ((Object) this == MinecraftClient.getInstance().field_3805 && Wardrobe.cape() != null) cir.setReturnValue(true);
    }
}
