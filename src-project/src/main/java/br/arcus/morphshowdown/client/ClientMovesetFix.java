package br.arcus.morphshowdown.client;

import net.fabricmc.api.EnvType;
import net.fabricmc.loader.api.FabricLoader;

import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.Map;

/**
 * Correcao para o PocketMorph + Cobblemon 1.8.x em SERVIDOR DEDICADO.
 *
 * Problema (provado pelo /morphdiag): o PocketMorph cria no cliente um Pokemon "de mentira" com
 * PokemonProperties.create(). Isso chama Pokemon.initialize() -> initializeMovesetFromDefault(), que no
 * Cobblemon 1.8.x faz CobblemonMovesetBuilders.getOrThrow("cobblemon:wild"). Esse registro (moveset_builders)
 * e dado de SERVIDOR e NAO e enviado ao cliente, entao num servidor dedicado ele esta vazio no cliente e a
 * chamada lanca "Unknown MovesetBuilder id: cobblemon:wild". O PocketMorph engole o erro e repete todo tick.
 * No mundo solo funciona porque o servidor integrado (mesma JVM) preenche esse mesmo registro.
 *
 * Solucao: so no CLIENTE e so quando o registro esta vazio, marcamos o Pokemon como "cliente" antes do
 * initializeMovesetFromDefault(). O proprio Cobblemon ja trata Pokemon de cliente assim (ele cai no ramo
 * "if (isClient) { moveset = golpe excepcional; return }" e nunca consulta o registro). E exatamente o estado
 * em que o Pokemon fica logo depois, quando vira uma PokemonEntity no cliente.
 *
 * Tudo aqui e a prova de falhas: qualquer erro e ignorado (no maximo fica como antes).
 */
public final class ClientMovesetFix {
    private static final String REGISTRY = "com.cobblemon.mod.common.CobblemonMovesetBuilders";

    private static Method getMap;
    private static Object registryInstance;
    private static Field isClientField;
    private static boolean broken;
    private static boolean logged;

    private ClientMovesetFix() {}

    /** Chamado no inicio de Pokemon.initializeMovesetFromDefault(). */
    public static void beforeInitialize(Object pokemon) {
        boolean client;
        try {
            client = FabricLoader.getInstance().getEnvironmentType() == EnvType.CLIENT;
        } catch (Throwable t) {
            return;
        }
        beforeInitialize(pokemon, client);
    }

    /** Separado so para poder testar sem o Fabric. */
    static void beforeInitialize(Object pokemon, boolean clientEnvironment) {
        if (broken || pokemon == null || !clientEnvironment) return;
        try {
            if (!registryEmpty()) return; // servidor integrado/solo: registro cheio, nada a fazer
            Field f = isClientField(pokemon.getClass());
            if (f == null || f.getBoolean(pokemon)) return;
            f.setBoolean(pokemon, true);
            if (!logged) {
                logged = true;
                System.out.println("[arcus_morphshowdown] Cobblemon: registro moveset_builders vazio no cliente "
                        + "(servidor dedicado); Pokemon de previa tratado como cliente.");
            }
        } catch (Throwable t) {
            broken = true;
            System.out.println("[arcus_morphshowdown] ClientMovesetFix desativado: " + t);
        }
    }

    private static boolean registryEmpty() throws Exception {
        if (getMap == null) {
            Class<?> c = Class.forName(REGISTRY, true, ClientMovesetFix.class.getClassLoader());
            registryInstance = c.getField("INSTANCE").get(null);
            getMap = c.getMethod("getMovesetBuilders");
        }
        Object m = getMap.invoke(registryInstance);
        return m instanceof Map<?, ?> map && map.isEmpty();
    }

    private static Field isClientField(Class<?> type) {
        if (isClientField != null && isClientField.getDeclaringClass().isAssignableFrom(type)) return isClientField;
        for (Class<?> c = type; c != null && c != Object.class; c = c.getSuperclass()) {
            try {
                Field f = c.getDeclaredField("isClient");
                f.setAccessible(true);
                if (f.getType() == boolean.class) {
                    isClientField = f;
                    return f;
                }
            } catch (NoSuchFieldException ignored) {
            }
        }
        broken = true;
        System.out.println("[arcus_morphshowdown] ClientMovesetFix desativado: campo isClient nao encontrado.");
        return null;
    }
}
