package br.arcus.morphshowdown;

import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;

/**
 * Compat PocketMorph x Real-Time Cobblemon.
 * Regra unica: quem esta no Smash fica com o PocketMorph desligado. Os demais jogadores nao mudam.
 */
public final class MorphShowdown implements ModInitializer {
    public static final String ID = "arcus_morphshowdown";

    public static void log(String msg) {
        System.out.println("[" + ID + "] " + msg);
    }

    @Override
    public void onInitialize() {
        // Rede de seguranca: garante suspend/restore mesmo se algum hook do Smash for perdido
        // (morte, desconexao, erro no meio da sessao).
        ServerTickEvents.END_SERVER_TICK.register(MorphSuspender::tick);
        log("v2.2.1 carregado.");
    }
}
