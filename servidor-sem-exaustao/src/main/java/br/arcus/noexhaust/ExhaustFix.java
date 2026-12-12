package br.arcus.noexhaust;

import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import java.util.function.Consumer;

/**
 * Desliga, em memoria, a opcao {@code defeat.exhausted_enabled} do Cobble Strike.
 *
 * Tudo e feito por reflexao (nada do Cobble Strike e necessario para compilar) e a
 * rotina nunca lanca excecao: se algo nao bater com a versao instalada do Cobble
 * Strike, ela registra um aviso uma unica vez e para de tentar.
 *
 * O Cobble Strike le {@code FxConfig.COMMON.defeat.exhaustedEnabled.get()} no momento
 * em que um Pokemon selvagem chega a 0 HP; por isso basta manter o valor em false.
 * O arquivo {@code config/cobblestrike-common.toml} nao e alterado.
 */
public final class ExhaustFix {

    public enum Result { NOT_INSTALLED, NOT_READY, ALREADY_OFF, SWITCHED_OFF, BROKEN }

    static final String FX_CONFIG_CLASS = "com.cobblestrike.FxConfig";

    private static boolean broken;
    private static boolean loggedNotInstalled;
    private static boolean loggedNotReady;
    private static boolean loggedAlreadyOff;
    private static boolean switchedBefore;

    private ExhaustFix() {}

    public static Result apply(ClassLoader loader, Consumer<String> info, Consumer<String> warn) {
        if (broken) {
            return Result.BROKEN;
        }
        Class<?> fxConfig;
        try {
            fxConfig = Class.forName(FX_CONFIG_CLASS, true, loader);
        } catch (ClassNotFoundException | LinkageError e) {
            if (!loggedNotInstalled) {
                loggedNotInstalled = true;
                info.accept("Cobble Strike nao esta instalado neste servidor; nada a fazer.");
            }
            return Result.NOT_INSTALLED;
        }

        try {
            Object common = fxConfig.getField("COMMON").get(null);
            Object defeat = common.getClass().getField("defeat").get(common);
            Object value = defeat.getClass().getField("exhaustedEnabled").get(defeat);

            Method get = value.getClass().getMethod("get");
            Method set = value.getClass().getMethod("set", Object.class);
            makeAccessible(get);
            makeAccessible(set);

            Object current;
            try {
                current = get.invoke(value);
            } catch (InvocationTargetException e) {
                // Config ainda nao carregada (o Cobble Strike lanca IllegalStateException). Tenta de novo depois.
                if (!loggedNotReady) {
                    loggedNotReady = true;
                    info.accept("Config do Cobble Strike ainda nao carregada; tentando de novo em instantes.");
                }
                return Result.NOT_READY;
            }

            if (Boolean.FALSE.equals(current)) {
                if (!switchedBefore && !loggedAlreadyOff) {
                    loggedAlreadyOff = true;
                    info.accept("defeat.exhausted_enabled ja esta false no Cobble Strike; nada a mudar.");
                }
                return Result.ALREADY_OFF;
            }

            set.invoke(value, Boolean.FALSE);
            info.accept(switchedBefore
                    ? "defeat.exhausted_enabled foi religado (recarga de config?); desligado de novo."
                    : "defeat.exhausted_enabled estava true; desligado em memoria. "
                      + "Pokemon selvagem com 0 HP volta a morrer na hora. O arquivo de config nao foi alterado.");
            switchedBefore = true;
            return Result.SWITCHED_OFF;
        } catch (Throwable t) {
            broken = true;
            Throwable cause = t instanceof InvocationTargetException && t.getCause() != null ? t.getCause() : t;
            warn.accept("Nao consegui desligar a exaustao do Cobble Strike (versao diferente da 0.6.4?): "
                    + cause + ". Use defeat.exhausted_enabled = false em config/cobblestrike-common.toml.");
            return Result.BROKEN;
        }
    }

    private static void makeAccessible(Method m) {
        try {
            m.setAccessible(true);
        } catch (RuntimeException ignored) {
            // metodo ja e publico; segue sem
        }
    }

    /** So para testes. */
    static void resetForTests() {
        broken = false;
        loggedNotInstalled = false;
        loggedNotReady = false;
        loggedAlreadyOff = false;
        switchedBefore = false;
    }
}
