package br.arcus.morphshowdown.mixin.client;

import br.arcus.morphshowdown.client.ClientRt;
import com.pixelpitstop.pocketmorph.MorphHitboxResolver;
import com.pixelpitstop.pocketmorph.SyncedDisguiseData;
import net.minecraft.entity.EntityDimensions;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** No Smash o jogador usa a hitbox normal (a do Pokemon e do Real-Time Cobblemon). */
@Mixin(value = MorphHitboxResolver.class, remap = false)
public abstract class MorphHitboxResolverMixin {
    @Inject(method = "apply", at = @At("HEAD"), cancellable = true, remap = false)
    private static void arcus$vanillaHitbox(EntityDimensions vanilla, SyncedDisguiseData data,
                                            CallbackInfoReturnable<EntityDimensions> cir) {
        if (data != null && ClientRt.inSmash(data.ownerUuid())) cir.setReturnValue(vanilla);
    }
}
