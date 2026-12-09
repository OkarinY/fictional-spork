package br.arcus.morphshowdown;

import com.johnn.realtimecobblemon.Smash;
import com.pixelpitstop.pocketmorph.GroundMovementAttributeController;
import com.pixelpitstop.pocketmorph.ServerDisguiseSyncManager;
import com.pixelpitstop.pocketmorph.SyncedDisguiseData;
import com.pixelpitstop.pocketmorph.networking.ModPayloads;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.network.ServerPlayerEntity;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Desliga o PocketMorph de UM jogador enquanto ele esta no Smash e restaura depois.
 * Estado "suspenso" = presente no mapa SUSPENDED.
 */
public final class MorphSuspender {
    private static final class Suspended {
        volatile SyncedDisguiseData snapshot; // morph que o jogador tinha (null = nao tinha)
        volatile long lastClear;              // controle de spam do "clear" ao cliente

        Suspended(SyncedDisguiseData snapshot) {
            this.snapshot = snapshot;
        }
    }

    private static final Map<UUID, Suspended> SUSPENDED = new ConcurrentHashMap<>();

    private MorphSuspender() {}

    /** true enquanto o PocketMorph deste jogador esta desligado (os mixins usam isso para travar). */
    public static boolean isSuspended(ServerPlayerEntity player) {
        return SUSPENDED.containsKey(player.getUuid());
    }

    public static void suspend(ServerPlayerEntity player) {
        UUID id = player.getUuid();
        if (SUSPENDED.containsKey(id)) return;

        SyncedDisguiseData snapshot = null;
        try {
            snapshot = ServerDisguiseSyncManager.get(id);
        } catch (Throwable t) {
            MorphShowdown.log("erro lendo morph de " + id + ": " + t);
        }
        // Registra ANTES de limpar: a partir daqui os mixins bloqueiam qualquer novo morph.
        SUSPENDED.put(id, new Suspended(snapshot));

        if (snapshot == null) {
            MorphShowdown.log("Smash iniciado, " + id + " sem morph (so travado).");
            return;
        }
        try {
            boolean wasInvisible = player.isInvisible();
            ModPayloads.clearCachedRemoteSleepState(id);
            ServerDisguiseSyncManager.remove(player);
            GroundMovementAttributeController.remove(player);
            MinecraftServer server = player.getServer();
            if (server != null) {
                // Manda TODOS os clientes (inclusive o proprio jogador) esquecerem o morph dele.
                ModPayloads.broadcastAuthoritativeClear(server, id, "arcus-showdown");
            }
            player.setInvisible(wasInvisible); // o Smash cuida da visibilidade; nao deixa o clear mexer
            player.calculateDimensions();
            MorphShowdown.log("morph de " + id + " desligado para o Smash.");
        } catch (Throwable t) {
            MorphShowdown.log("falha ao desligar morph de " + id + ": " + t);
        }
    }

    public static void restore(ServerPlayerEntity player) {
        UUID id = player.getUuid();
        // Remove ANTES de reaplicar: assim os mixins deixam o upsert passar.
        Suspended s = SUSPENDED.remove(id);
        if (s == null) return;

        SyncedDisguiseData snapshot = s.snapshot;
        if (snapshot == null) return;

        try {
            player.setInvisible(false);
            ServerDisguiseSyncManager.upsert(player, snapshot, true);
            SyncedDisguiseData now = ServerDisguiseSyncManager.get(id);
            if (now == null) {
                ServerDisguiseSyncManager.upsertAdministrative(player, snapshot, "admin-state:arcus-showdown-restore");
                now = ServerDisguiseSyncManager.get(id);
            }
            MinecraftServer server = player.getServer();
            if (now != null && server != null) {
                ModPayloads.broadcastAuthoritativeSyncedState(server, now, "arcus-showdown-restore");
            }
            player.calculateDimensions();
            MorphShowdown.log("morph de " + id + " restaurado: " + (now != null ? "ok" : "FALHOU"));
        } catch (Throwable t) {
            MorphShowdown.log("falha ao restaurar morph de " + id + ": " + t);
        }
    }

    /** Mudanca de morph pedida (admin/comando) durante o Smash: guarda para aplicar ao sair. */
    public static void replaceSnapshot(ServerPlayerEntity player, SyncedDisguiseData data) {
        Suspended s = SUSPENDED.get(player.getUuid());
        if (s != null) s.snapshot = data;
    }

    /** O cliente tentou re-sincronizar um morph durante o Smash: manda ele esquecer de novo (max 1x/s). */
    public static void rejectClientSync(ServerPlayerEntity player) {
        Suspended s = SUSPENDED.get(player.getUuid());
        if (s == null) return;
        long now = System.currentTimeMillis();
        if (now - s.lastClear < 1000L) return;
        s.lastClear = now;
        try {
            MinecraftServer server = player.getServer();
            if (server != null) {
                ModPayloads.broadcastAuthoritativeClear(server, player.getUuid(), "arcus-showdown");
            }
        } catch (Throwable ignored) {
        }
    }

    /** Rede de seguranca por tick: o estado suspenso sempre acompanha o estado real do Smash. */
    public static void tick(MinecraftServer server) {
        for (ServerPlayerEntity player : server.getPlayerManager().getPlayerList()) {
            SelfBattlerBody.tick(player);
            boolean inSmash = Smash.active(player);
            boolean suspended = SUSPENDED.containsKey(player.getUuid());
            if (inSmash && !suspended) {
                suspend(player);
            } else if (!inSmash && suspended) {
                restore(player);
            }
        }
        // Jogador saiu do servidor: esquece. O estado salvo em disco do PocketMorph foi preservado
        // pelo PersistentTransformStateManagerMixin e volta no proximo login.
        SUSPENDED.keySet().removeIf(id -> server.getPlayerManager().getPlayer(id) == null);
    }
}
