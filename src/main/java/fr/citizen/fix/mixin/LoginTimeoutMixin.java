package fr.citizen.fix.mixin;

import fr.citizen.fix.ConnexionLente;
import net.minecraft.server.network.ServerLoginPacketListenerImpl;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.Constant;
import org.spongepowered.asm.mixin.injection.ModifyConstant;

/** Phase de connexion : 2 minutes au lieu de 30 secondes avant l'expulsion « Took too long to log in ». */
@Mixin(ServerLoginPacketListenerImpl.class)
public abstract class LoginTimeoutMixin {
    @ModifyConstant(method = "tick", constant = @Constant(intValue = 600))
    private int citizenfix$delaiConnexion(int original) {
        return ConnexionLente.LOGIN_TICKS;
    }
}
