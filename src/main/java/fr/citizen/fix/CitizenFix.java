package fr.citizen.fix;

import com.mojang.logging.LogUtils;
import fr.citizen.fix.client.DebloquerCommand;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.loading.FMLEnvironment;
import net.neoforged.neoforge.common.NeoForge;
import org.slf4j.Logger;

@Mod(CitizenFix.MODID)
public final class CitizenFix {
    public static final String MODID = "citizenfix";
    public static final Logger LOGGER = LogUtils.getLogger();

    public CitizenFix(IEventBus modBus) {
        if (FMLEnvironment.dist == Dist.CLIENT) {
            NeoForge.EVENT_BUS.addListener(DebloquerCommand::register);
        }
        WorldGuardCompat.init();
        if (FMLEnvironment.dist == Dist.DEDICATED_SERVER) {
            ConnexionLente.init();
            MemoireServeur.init();
            SansLivreArs.init();
            MouchardDragon.init();
        }
        LOGGER.info("Citizen Fix chargé (combos Epic Fight, /debloquer, montures/sièges/arbres malgré WorldGuard, connexions lentes, mémoire du serveur, sans livre d'Ars Nouveau).");
    }
}
