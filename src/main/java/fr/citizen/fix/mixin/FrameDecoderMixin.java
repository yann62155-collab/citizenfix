package fr.citizen.fix.mixin;

import fr.citizen.fix.GrosPaquets;
import net.minecraft.network.Varint21FrameDecoder;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.Constant;
import org.spongepowered.asm.mixin.injection.ModifyConstant;

/** Réception : accepte les messages de plus de 2 Mo (longueur lue sur 4 octets au lieu de 3). */
@Mixin(Varint21FrameDecoder.class)
public abstract class FrameDecoderMixin {
    /** copyVarint est une méthode statique : la lecture de la longueur s'arrête après 4 octets au lieu de 3. */
    @ModifyConstant(method = "copyVarint", constant = @Constant(intValue = 3))
    private static int citizenfix$octetsLongueurLecture(int original) {
        return GrosPaquets.OCTETS_LONGUEUR;
    }

    @ModifyConstant(method = {"decode", "<init>"}, constant = @Constant(intValue = 3))
    private int citizenfix$octetsLongueur(int original) {
        return GrosPaquets.OCTETS_LONGUEUR;
    }
}
