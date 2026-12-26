package fr.citizen.fix.mixin;

import fr.citizen.fix.ConnexionLente;
import net.minecraft.server.network.ServerCommonPacketListenerImpl;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.Constant;
import org.spongepowered.asm.mixin.injection.ModifyConstant;

/** Laisse plus de temps aux PC lents pour répondre au serveur pendant la connexion et en jeu. */
@Mixin(ServerCommonPacketListenerImpl.class)
public abstract class KeepAliveTimeoutMixin {
    @ModifyConstant(method = "keepConnectionAlive", constant = @Constant(longValue = 15000L))
    private long citizenfix$delaiKeepAlive(long original) {
        return ConnexionLente.KEEPALIVE_MS;
    }
}
