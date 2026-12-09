package br.arcus.morphshowdown.mixin.client;

import br.arcus.morphshowdown.client.ClientRt;
import com.pixelpitstop.pocketmorph.TransformedPlayerRideRenderManager;
import net.minecraft.client.network.AbstractClientPlayerEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(value = TransformedPlayerRideRenderManager.class, remap = false)
public abstract class TransformedPlayerRideRenderManagerMixin {
    @Inject(method = "resolveMountedRiderCamera", at = @At("HEAD"), cancellable = true, remap = false)
    private static void arcus$neutral(AbstractClientPlayerEntity player, float tickDelta, boolean flag,
                                      CallbackInfoReturnable<TransformedPlayerRideRenderManager.MountedRiderCameraAdjustment> cir) {
        if (ClientRt.inSmash(player)) {
            cir.setReturnValue(TransformedPlayerRideRenderManager.MountedRiderCameraAdjustment.NONE);
        }
    }
}
