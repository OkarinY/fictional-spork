package br.arcus.morphshowdown.mixin.client;

import br.arcus.morphshowdown.client.ClientRt;
import com.pixelpitstop.pocketmorph.RemoteDisguiseRenderManager;
import net.minecraft.client.network.AbstractClientPlayerEntity;
import net.minecraft.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** No Smash, o PocketMorph nao desenha o morph (remoto) desse jogador. */
@Mixin(value = RemoteDisguiseRenderManager.class, remap = false)
public abstract class RemoteDisguiseRenderManagerMixin {
    @Inject(method = "getRenderableEntity", at = @At("HEAD"), cancellable = true, remap = false)
    private static void arcus$hide(AbstractClientPlayerEntity player, float tickDelta,
                                   CallbackInfoReturnable<Entity> cir) {
        if (ClientRt.inSmash(player)) cir.setReturnValue(null);
    }
}
