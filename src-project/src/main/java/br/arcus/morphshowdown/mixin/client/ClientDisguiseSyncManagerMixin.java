package br.arcus.morphshowdown.mixin.client;

import br.arcus.morphshowdown.client.ClientRt;
import com.pixelpitstop.pocketmorph.ClientDisguiseSyncManager;
import net.minecraft.client.network.AbstractClientPlayerEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(value = ClientDisguiseSyncManager.class, remap = false)
public abstract class ClientDisguiseSyncManagerMixin {
    @Inject(method = "hasRemoteDisguise", at = @At("HEAD"), cancellable = true, remap = false)
    private static void arcus$noRemote(AbstractClientPlayerEntity player, CallbackInfoReturnable<Boolean> cir) {
        if (ClientRt.inSmash(player)) cir.setReturnValue(false);
    }
}
