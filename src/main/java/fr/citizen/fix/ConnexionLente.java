package fr.citizen.fix;

/**
 * Délais de connexion allongés pour les petits PC : avec beaucoup de mods, leur jeu peut se figer
 * plus de 15 à 30 secondes pendant le chargement et se faire expulser (« Timed out »).
 */
public final class ConnexionLente {
    /** Temps laissé au client pour répondre au keep-alive (vanilla : 15 s). */
    public static final long KEEPALIVE_MS = 90_000L;
    /** Durée maximale de la phase de connexion, en ticks (vanilla : 600 = 30 s). */
    public static final int LOGIN_TICKS = 2_400;
    /** Délai sans aucun paquet avant de couper la connexion, en secondes (vanilla : 30 s). */
    public static final String READ_TIMEOUT_S = "120";

    private ConnexionLente() {}

    /** À appeler au chargement du mod, avant le démarrage du réseau du serveur. */
    static void init() {
        if (System.getProperty("neoforge.readTimeout") == null) {
            System.setProperty("neoforge.readTimeout", READ_TIMEOUT_S);
        }
        CitizenFix.LOGGER.info("Citizen Fix : délais de connexion allongés pour les PC lents (keep-alive {} s, connexion {} s, réseau {} s).",
                KEEPALIVE_MS / 1000, LOGIN_TICKS / 20, System.getProperty("neoforge.readTimeout"));
    }
}
