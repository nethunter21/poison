package gg.xx.crystal.mixin;

import gg.xx.crystal.module.Modules;
import net.minecraft.block.BlockState;
import net.minecraft.client.particle.Particle;
import net.minecraft.client.particle.ParticleManager;
import net.minecraft.particle.ParticleEffect;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Thins totem / explosion / all particles. Cheap: decided before the particle object is created. */
@Mixin(ParticleManager.class)
public class ParticleManagerMixin {
    @Unique private static final java.util.Random XX_RNG = new java.util.Random();

    @Inject(method = "addParticle(Lnet/minecraft/particle/ParticleEffect;DDDDDD)Lnet/minecraft/client/particle/Particle;", at = @At("HEAD"), cancellable = true)
    private void xx$filter(ParticleEffect effect, double x, double y, double z, double vx, double vy, double vz, CallbackInfoReturnable<Particle> cir) {
        var type = effect.getType();
        float keep = 1;
        if (type == ParticleTypes.TOTEM_OF_UNDYING) {
            if (Modules.TOTEM_POP.on()) keep = Modules.TOTEM_PARTICLES.f() / 100f;
        } else if (type == ParticleTypes.EXPLOSION_EMITTER || type == ParticleTypes.EXPLOSION) {
            if (Modules.EXPLOSIONS.on()) keep = (type == ParticleTypes.EXPLOSION_EMITTER && Modules.EXPLOSION_BIG.get()) ? 0 : Modules.EXPLOSION_PARTICLES.f() / 100f;
        } else if (type == ParticleTypes.POOF || type == ParticleTypes.SMOKE || type == ParticleTypes.LARGE_SMOKE) {
            if (Modules.EXPLOSIONS.on()) keep = Modules.EXPLOSION_PARTICLES.f() / 100f;
        }
        if (Modules.PARTICLE_LIMIT.on()) keep *= Modules.PARTICLE_ALL.f() / 100f;
        if (keep < 1 && XX_RNG.nextFloat() >= keep) cir.setReturnValue(null);
    }

    @Inject(method = "addBlockBreakParticles", at = @At("HEAD"), cancellable = true)
    private void xx$noBreak(BlockPos pos, BlockState state, CallbackInfo ci) {
        if (Modules.PARTICLE_LIMIT.on() && Modules.PARTICLE_BLOCK.get()) ci.cancel();
    }

    @Inject(method = "addBlockBreakingParticles", at = @At("HEAD"), cancellable = true)
    private void xx$noBreaking(BlockPos pos, Direction dir, CallbackInfo ci) {
        if (Modules.PARTICLE_LIMIT.on() && Modules.PARTICLE_BLOCK.get()) ci.cancel();
    }
}
