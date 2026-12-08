package gg.poison.legacy.mixin;

import gg.poison.legacy.knife.Balisong;
import gg.poison.legacy.module.Modules;
import gg.poison.legacy.render.ItemGlow;
import net.minecraft.client.render.item.HeldItemRenderer;
import net.minecraft.entity.LivingEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.item.SwordItem;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** 1.7.10 already has the 1.7 animations; here: butterfly knife + item glow in first person. */
@Mixin(HeldItemRenderer.class)
public abstract class HeldItemRendererMixin {
    @Unique private static boolean poison$firstPerson, poison$glowPass;

    @Inject(method = "renderArmHoldingItem", at = @At("HEAD"))
    private void poison$fpStart(float tickDelta, CallbackInfo ci) { poison$firstPerson = true; }

    @Inject(method = "renderArmHoldingItem", at = @At("RETURN"))
    private void poison$fpEnd(float tickDelta, CallbackInfo ci) { poison$firstPerson = false; }

    /** renderItem(entity, stack, renderPass) */
    @Inject(method = "method_5731", at = @At("HEAD"), cancellable = true)
    private void poison$item(LivingEntity entity, ItemStack stack, int pass, CallbackInfo ci) {
        if (!poison$firstPerson || stack == null) return;
        boolean knife = Modules.BUTTERFLY.on() && stack.getItem() instanceof SwordItem;
        if (!poison$glowPass && !knife && pass == 0 && Modules.ITEM_GLOW.on() && Modules.q() > 0.3f) {
            poison$glowPass = true;
            try {
                for (int i = 0; i < ItemGlow.SCALES.length; i++) {
                    ItemGlow.begin(i);
                    ((HeldItemRenderer) (Object) this).method_5731(entity, stack, pass);
                    ItemGlow.end();
                }
            } finally { poison$glowPass = false; }
        }
        if (poison$glowPass) return;
        if (knife) {
            if (pass == 0) Balisong.renderFirstPerson();
            ci.cancel();
        }
    }
}
