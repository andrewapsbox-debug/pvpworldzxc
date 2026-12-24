package ru.twoworlds.mixin;

import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import ru.twoworlds.TwoWorlds;

/** Порталы во 2 мире отключены, иначе через них можно перенести вещи в 1 мир. */
@Mixin(Entity.class)
public abstract class PortalMixin {

    @Inject(method = "canUsePortal", at = @At("HEAD"), cancellable = true)
    private void twoworlds$noPortals(boolean ignorePassenger, CallbackInfoReturnable<Boolean> cir) {
        if (((Entity) (Object) this).level().dimension() == TwoWorlds.WORLD2) {
            cir.setReturnValue(false);
        }
    }
}
