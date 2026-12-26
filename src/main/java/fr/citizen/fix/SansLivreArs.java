package fr.citizen.fix;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.item.crafting.RecipeManager;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.TagsUpdatedEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.server.ServerStartedEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;
import net.neoforged.neoforge.server.ServerLifecycleHooks;

import java.util.ArrayList;
import java.util.List;

/**
 * Ars Nouveau ne se fabrique pas sur Citizen :
 *  - toutes ses recettes (établi, four, appareil d'enchantement, glyphes, imprégnation...) et toutes celles
 *    qui donnent un objet Ars Nouveau sont retirées au démarrage et à chaque /reload ;
 *  - tous les objets Ars Nouveau sont retirés de l'inventaire des joueurs, à la connexion (dont le livre
 *    donné à l'arrivée) puis toutes les 5 secondes.
 * Sans Ars Nouveau, rien n'est fait.
 */
final class SansLivreArs {
    private static final ResourceLocation LIVRE = ResourceLocation.fromNamespaceAndPath("ars_nouveau", "worn_notebook");

    private SansLivreArs() {}

    static void init() {
        NeoForge.EVENT_BUS.addListener(SansLivreArs::onDemarrage);
        NeoForge.EVENT_BUS.addListener(SansLivreArs::onReload);
        NeoForge.EVENT_BUS.addListener(SansLivreArs::onConnexion);
        NeoForge.EVENT_BUS.addListener(SansLivreArs::onTick);
    }

    private static Item livre() {
        return BuiltInRegistries.ITEM.containsKey(LIVRE) ? BuiltInRegistries.ITEM.get(LIVRE) : null;
    }

    private static void onDemarrage(ServerStartedEvent event) {
        retirerRecettes(event.getServer());
    }

    private static void onReload(TagsUpdatedEvent event) {
        if (event.getUpdateCause() != TagsUpdatedEvent.UpdateCause.SERVER_DATA_LOAD) return;
        MinecraftServer server = ServerLifecycleHooks.getCurrentServer();
        if (server != null) retirerRecettes(server);
    }

    private static void retirerRecettes(MinecraftServer server) {
        Item livre = livre();
        if (livre == null) return;
        RecipeManager rm = server.getRecipeManager();
        List<RecipeHolder<?>> garder = new ArrayList<>();
        int retirees = 0;
        for (RecipeHolder<?> r : rm.getRecipes()) {
            ItemStack res;
            try {
                res = r.value().getResultItem(server.registryAccess());
            } catch (Throwable t) {
                res = ItemStack.EMPTY;
            }
            boolean ars = r.id().getNamespace().equals("ars_nouveau")
                    || !res.isEmpty() && BuiltInRegistries.ITEM.getKey(res.getItem()).getNamespace().equals("ars_nouveau");
            if (ars) {
                retirees++;
            } else {
                garder.add(r);
            }
        }
        if (retirees > 0) {
            rm.replaceRecipes(garder);
            CitizenFix.LOGGER.info("Citizen Fix : {} recette(s) d'Ars Nouveau retirée(s).", retirees);
        }
    }

    private static boolean estArs(ItemStack s) {
        return !s.isEmpty() && BuiltInRegistries.ITEM.getKey(s.getItem()).getNamespace().equals("ars_nouveau");
    }

    /** Retire tous les objets Ars Nouveau de l'inventaire (sac, armure, main secondaire, grille de craft). */
    private static void vider(ServerPlayer sp) {
        int n = sp.getInventory().clearOrCountMatchingItems(SansLivreArs::estArs, -1, sp.inventoryMenu.getCraftSlots());
        if (estArs(sp.containerMenu.getCarried())) {
            n += sp.containerMenu.getCarried().getCount();
            sp.containerMenu.setCarried(ItemStack.EMPTY);
        }
        if (n > 0) {
            sp.containerMenu.broadcastChanges();
            sp.inventoryMenu.broadcastChanges();
            CitizenFix.LOGGER.info("Citizen Fix : {} objet(s) Ars Nouveau retiré(s) à {}.", n, sp.getGameProfile().getName());
        }
    }

    private static void onConnexion(PlayerEvent.PlayerLoggedInEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer sp) || livre() == null) return;
        // Ars Nouveau donne son livre pendant cette même connexion : on vérifie au tick suivant
        sp.server.tell(new net.minecraft.server.TickTask(sp.server.getTickCount() + 1, () -> vider(sp)));
    }

    private static int compteur;

    /** Toutes les 5 secondes : un objet ramassé ou sorti d'un coffre disparaît aussi. */
    private static void onTick(ServerTickEvent.Post event) {
        if (++compteur < 100 || livre() == null) return;
        compteur = 0;
        for (ServerPlayer sp : event.getServer().getPlayerList().getPlayers()) vider(sp);
    }
}
