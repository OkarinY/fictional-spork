package br.arcus.morphshowdown.mixin;

import br.arcus.morphshowdown.MorphSuspender;
import com.pixelpitstop.pocketmorph.ServerDisguiseSyncManager;
import com.pixelpitstop.pocketmorph.SyncedDisguiseData;
import net.minecraft.server.network.ServerPlayerEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Enquanto o jogador esta no Smash, o PocketMorph nao consegue aplicar morph nele. */
@Mixin(value = ServerDisguiseSyncManager.class, remap = false)
public abstract class ServerDisguiseSyncManagerMixin {

    // Descritor em nomes intermediary (os de producao), igual ao jar anterior.
    @Inject(method = "upsert(Lnet/minecraft/class_3222;Lcom/pixelpitstop/pocketmorph/SyncedDisguiseData;Z)V",
            at = @At("HEAD"), cancellable = true, remap = false)
    private static void arcus$blockSync(ServerPlayerEntity player, SyncedDisguiseData data, boolean flag,
                                        CallbackInfo ci) {
        if (MorphSuspender.isSuspended(player)) {
            MorphSuspender.rejectClientSync(player);
            ci.cancel();
        }
    }

    @Inject(method = "upsertAdministrative", at = @At("HEAD"), cancellable = true, remap = false)
    private static void arcus$deferAdmin(ServerPlayerEntity player, SyncedDisguiseData data, String reason,
                                         CallbackInfo ci) {
        if (MorphSuspender.isSuspended(player)) {
            MorphSuspender.replaceSnapshot(player, data); // aplica quando sair do Smash
            ci.cancel();
        }
    }
}
