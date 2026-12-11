package br.arcus.morphshowdown.client;

import com.mojang.brigadier.arguments.StringArgumentType;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.command.v2.ClientCommandManager;
import net.fabricmc.fabric.api.client.command.v2.ClientCommandRegistrationCallback;
import net.fabricmc.fabric.api.client.command.v2.FabricClientCommandSource;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.MinecraftClient;
import net.minecraft.text.Text;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.PrintWriter;
import java.io.StringWriter;
import java.lang.reflect.Field;
import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.CodeSource;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Collection;
import java.util.List;

/**
 * VERSAO DE DIAGNOSTICO. Nao corrige nada: so repete, passo a passo, o que o PocketMorph pede ao Cobblemon
 * para criar o Pokemon "de mentira" do disguise, e mostra o erro real que o PocketMorph engole.
 *
 * Uso (no cliente, ja dentro do servidor):  /morphdiag            (usa pikachu)
 *                                           /morphdiag charizard
 * Resultado: no chat, no latest.log e no arquivo  <pasta do jogo>/morphdiag.txt
 */
public final class MorphDiag implements ClientModInitializer {
    private static final Logger LOG = LoggerFactory.getLogger("arcus_morphshowdown/diag");
    private static final String PP = "com.cobblemon.mod.common.api.pokemon.PokemonProperties";
    private static final String POKEMON = "com.cobblemon.mod.common.pokemon.Pokemon";
    private static final String SPECIES = "com.cobblemon.mod.common.api.pokemon.PokemonSpecies";

    @Override
    public void onInitializeClient() {
        ClientCommandRegistrationCallback.EVENT.register((dispatcher, registryAccess) ->
                dispatcher.register(ClientCommandManager.literal("morphdiag")
                        .executes(ctx -> run(ctx.getSource(), "pikachu"))
                        .then(ClientCommandManager.argument("especie", StringArgumentType.word())
                                .executes(ctx -> run(ctx.getSource(), StringArgumentType.getString(ctx, "especie"))))));
        LOG.info("[MorphDiag] versao de diagnostico carregada. Comando: /morphdiag [especie]");
    }

    // ------------------------------------------------------------------------------------------

    private interface Step {
        Object call() throws Throwable;
    }

    /** Acumula o relatorio completo (arquivo/log) e as linhas curtas (chat). */
    private static final class Report {
        final List<String> full = new ArrayList<>();
        final List<String> chat = new ArrayList<>();

        void both(String s) {
            full.add(s);
            chat.add(s);
        }

        void fullOnly(String s) {
            full.add(s);
        }
    }

    private static int run(FabricClientCommandSource src, String species) {
        Report r = new Report();
        try {
            doRun(r, species);
        } catch (Throwable t) {
            r.both("[MorphDiag] erro inesperado no proprio diagnostico: " + t);
            r.fullOnly(stack(t));
        }
        String stamp = LocalDateTime.now().toString();
        Path out = FabricLoader.getInstance().getGameDir().resolve("morphdiag.txt");
        try {
            List<String> file = new ArrayList<>();
            file.add("=== MorphDiag " + stamp + " ===");
            file.addAll(r.full);
            file.add("");
            Files.write(out, (String.join("\n", file) + "\n").getBytes(StandardCharsets.UTF_8),
                    java.nio.file.StandardOpenOption.CREATE, java.nio.file.StandardOpenOption.APPEND);
        } catch (Throwable t) {
            r.chat.add("[MorphDiag] nao consegui gravar morphdiag.txt: " + t);
        }
        for (String s : r.full) LOG.info("[MorphDiag] {}", s);
        for (String s : r.chat) src.sendFeedback(Text.literal(s));
        src.sendFeedback(Text.literal("[MorphDiag] relatorio completo em: " + out));
        return 1;
    }

    private static void doRun(Report r, String speciesArg) {
        MinecraftClient mc = MinecraftClient.getInstance();
        Object world = mc.world;
        r.both("[MorphDiag] especie de teste: " + speciesArg);
        r.both("[MorphDiag] multiplayer=" + (!mc.isInSingleplayer())
                + "  mundo=" + (world == null ? "NULO" : world.getClass().getName()));
        r.both("[MorphDiag] cobblemon=" + modVersion("cobblemon")
                + "  pocketmorph=" + modVersion("pocketmorph")
                + "  loader=" + modVersion("fabricloader"));

        ClassLoader cl = MorphDiag.class.getClassLoader();

        // 0) Contagem de especies conhecidas pelo cliente
        try {
            Class<?> sp = Class.forName(SPECIES, true, cl);
            Object inst = sp.getField("INSTANCE").get(null);
            String info = "";
            for (String m : new String[]{"getSpecies", "getImplemented"}) {
                try {
                    Object v = inst.getClass().getMethod(m).invoke(inst);
                    info += m + "=" + (v instanceof Collection<?> c ? c.size() : String.valueOf(v)) + " ";
                } catch (Throwable ignored) {
                    info += m + "=n/d ";
                }
            }
            r.both("[MorphDiag] registro de especies do cliente: " + info.trim());
        } catch (Throwable t) {
            r.both("[MorphDiag] registro de especies: nao consegui ler (" + t.getClass().getSimpleName() + ")");
        }

        // 1) parse
        Object props = step(r, "1 PokemonProperties.parse(\"" + speciesArg + "\")", () -> {
            Class<?> ppc = Class.forName(PP, true, cl);
            Method parse = null;
            Object target = null;
            try {
                Field f = ppc.getField("Companion");
                target = f.get(null);
                parse = target.getClass().getMethod("parse", String.class);
            } catch (Throwable ignored) {
            }
            if (parse == null) {
                parse = ppc.getMethod("parse", String.class);
                target = null;
            }
            return parse.invoke(target, speciesArg);
        });
        if (props == null) return;

        // 2) new Pokemon()   (o construtor ja sorteia uma especie: PokemonSpecies.random())
        Object pokemon = step(r, "2 new Pokemon()", () ->
                Class.forName(POKEMON, true, cl).getConstructor().newInstance());

        // 3) props.apply(pokemon)
        if (pokemon != null) {
            final Object p = pokemon;
            step(r, "3 props.apply(pokemon)", () -> {
                for (Method m : props.getClass().getMethods()) {
                    if (m.getName().equals("apply") && m.getParameterCount() == 1 && m.getParameterTypes()[0].isInstance(p)) {
                        m.invoke(props, p);
                        return "ok";
                    }
                }
                throw new NoSuchMethodException("apply(Pokemon) nao encontrado");
            });
            // 4) pokemon.initialize()
            step(r, "4 pokemon.initialize()", () -> p.getClass().getMethod("initialize").invoke(p));
            // 5) props.roll(pokemon)  (evento de shiny de OUTROS mods + escala)
            step(r, "5 props.roll(pokemon)", () -> {
                for (Method m : props.getClass().getMethods()) {
                    if (m.getName().equals("roll") && m.getParameterTypes().length >= 1 && m.getParameterTypes()[0].isInstance(p)) {
                        Object[] args = new Object[m.getParameterCount()];
                        args[0] = p;
                        m.invoke(props, args);
                        return "ok";
                    }
                }
                throw new NoSuchMethodException("roll(Pokemon) nao encontrado");
            });
        }

        // 6) create()  (e o que o PocketMorph chama)
        step(r, "6 props.create()", () -> props.getClass().getMethod("create").invoke(props));

        // 7) createEntity(mundo)  (idem)
        if (world != null) {
            step(r, "7 props.createEntity(mundoCliente)", () -> {
                List<String> seen = new ArrayList<>();
                for (Method m : props.getClass().getMethods()) {
                    if (!m.getName().equals("createEntity")) continue;
                    seen.add(m.getParameterCount() + " param");
                    if (m.getParameterCount() == 1 && m.getParameterTypes()[0].isInstance(world)) {
                        return m.invoke(props, world);
                    }
                }
                throw new NoSuchMethodException("createEntity(1 param aceitando o mundo) nao encontrado; vistos: " + seen);
            });
        } else {
            r.both("[MorphDiag] 7 createEntity: pulado (sem mundo - entre num mundo/servidor antes)");
        }
        r.both("[MorphDiag] fim. Mande o arquivo morphdiag.txt (ou estas linhas do chat).");
    }

    /** Executa um passo; devolve o resultado, ou null se falhou (e registra o erro REAL, sem embrulho). */
    private static Object step(Report r, String name, Step s) {
        try {
            Object v = s.call();
            r.both("[MorphDiag] " + name + " -> OK" + (v == null ? " (retornou null)" : ""));
            return v == null ? Boolean.TRUE : v;
        } catch (Throwable raw) {
            Throwable t = unwrap(raw);
            StackTraceElement[] st = t.getStackTrace();
            StringBuilder where = new StringBuilder();
            for (int i = 0; i < Math.min(3, st.length); i++) {
                where.append("\n      em ").append(st[i]).append("  [").append(jarOf(st[i])).append(']');
            }
            r.both("[MorphDiag] " + name + " -> FALHOU: " + t.getClass().getName() + ": " + t.getMessage() + where);
            r.fullOnly("---- pilha completa do passo '" + name + "' ----");
            r.fullOnly(stackWithJars(raw));
            return null;
        }
    }

    // ------------------------------------------------------------------------------------------

    private static Throwable unwrap(Throwable t) {
        Throwable c = t;
        while ((c instanceof InvocationTargetException || c instanceof java.lang.reflect.UndeclaredThrowableException
                || c instanceof ExceptionInInitializerError) && c.getCause() != null) {
            c = c.getCause();
        }
        return c;
    }

    private static String modVersion(String id) {
        return FabricLoader.getInstance().getModContainer(id)
                .map(c -> c.getMetadata().getVersion().getFriendlyString()).orElse("ausente");
    }

    private static String jarOf(StackTraceElement e) {
        try {
            Class<?> c = Class.forName(e.getClassName(), false, MorphDiag.class.getClassLoader());
            CodeSource cs = c.getProtectionDomain().getCodeSource();
            if (cs == null || cs.getLocation() == null) return "?";
            String p = cs.getLocation().getPath();
            int i = Math.max(p.lastIndexOf('/'), p.lastIndexOf('\\'));
            return i >= 0 ? p.substring(i + 1) : p;
        } catch (Throwable x) {
            return "?";
        }
    }

    private static String stack(Throwable t) {
        StringWriter sw = new StringWriter();
        t.printStackTrace(new PrintWriter(sw));
        return sw.toString();
    }

    /** Pilha completa de toda a cadeia de causas, com o jar de cada frame de classe conhecida. */
    private static String stackWithJars(Throwable top) {
        StringBuilder sb = new StringBuilder();
        Throwable t = top;
        int guard = 0;
        while (t != null && guard++ < 10) {
            sb.append(guard == 1 ? "" : "Caused by: ").append(t.getClass().getName()).append(": ").append(t.getMessage()).append('\n');
            StackTraceElement[] st = t.getStackTrace();
            for (int i = 0; i < Math.min(40, st.length); i++) {
                sb.append("    at ").append(st[i]);
                String j = jarOf(st[i]);
                if (!"?".equals(j)) sb.append("   [").append(j).append(']');
                sb.append('\n');
            }
            if (st.length > 40) sb.append("    ... +").append(st.length - 40).append(" frames\n");
            t = t.getCause();
        }
        return sb.toString();
    }
}
