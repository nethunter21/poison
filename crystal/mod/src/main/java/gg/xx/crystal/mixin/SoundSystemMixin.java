package gg.xx.crystal.mixin;

import gg.xx.crystal.module.Modules;
import net.minecraft.client.sound.SoundInstance;
import net.minecraft.client.sound.SoundSystem;
import net.minecraft.sound.SoundEvents;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Separate volume for explosions and totem pops. */
@Mixin(SoundSystem.class)
public class SoundSystemMixin {
    @Inject(method = "getAdjustedVolume(Lnet/minecraft/client/sound/SoundInstance;)F", at = @At("RETURN"), cancellable = true)
    private void xx$volume(SoundInstance sound, CallbackInfoReturnable<Float> cir) {
        var id = sound.getId();
        if (Modules.EXPLOSIONS.on() && id.equals(SoundEvents.ENTITY_GENERIC_EXPLODE.value().id()))
            cir.setReturnValue(cir.getReturnValueF() * Modules.EXPLOSION_VOLUME.f() / 100f);
        else if (Modules.TOTEM_POP.on() && id.equals(SoundEvents.ITEM_TOTEM_USE.id()))
            cir.setReturnValue(cir.getReturnValueF() * Modules.TOTEM_VOLUME.f() / 100f);
    }
}
