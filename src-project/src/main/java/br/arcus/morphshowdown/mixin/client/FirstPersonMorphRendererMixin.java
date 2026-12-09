package br.arcus.morphshowdown.mixin.client;

import br.arcus.morphshowdown.client.ClientRt;
import com.pixelpitstop.pocketmorph.FirstPersonMorphRenderer;
import net.fabricmc.fabric.api.client.rendering.v1.WorldRenderContext;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(value = FirstPersonMorphRenderer.class, remap = false)
public abstract class FirstPersonMorphRendererMixin {
    @Inject(method = "afterEntities", at = @At("HEAD"), cancellable = true, remap = false)
    private static void arcus$skip(WorldRenderContext ctx, CallbackInfo ci) {
        if (ClientRt.localInSmash()) ci.cancel();
    }
}
