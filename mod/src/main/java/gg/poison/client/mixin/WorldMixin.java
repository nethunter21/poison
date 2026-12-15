package gg.poison.client.mixin;

import gg.poison.client.module.Modules;
import net.minecraft.world.World;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Weather: client world only, visual. */
@Mixin(World.class)
public abstract class WorldMixin {
    @Inject(method = "getRainGradient", at = @At("HEAD"), cancellable = true)
    private void poison$rain(float delta, CallbackInfoReturnable<Float> cir) {
        if (((World) (Object) this).isClient() && Modules.WEATHER.on()) cir.setReturnValue(Modules.WEATHER_TYPE.is("clear") ? 0f : 1f);
    }

    @Inject(method = "getThunderGradient", at = @At("HEAD"), cancellable = true)
    private void poison$thunder(float delta, CallbackInfoReturnable<Float> cir) {
        if (((World) (Object) this).isClient() && Modules.WEATHER.on()) cir.setReturnValue(Modules.WEATHER_TYPE.is("thunder") ? 1f : 0f);
    }
}
