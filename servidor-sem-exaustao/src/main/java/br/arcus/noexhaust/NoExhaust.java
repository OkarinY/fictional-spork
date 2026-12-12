package br.arcus.noexhaust;

import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/** Mod so de servidor: mantem {@code defeat.exhausted_enabled} do Cobble Strike em false. */
public class NoExhaust implements ModInitializer {

    private static final Logger LOG = LoggerFactory.getLogger("ArcusNoExhaust");
    /** 200 ticks = 10 s: cobre o caso de o Cobble Strike recarregar a config e religar a opcao. */
    private static final int RECHECK_TICKS = 200;

    private int ticks;

    @Override
    public void onInitialize() {
        LOG.info("Arcus Sem Exaustao carregado (somente servidor).");
        ServerLifecycleEvents.SERVER_STARTED.register(server -> run());
        ServerTickEvents.END_SERVER_TICK.register(server -> {
            if (++ticks >= RECHECK_TICKS) {
                ticks = 0;
                run();
            }
        });
    }

    private static void run() {
        ExhaustFix.apply(NoExhaust.class.getClassLoader(), LOG::info, LOG::warn);
    }
}
