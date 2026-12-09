package br.arcus.morphshowdown.mixin;

import br.arcus.morphshowdown.MorphSuspender;
import com.pixelpitstop.pocketmorph.SelfBattlerManager;
import com.pixelpitstop.pocketmorph.SyncedDisguiseData;
import net.minecraft.server.network.ServerPlayerEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** O PocketMorph nao deve reagir ao "morph removido" que o proprio compat provoca. */
@Mixin(value = SelfBattlerManager.class, remap = false)
public abstract class SelfBattlerManagerMixin {

    @Inject(method = "handleDisguiseClearedByPlayer", at = @At("HEAD"), cancellable = true, remap = false)
    private static void arcus$ignoreClear(ServerPlayerEntity player, CallbackInfo ci) {
        if (MorphSuspender.isSuspended(player)) ci.cancel();
    }

    @Inject(method = "handleDisguiseStatePotentialChange", at = @At("HEAD"), cancellable = true, remap = false)
    private static void arcus$ignoreChange(ServerPlayerEntity player, SyncedDisguiseData before,
                                           SyncedDisguiseData after, CallbackInfo ci) {
        if (MorphSuspender.isSuspended(player)) ci.cancel();
    }
}
