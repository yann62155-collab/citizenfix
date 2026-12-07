package fr.citizen.fix.client;

import com.mojang.brigadier.CommandDispatcher;
import net.minecraft.ChatFormatting;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;
import net.neoforged.neoforge.client.event.RegisterClientCommandsEvent;

/**
 * /debloquer (côté joueur PC, aucune autorisation requise) : fait la même chose que « Réinitialiser les touches »
 * sans changer les réglages du joueur : relâche toutes les touches restées « enfoncées » et reconstruit la table des touches.
 */
public final class DebloquerCommand {
    private DebloquerCommand() { }

    public static void register(RegisterClientCommandsEvent event) {
        CommandDispatcher<CommandSourceStack> d = event.getDispatcher();
        d.register(Commands.literal("debloquer").executes(ctx -> {
            Minecraft mc = Minecraft.getInstance();
            mc.execute(() -> {
                KeyMapping.releaseAll();
                KeyMapping.resetMapping();
                if (mc.gameMode != null && mc.player != null) mc.gameMode.stopDestroyBlock();
                if (mc.player != null) {
                    mc.player.stopUsingItem();
                    mc.player.displayClientMessage(Component.literal("✔ Touches débloquées. Si ça bloque encore, appuie sur R (mode Epic Fight) ou reconnecte-toi.")
                            .withStyle(ChatFormatting.GREEN), false);
                }
            });
            return 1;
        }));
    }
}
