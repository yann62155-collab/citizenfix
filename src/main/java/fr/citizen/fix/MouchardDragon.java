package fr.citizen.fix;

import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.ItemStack;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Diagnostic temporaire : quand un joueur ne peut pas agir sur un dragon (nourrir, monter...), on écrit dans les logs
 * ce qui l'a bloqué (action WorldGuard ou interaction annulée par un autre mod), pour pouvoir le débloquer.
 * Au plus une ligne par joueur et par cause toutes les 30 secondes.
 */
final class MouchardDragon {
    private static final double RAYON = 10;
    private static final long ATTENTE_MS = 30_000L;
    private static final Map<String, Long> DERNIER = new ConcurrentHashMap<>();

    private MouchardDragon() {}

    static void init() {
        NeoForge.EVENT_BUS.addListener(EventPriority.LOWEST, true, PlayerInteractEvent.EntityInteract.class,
                e -> interaction(e.getEntity(), e.getTarget(), e.getItemStack(), e.isCanceled(), "EntityInteract"));
        NeoForge.EVENT_BUS.addListener(EventPriority.LOWEST, true, PlayerInteractEvent.EntityInteractSpecific.class,
                e -> interaction(e.getEntity(), e.getTarget(), e.getItemStack(), e.isCanceled(), "EntityInteractSpecific"));
    }

    private static void interaction(Object joueur, Entity cible, ItemStack enMain, boolean annule, String type) {
        if (!annule || !(joueur instanceof ServerPlayer sp) || cible == null || !WorldGuardCompat.isDragon(cible)) return;
        if (!libre(sp.getGameProfile().getName() + ":" + type)) return;
        CitizenFix.LOGGER.warn("Citizen Fix [diagnostic dragon] : interaction de {} avec {} annulée ({}), objet en main : {}",
                sp.getGameProfile().getName(), BuiltInRegistries.ENTITY_TYPE.getKey(cible.getType()), type,
                enMain.isEmpty() ? "rien" : BuiltInRegistries.ITEM.getKey(enMain.getItem()));
    }

    /** Refus WorldGuard que Citizen Fix n'a pas levé : on le note s'il concerne un joueur à côté d'un dragon. */
    static void refusWorldGuard(Object decision, String action) {
        try {
            ServerPlayer sp = null;
            for (String m : new String[]{"getPlayer", "getActor", "getEntity", "getSource"}) {
                if (WorldGuardCompat.call(decision, m) instanceof ServerPlayer p) { sp = p; break; }
            }
            if (sp == null) return;
            boolean dragonProche = !sp.level().getEntities(sp, sp.getBoundingBox().inflate(RAYON), WorldGuardCompat::isDragon).isEmpty();
            if (!dragonProche) return;
            if (!libre(sp.getGameProfile().getName() + ":" + action)) return;
            Object pos = WorldGuardCompat.call(decision, "getPos");
            ItemStack main = sp.getMainHandItem();
            CitizenFix.LOGGER.warn("Citizen Fix [diagnostic dragon] : WorldGuard refuse « {} » à {} près d'un dragon (pos {}, objet en main : {}, événement {})",
                    action, sp.getGameProfile().getName(), pos instanceof BlockPos b ? b.toShortString() : String.valueOf(pos),
                    main.isEmpty() ? "rien" : BuiltInRegistries.ITEM.getKey(main.getItem()), decision.getClass().getSimpleName());
        } catch (Throwable ignored) {
        }
    }

    private static boolean libre(String cle) {
        long now = System.currentTimeMillis();
        Long avant = DERNIER.get(cle);
        if (avant != null && now - avant < ATTENTE_MS) return false;
        DERNIER.put(cle, now);
        return true;
    }
}
