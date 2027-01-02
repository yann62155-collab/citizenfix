package fr.citizen.fix.mixin;

import fr.citizen.fix.GrosPaquets;
import net.minecraft.network.CompressionDecoder;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.Constant;
import org.spongepowered.asm.mixin.injection.ModifyConstant;

/** Réception : un message décompressé peut dépasser 8 Mo. */
@Mixin(CompressionDecoder.class)
public abstract class DecompressionMixin {
    @ModifyConstant(method = "decode", constant = @Constant(intValue = 8388608))
    private int citizenfix$maxDecompresse(int original) {
        return GrosPaquets.MAX_DECOMPRESSE;
    }
}
