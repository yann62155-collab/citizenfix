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
import net.neoforged.neoforge.server.ServerLifecycleHooks;

import java.util.ArrayList;
import java.util.List;

/**
 * Le livre d'Ars Nouveau (Worn Notebook) n'existe pas sur Citizen :
 *  - sa recette est retirée au démarrage et à chaque /reload ;
 *  - celui qu'Ars Nouveau donne à la connexion est repris aussitôt (ainsi que ceux déjà dans l'inventaire).
 * Sans Ars Nouveau, rien n'est fait.
 */
final class SansLivreArs {
    private static final ResourceLocation LIVRE = ResourceLocation.fromNamespaceAndPath("ars_nouveau", "worn_notebook");

    private SansLivreArs() {}

    static void init() {
        NeoForge.EVENT_BUS.addListener(SansLivreArs::onDemarrage);
        NeoForge.EVENT_BUS.addListener(SansLivreArs::onReload);
        NeoForge.EVENT_BUS.addListener(SansLivreArs::onConnexion);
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
            if (!res.isEmpty() && res.is(livre)) {
                retirees++;
            } else {
                garder.add(r);
            }
        }
        if (retirees > 0) {
            rm.replaceRecipes(garder);
            CitizenFix.LOGGER.info("Citizen Fix : {} recette(s) du livre d'Ars Nouveau retirée(s).", retirees);
        }
    }

    private static void onConnexion(PlayerEvent.PlayerLoggedInEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer sp)) return;
        Item livre = livre();
        if (livre == null) return;
        // Ars Nouveau donne le livre pendant cette même connexion : on vérifie au tick suivant
        sp.server.tell(new net.minecraft.server.TickTask(sp.server.getTickCount() + 1, () -> {
            int n = sp.getInventory().clearOrCountMatchingItems(s -> s.is(livre), -1, sp.inventoryMenu.getCraftSlots());
            if (n > 0) {
                sp.inventoryMenu.broadcastChanges();
                CitizenFix.LOGGER.info("Citizen Fix : livre d'Ars Nouveau retiré à {}.", sp.getGameProfile().getName());
            }
        }));
    }
}
