package br.arcus.morphshowdown;

import com.cobblemon.mod.common.Cobblemon;
import com.cobblemon.mod.common.entity.pokemon.PokemonEntity;
import com.cobblemon.mod.common.pokemon.Pokemon;
import com.johnn.realtimecobblemon.Smash;
import com.johnn.realtimecobblemon.duel.Duels;
import com.pixelpitstop.pocketmorph.ServerDisguiseSyncManager;
import kotlin.Unit;
import net.minecraft.entity.Entity;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.text.Text;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * O Real-Time Cobblemon exige um Pokemon do jogador em campo para entrar no Smash.
 * Quem esta morphado nao tem um, entao usamos o "self battler" do PocketMorph como esse Pokemon.
 * So age para jogadores morphados; os demais seguem o fluxo normal do Real-Time Cobblemon.
 */
public final class SelfBattlerBody {
    /** jogador -> Pokemon que NOS soltamos (para recolher quando o Smash acabar). */
    private static final Map<UUID, UUID> SPAWNED = new ConcurrentHashMap<>();

    private SelfBattlerBody() {}

    /** @return true se tratamos a tecla do Smash (o mixin cancela o fluxo original). */
    public static boolean tryStart(ServerPlayerEntity player, int targetId) {
        try {
            if (Smash.session(player) != null) return false;                 // ja esta no Smash (a tecla sai dele)
            if (Duels.groupOf(player) != null) return false;                 // em duelo/grupo: nao mexe
            if (ServerDisguiseSyncManager.get(player.getUuid()) == null) return false; // sem morph: fluxo normal

            Entity target = player.getWorld().getEntityById(targetId);
            if (target instanceof PokemonEntity pe
                    && player.getUuid().equals(pe.getPokemon().getOwnerUUID())) return false; // clicou no proprio Pokemon
            if (Smash.findOwn(player) != null) return false;                 // ja tem Pokemon em campo: fluxo normal

            Pokemon battler = findSelfBattler(player);
            if (battler == null) {
                MorphShowdown.log("jogador " + player.getUuid() + " morphado mas sem self battler na party.");
                return false;
            }
            if (battler.isFainted()) {
                player.sendMessage(Text.literal("Seu Pokemon esta desmaiado. Cure-o antes de entrar no Smash."), true);
                return true;
            }

            PokemonEntity entity = battler.getEntity();
            boolean spawned = false;
            if (entity == null || !entity.isAlive()) {
                entity = battler.sendOut((ServerWorld) player.getWorld(), player.getPos(), null, e -> Unit.INSTANCE);
                if (entity == null) {
                    MorphShowdown.log("falha ao soltar o self battler de " + player.getUuid());
                    return false;
                }
                spawned = true;
                SPAWNED.put(player.getUuid(), battler.getUuid());
                entity.calculateDimensions();
            }

            Text msg = Smash.start(player, entity);
            if (msg != null) player.sendMessage(msg, true);

            if (spawned && !Smash.active(player)) { // Smash recusou: nao deixa o Pokemon solto por ai
                SPAWNED.remove(player.getUuid());
                battler.recall();
            }
            return true;
        } catch (Throwable t) {
            MorphShowdown.log("erro no auto-envio do self battler: " + t);
            return false;
        }
    }

    /** Chamado todo tick por jogador: recolhe o Pokemon que soltamos quando o Smash acaba. */
    public static void tick(ServerPlayerEntity player) {
        UUID pokemonId = SPAWNED.get(player.getUuid());
        if (pokemonId == null || Smash.active(player)) return;
        SPAWNED.remove(player.getUuid());
        try {
            for (Pokemon p : Cobblemon.INSTANCE.getStorage().getParty(player)) {
                if (p.getUuid().equals(pokemonId)) {
                    if (p.getEntity() != null) p.recall();
                    return;
                }
            }
        } catch (Throwable t) {
            MorphShowdown.log("erro ao recolher o self battler: " + t);
        }
    }

    private static Pokemon findSelfBattler(ServerPlayerEntity player) {
        for (Pokemon p : Cobblemon.INSTANCE.getStorage().getParty(player)) {
            NbtCompound d = p.getPersistentData();
            if (d.getBoolean("PocketMorphSelfBattler") || !d.getString("PocketMorphSelfBattlerKey").isBlank()) {
                return p;
            }
        }
        return null;
    }
}
