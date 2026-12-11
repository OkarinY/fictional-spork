package br.arcus.morphshowdown.mixin.client;

import br.arcus.morphshowdown.client.ClientMovesetFix;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Ver {@link ClientMovesetFix}. Alvo por nome (sem depender das classes do Cobblemon na compilacao).
 * Config separada e NAO obrigatoria: se o Cobblemon mudar e o alvo sumir, so esta correcao e desligada.
 */
@Mixin(targets = "com.cobblemon.mod.common.pokemon.Pokemon", remap = false)
public abstract class PokemonMovesetClientFallbackMixin {
    @Inject(method = "initializeMovesetFromDefault", at = @At("HEAD"), remap = false, require = 0)
    private void arcus$clientMovesetFallback(CallbackInfo ci) {
        ClientMovesetFix.beforeInitialize(this);
    }
}
