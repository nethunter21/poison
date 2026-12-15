package gg.xx.crystal.mixin;

import net.minecraft.client.option.SimpleOption;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

/** Lets Fullbright push gamma past the slider's range without saving it. */
@Mixin(SimpleOption.class)
public interface SimpleOptionAccessor {
    @Accessor("value") Object xx$get();
    @Accessor("value") void xx$set(Object v);
}
