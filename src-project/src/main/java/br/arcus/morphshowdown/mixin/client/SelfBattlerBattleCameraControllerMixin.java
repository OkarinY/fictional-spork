package br.arcus.morphshowdown.mixin.client;

import br.arcus.morphshowdown.client.ClientRt;
import com.pixelpitstop.pocketmorph.SelfBattlerBattleCameraController;
import net.minecraft.client.MinecraftClient;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(value = SelfBattlerBattleCameraController.class, remap = false)
public abstract class SelfBattlerBattleCameraControllerMixin {
    @Inject(method = "resolveBattleCamera", at = @At("HEAD"), cancellable = true, remap = false)
    private static void arcus$neutral(MinecraftClient client, float tickDelta, boolean flag,
                                      CallbackInfoReturnable<SelfBattlerBattleCameraController.BattleCameraAdjustment> cir) {
        if (ClientRt.localInSmash()) {
            cir.setReturnValue(new SelfBattlerBattleCameraController.BattleCameraAdjustment(false, null, 0.0f, null, null));
        }
    }
}
