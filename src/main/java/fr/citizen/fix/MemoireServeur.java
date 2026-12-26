package fr.citizen.fix;

import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.tick.ServerTickEvent;

/**
 * Mémoire du serveur : ménage seulement quand personne n'est connecté, et suivi régulier dans le journal.
 *
 * Java ne vide sa mémoire que quand elle déborde, ce qui gèle le serveur au mauvais moment. Ici le ménage
 * est fait quand le serveur est vide depuis 2 minutes (aucun joueur ne peut sentir le gel), si la mémoire est
 * remplie à plus de 50 %, au plus une fois toutes les 15 minutes. Rien n'est retiré du monde.
 * Toutes les 10 minutes, le journal indique la mémoire, les chunks chargés et les entités par dimension,
 * pour repérer un mod qui garde trop de choses en mémoire.
 */
final class MemoireServeur {
    private static final double SEUIL = 0.50;
    private static final long VIDE_MS = 2 * 60_000L;
    private static final long INTERVALLE_MS = 15 * 60_000L;
    private static final long JOURNAL_MS = 10 * 60_000L;

    private static long videDepuis;
    private static long dernierMenage;
    private static long dernierJournal = System.currentTimeMillis();
    private static int compteur;

    private MemoireServeur() {}

    static void init() {
        NeoForge.EVENT_BUS.addListener(MemoireServeur::onTick);
    }

    private static void onTick(ServerTickEvent.Post event) {
        if (++compteur < 20) return;
        compteur = 0;
        MinecraftServer server = event.getServer();
        long now = System.currentTimeMillis();

        if (server.getPlayerList().getPlayerCount() > 0) {
            videDepuis = 0;
        } else if (videDepuis == 0) {
            videDepuis = now;
        } else if (now - videDepuis >= VIDE_MS && now - dernierMenage >= INTERVALLE_MS) {
            Runtime rt = Runtime.getRuntime();
            long avant = rt.totalMemory() - rt.freeMemory();
            if (avant >= rt.maxMemory() * SEUIL) {
                dernierMenage = now;
                System.gc();
                long apres = rt.totalMemory() - rt.freeMemory();
                CitizenFix.LOGGER.info("Citizen Fix : mémoire nettoyée (serveur vide) : {} Mo → {} Mo sur {} Mo",
                        avant >> 20, apres >> 20, rt.maxMemory() >> 20);
            }
        }

        if (now - dernierJournal >= JOURNAL_MS) {
            dernierJournal = now;
            Runtime rt = Runtime.getRuntime();
            StringBuilder sb = new StringBuilder();
            for (ServerLevel level : server.getAllLevels()) {
                int entites = 0;
                for (var ignored : level.getAllEntities()) entites++;
                sb.append(" | ").append(level.dimension().location())
                        .append(" : ").append(level.getChunkSource().getLoadedChunksCount()).append(" chunks, ")
                        .append(entites).append(" entités");
            }
            CitizenFix.LOGGER.info("Citizen Fix : mémoire {} Mo / {} Mo, {} joueur(s){}",
                    (rt.totalMemory() - rt.freeMemory()) >> 20, rt.maxMemory() >> 20,
                    server.getPlayerList().getPlayerCount(), sb);
        }
    }
}
