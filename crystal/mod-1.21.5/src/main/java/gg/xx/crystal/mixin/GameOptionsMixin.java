package gg.xx.crystal.mixin;

import gg.xx.crystal.feature.Visuals;
import net.minecraft.client.option.GameOptions;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Keeps Fullbright's gamma out of options.txt. */
@Mixin(GameOptions.class)
public class GameOptionsMixin {
    @Inject(method = "write", at = @At("HEAD"))
    private void xx$before(CallbackInfo ci) { Visuals.beforeOptionsWrite(); }

    @Inject(method = "write", at = @At("RETURN"))
    private void xx$after(CallbackInfo ci) { Visuals.afterOptionsWrite(); }
}
