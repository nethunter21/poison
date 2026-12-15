package gg.xx.crystal.mixin;

import gg.xx.crystal.feature.Pops;
import gg.xx.crystal.module.Modules;
import net.minecraft.client.network.AbstractClientPlayerEntity;
import net.minecraft.client.render.entity.PlayerEntityRenderer;
import net.minecraft.client.render.entity.state.PlayerEntityRenderState;
import net.minecraft.text.Text;
import net.minecraft.text.TextColor;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** "-3" pop counter after the nametag. */
@Mixin(PlayerEntityRenderer.class)
public class PlayerEntityRendererMixin {
    @Inject(method = "updateRenderState(Lnet/minecraft/client/network/AbstractClientPlayerEntity;Lnet/minecraft/client/render/entity/state/PlayerEntityRenderState;F)V", at = @At("TAIL"))
    private void xx$tag(AbstractClientPlayerEntity p, PlayerEntityRenderState s, float d, CallbackInfo ci) {
        if (!Modules.POPS.on() || !Modules.POPS_TAG.get() || s.displayName == null) return;
        int n = Pops.of(p.getUuid());
        if (n <= 0) return;
        int c = n >= 6 ? 0xFF4D6A : n >= 3 ? 0xFFC23F : (Modules.accent() & 0xFFFFFF);
        s.displayName = s.displayName.copy().append(Text.literal(" -" + n).styled(st -> st.withColor(TextColor.fromRgb(c)).withBold(true)));
    }
}
