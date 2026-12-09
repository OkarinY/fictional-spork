package br.arcus.morphshowdown.mixin.client;

import br.arcus.morphshowdown.client.ClientRt;
import com.pixelpitstop.pocketmorph.MorphCameraResolver;
import net.minecraft.client.network.AbstractClientPlayerEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** No Smash, o PocketMorph nao mexe na camera (3a e 1a pessoa). A camera e do Real-Time Cobblemon. */
@Mixin(value = MorphCameraResolver.class, remap = false)
public abstract class MorphCameraResolverMixin {
    @Inject(method = "resolve", at = @At("HEAD"), cancellable = true, remap = false)
    private static void arcus$neutralThirdPerson(AbstractClientPlayerEntity player,
                                                 CallbackInfoReturnable<MorphCameraResolver.CameraAdjustment> cir) {
        if (ClientRt.inSmash(player)) cir.setReturnValue(MorphCameraResolver.CameraAdjustment.NONE);
    }

    @Inject(method = "resolveFirstPerson", at = @At("HEAD"), cancellable = true, remap = false)
    private static void arcus$neutralFirstPerson(AbstractClientPlayerEntity player,
                                                 CallbackInfoReturnable<MorphCameraResolver.FirstPersonAdjustment> cir) {
        if (ClientRt.inSmash(player)) cir.setReturnValue(MorphCameraResolver.FirstPersonAdjustment.NONE);
    }
}
