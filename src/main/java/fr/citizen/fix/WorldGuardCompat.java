package fr.citizen.fix;

import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.vehicle.VehicleEntity;
import net.minecraft.world.level.Level;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.level.BlockGrowFeatureEvent;
import net.neoforged.neoforge.event.server.ServerStartedEvent;

import java.lang.reflect.Method;
import java.util.Locale;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Consumer;

/**
 * WorldGuard (port NeoForge de.kuro.worldguard) ne doit pas empêcher :
 *  - quoi que ce soit avec les dragons (Book of Dragons, Ice and Fire) : nourrir, monter, combattre, éclosion des œufs ;
 *  - de monter dans un véhicule (avion, dirigeable...), de s'asseoir sur un siège, d'utiliser un support d'armure ;
 *  - les arbres de pousser.
 * Le reste de la protection (casser, poser, coffres...) n'est pas touché. Les règles de Citizen Factions
 * (qui peut monter quel dragon) et de Citizen Métiers s'appliquent toujours : elles ne passent pas par WorldGuard.
 */
final class WorldGuardCompat {
    private static final String EVENT = "de.kuro.worldguard.api.ProtectionDecisionEvent";
    private static final Set<String> SEEN = ConcurrentHashMap.newKeySet();
    private static volatile boolean registered;

    private WorldGuardCompat() { }

    static void init() {
        // arbres : si un mod de protection annule la pousse d'un arbre, on la remet (priorité la plus basse = en dernier)
        NeoForge.EVENT_BUS.addListener(EventPriority.LOWEST, true, BlockGrowFeatureEvent.class, e -> {
            if (e.isCanceled()) e.setCanceled(false);
        });
        NeoForge.EVENT_BUS.addListener(ServerStartedEvent.class, e -> register());
    }

    @SuppressWarnings({"unchecked", "rawtypes"})
    private static void register() {
        if (registered) return;
        Class<?> ev = find();
        if (ev == null) {
            CitizenFix.LOGGER.info("Citizen Fix : port WorldGuard absent, rien à adapter.");
            return;
        }
        try {
            Object[] actions = ev.getMethod("getAction").getReturnType().getEnumConstants();
            if (actions != null) CitizenFix.LOGGER.info("Citizen Fix : actions WorldGuard connues : {}", java.util.Arrays.toString(actions));
        } catch (Throwable ignored) { }
        try {
            Consumer handler = (Consumer<Object>) WorldGuardCompat::onDecision;
            NeoForge.EVENT_BUS.addListener(EventPriority.LOWEST, true, (Class) ev, handler);
            registered = true;
            CitizenFix.LOGGER.info("Citizen Fix : accroché à WorldGuard (montures, sièges, arbres).");
        } catch (Throwable t) {
            CitizenFix.LOGGER.error("Citizen Fix : impossible de s'accrocher à WorldGuard", t);
        }
    }

    private static Class<?> find() {
        for (ClassLoader cl : new ClassLoader[]{WorldGuardCompat.class.getClassLoader(), Thread.currentThread().getContextClassLoader(), ClassLoader.getSystemClassLoader()}) {
            if (cl == null) continue;
            try { return Class.forName(EVENT, false, cl); } catch (Throwable ignored) { }
        }
        return null;
    }

    private static void onDecision(Object e) {
        try {
            if (Boolean.TRUE.equals(call(e, "isAllowed"))) return;
            String action = String.valueOf(call(e, "getAction")).toUpperCase(Locale.ROOT);
            if (shouldAllow(e, action)) {
                e.getClass().getMethod("setAllowed", boolean.class).invoke(e, true);
                if (SEEN.add("ok:" + action)) CitizenFix.LOGGER.info("Citizen Fix : WorldGuard autorise désormais « {} » (monture, siège ou pousse)", action);
            } else {
                if (SEEN.add("no:" + action)) CitizenFix.LOGGER.info("Citizen Fix : refus WorldGuard laissé tel quel pour « {} »", action);
                MouchardDragon.refusWorldGuard(e, action);
            }
        } catch (Throwable t) {
            if (SEEN.add("err")) CitizenFix.LOGGER.warn("Citizen Fix : erreur sur une décision WorldGuard", t);
        }
    }

    private static boolean shouldAllow(Object e, String action) {
        Set<String> w = Set.of(action.split("[_\\- ]+"));
        // pousse des arbres et des plantes
        if (any(w, "GROW", "GROWTH", "SAPLING", "TREE", "TREES")) return true;
        // monter / descendre / s'asseoir
        if (any(w, "RIDE", "RIDING", "MOUNT", "VEHICLE", "SIT", "SEAT")) return true;
        // supports d'armure : mettre / reprendre son équipement
        if (w.contains("ARMOR") && w.contains("STAND")) return true;
        // interaction avec une entité : seulement dragons, véhicules et sièges
        Entity target = entityOf(e);
        // dragons (Book of Dragons, Ice and Fire) : tout est permis, qu'ils subissent l'action ou qu'ils la fassent
        // (nourrir, apprivoiser, combattre, attaquer joueurs et dragons, éclore / apparaître)
        if (target != null && isDragon(target)) return true;
        if (call(e, "getActor") instanceof Entity actor && isDragon(actor)) return true;
        if (actorDragon(e)) return true;
        if (any(w, "SPAWN", "SPAWNING", "HATCH", "EGG") && eggOrDragonAt(e)) return true;
        if (target != null && any(w, "ENTITY", "INTERACT", "USE", "FEED", "TAME", "BREED")) return isRideable(target);
        // clic sur un bloc siège (Create...)
        if (any(w, "USE", "INTERACT")) {
            Object pos = call(e, "getPos"), lvl = call(e, "getLevel");
            if (pos instanceof BlockPos p && lvl instanceof Level level) {
                return isSeat(BuiltInRegistries.BLOCK.getKey(level.getBlockState(p).getBlock()));
            }
        }
        return false;
    }

    private static boolean any(Set<String> words, String... wanted) {
        for (String x : wanted) if (words.contains(x)) return true;
        return false;
    }

    private static Entity entityOf(Object e) {
        for (String m : new String[]{"getTarget", "getEntity", "getTargetEntity", "getVehicle"}) {
            if (call(e, m) instanceof Entity en) return en;
        }
        return null;
    }

    private static boolean isRideable(Entity en) {
        if (en instanceof VehicleEntity) return true; // bateaux, wagonnets
        if (en instanceof net.minecraft.world.entity.decoration.ArmorStand) return true; // supports d'armure
        ResourceLocation id = BuiltInRegistries.ENTITY_TYPE.getKey(en.getType());
        String ns = id.getNamespace(), path = id.getPath();
        return ns.equals("bookofdragons")
                || ns.equals("iceandfire") && path.contains("dragon")
                || ns.equals("immersive_aircraft")
                || path.contains("seat") || path.contains("dragon") || path.contains("airship") || path.contains("contraption");
    }

    /** Le dragon peut aussi être transmis comme source ou attaquant (souffle, morsure). */
    private static boolean actorDragon(Object e) {
        for (String m : new String[]{"getAttacker", "getSource", "getSourceEntity", "getCause", "getSpawnedEntity"}) {
            if (call(e, m) instanceof Entity en && isDragon(en)) return true;
        }
        return false;
    }

    /** Apparition d'un dragon ou éclosion d'un œuf Book of Dragons. */
    private static boolean eggOrDragonAt(Object e) {
        Object pos = call(e, "getPos"), lvl = call(e, "getLevel");
        if (pos instanceof BlockPos p && lvl instanceof Level level) {
            ResourceLocation id = BuiltInRegistries.BLOCK.getKey(level.getBlockState(p).getBlock());
            if (id != null && id.getNamespace().equals("bookofdragons")) return true;
        }
        return false;
    }

    static boolean isDragon(Entity en) {
        ResourceLocation id = BuiltInRegistries.ENTITY_TYPE.getKey(en.getType());
        return id.getNamespace().equals("bookofdragons") || id.getPath().contains("dragon");
    }

    private static boolean isSeat(ResourceLocation id) {
        if (id == null) return false;
        String p = id.getPath();
        return p.contains("seat") || p.contains("chair") || p.contains("bench") || p.contains("stool");
    }

    static Object call(Object o, String method) {
        if (o == null) return null;
        try {
            Method m = o.getClass().getMethod(method);
            return m.invoke(o);
        } catch (Throwable t) {
            return null;
        }
    }
}
