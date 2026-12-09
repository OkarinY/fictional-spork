package br.arcus.morphshowdown.mixin;

import br.arcus.morphshowdown.MorphSuspender;
import br.arcus.morphshowdown.SelfBattlerBody;
import com.cobblemon.mod.common.entity.pokemon.PokemonEntity;
import com.johnn.realtimecobblemon.Smash;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.text.Text;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(value = Smash.class, remap = false)
public abstract class SmashMixin {

    /** Tecla do Smash: se o jogador esta morphado e sem Pokemon em campo, solta o self battler e inicia. */
    @Inject(method = "onToggle", at = @At("HEAD"), cancellable = true, remap = false)
    private static void arcus$selfBattlerBody(ServerPlayerEntity player, int targetId, CallbackInfo ci) {
        if (SelfBattlerBody.tryStart(player, targetId)) ci.cancel();
    }

    /** Smash.start terminou: se a sessao realmente comecou, desliga o PocketMorph do jogador. */
    @Inject(method = "start", at = @At("RETURN"), remap = false)
    private static void arcus$onStart(ServerPlayerEntity player, PokemonEntity pokemon,
                                      CallbackInfoReturnable<Text> cir) {
        if (!Smash.active(player)) return;
        MorphSuspender.suspend(player);
    }

    /** Smash.end terminou: se a sessao realmente acabou, restaura o morph. */
    @Inject(method = "end", at = @At("TAIL"), remap = false)
    private static void arcus$afterEnd(ServerPlayerEntity player, Text message, boolean flag,
                                       CallbackInfo ci) {
        if (Smash.active(player)) return;
        MorphSuspender.restore(player);
    }
}
