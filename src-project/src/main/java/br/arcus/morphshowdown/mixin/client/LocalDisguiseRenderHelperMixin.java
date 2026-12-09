package br.arcus.morphshowdown.mixin.client;

import br.arcus.morphshowdown.client.ClientRt;
import com.pixelpitstop.pocketmorph.LocalDisguiseRenderHelper;
import net.minecraft.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(value = LocalDisguiseRenderHelper.class, remap = false)
public abstract class LocalDisguiseRenderHelperMixin {
    @Inject(method = "shouldForceThirdPersonVisibility", at = @At("HEAD"), cancellable = true, remap = false)
    private static void arcus$noForce(Entity e, CallbackInfoReturnable<Boolean> cir) {
        if (ClientRt.inSmash(e)) cir.setReturnValue(false);
    }
}
