package fr.citizen.fix;

/**
 * Taille maximale d'un message réseau entre le serveur et les joueurs.
 * Vanilla : 2 Mo par message (longueur codée sur 3 octets) et 8 Mo une fois décompressé.
 * Ici : jusqu'à 256 Mo (longueur sur 4 octets). Doit être installé des deux côtés (serveur et joueurs).
 */
public final class GrosPaquets {
    /** Octets utilisés pour écrire la longueur d'un message (vanilla : 3, soit 2 Mo). */
    public static final int OCTETS_LONGUEUR = 4;
    /** Taille maximale d'un message décompressé (vanilla : 8 Mo). */
    public static final int MAX_DECOMPRESSE = 256 * 1024 * 1024;

    private static volatile boolean annonce;

    private GrosPaquets() {}

    /** Écrit une seule fois dans les logs quand un message de plus de 2 Mo passe grâce à la nouvelle limite. */
    public static void gros(int taille) {
        if (taille > 2_097_151 && !annonce) {
            annonce = true;
            CitizenFix.LOGGER.warn("Citizen Fix : message réseau de {} octets envoyé (au-dessus de la limite Minecraft de 2 Mo, autorisé).", taille);
        }
    }
}
