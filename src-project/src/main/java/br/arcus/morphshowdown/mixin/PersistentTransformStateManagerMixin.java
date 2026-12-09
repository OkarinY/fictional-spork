package br.arcus.morphshowdown.mixin;

import br.arcus.morphshowdown.MorphSuspender;
import com.pixelpitstop.pocketmorph.PersistentTransformStateManager;
import net.minecraft.server.network.ServerPlayerEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Nao deixa o PocketMorph apagar o morph salvo em disco so porque ele foi suspenso no Smash. */
@Mixin(value = PersistentTransformStateManager.class, remap = false)
public abstract class PersistentTransformStateManagerMixin {

    @Inject(method = "clear", at = @At("HEAD"), cancellable = true, remap = false)
    private static void arcus$keepSaved(ServerPlayerEntity player, String reason, CallbackInfo ci) {
        if (MorphSuspender.isSuspended(player)) ci.cancel();
    }
}
