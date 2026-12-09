package br.arcus.morphshowdown.client;

import com.johnn.realtimecobblemon.client.ClientSmash;
import net.minecraft.client.MinecraftClient;
import net.minecraft.entity.Entity;

import java.lang.reflect.Field;
import java.util.Map;
import java.util.UUID;

/** Lado cliente: descobre se um jogador esta no Smash, para escondermos o morph dele. */
public final class ClientRt {
    private static Field controlledField;
    private static boolean reflectionBroken;

    private ClientRt() {}

    /** true se esta entidade (jogador) esta no Smash neste cliente. */
    public static boolean inSmash(Entity e) {
        if (e == null) return false;
        try {
            MinecraftClient mc = MinecraftClient.getInstance();
            if (mc.player != null && e.getUuid().equals(mc.player.getUuid())) {
                return ClientSmash.active();
            }
            Map<Integer, Integer> m = controlled();
            return m != null && m.containsKey(e.getId());
        } catch (Throwable t) {
            return false;
        }
    }

    public static boolean inSmash(UUID playerId) {
        try {
            MinecraftClient mc = MinecraftClient.getInstance();
            if (mc.player == null || playerId == null) return false;
            if (playerId.equals(mc.player.getUuid())) return ClientSmash.active();
            if (mc.world == null) return false;
            return inSmash(mc.world.getPlayerByUuid(playerId));
        } catch (Throwable t) {
            return false;
        }
    }

    public static boolean localInSmash() {
        try {
            return ClientSmash.active();
        } catch (Throwable t) {
            return false;
        }
    }

    /** Mapa interno do Real-Time Cobblemon: id do jogador controlador -> id do Pokemon. */
    @SuppressWarnings("unchecked")
    private static Map<Integer, Integer> controlled() {
        if (reflectionBroken) return null;
        try {
            if (controlledField == null) {
                controlledField = ClientSmash.class.getDeclaredField("CONTROLLED");
                controlledField.setAccessible(true);
            }
            return (Map<Integer, Integer>) controlledField.get(null);
        } catch (Throwable t) {
            reflectionBroken = true;
            System.out.println("[arcus_morphshowdown] nao consegui ler ClientSmash.CONTROLLED (so o jogador local sera tratado): " + t);
            return null;
        }
    }
}
