package gg.xx.crystal.mixin;

import gg.xx.crystal.module.Modules;
import net.minecraft.client.render.Frustum;
import net.minecraft.client.render.entity.EntityRenderDispatcher;
import net.minecraft.entity.Entity;
import net.minecraft.entity.ItemEntity;
import net.minecraft.entity.player.PlayerEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(EntityRenderDispatcher.class)
public class EntityRenderDispatcherMixin {
    @Inject(method = "shouldRender", at = @At("HEAD"), cancellable = true)
    private <E extends Entity> void xx$cull(E e, Frustum f, double x, double y, double z, CallbackInfoReturnable<Boolean> cir) {
        if (e instanceof ItemEntity && Modules.ITEM_LIMIT.on()) {
            double d = Modules.ITEM_DIST.get();
            if (e.squaredDistanceTo(x, y, z) > d * d) cir.setReturnValue(false);
        } else if (e instanceof PlayerEntity p && Modules.NO_DEATH_ANIM.on() && p.isDead()) {
            cir.setReturnValue(false);
        }
    }
}
