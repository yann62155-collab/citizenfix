package fr.citizen.fix.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import fr.citizen.fix.CitizenFix;
import net.minecraft.nbt.CompoundTag;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import yesman.epicfight.api.animation.AnimationVariables;
import yesman.epicfight.api.animation.AnimationVariables.IndependentVariableKey;
import yesman.epicfight.api.asset.AssetAccessor;
import yesman.epicfight.skill.SkillContainer;
import yesman.epicfight.skill.common.ComboAttacks;

/**
 * Epic Fight 21.13.5 : dans ComboAttacks.executeOnServer, la variable « COMBO » (constante) est écrite AVANT de jouer
 * l'animation. Si elle existe déjà pour cette animation, Epic Fight lève « Can't modify a const variable » : l'attaque
 * n'est jamais jouée côté serveur, l'état du joueur n'est pas mis à jour et le joueur reste bloqué (plus aucun clic).
 * Epic Fight 21.15.1+ a corrigé ça en inversant l'ordre, mais exige NeoForge 21.1.217+.
 * Ici, on ignore simplement l'écriture en double (la valeur est déjà là) pour que la suite s'exécute normalement.
 */
@Mixin(value = ComboAttacks.class, remap = false)
public abstract class EpicFightComboAttacksMixin {

    @WrapOperation(
            method = "executeOnServer",
            at = @At(value = "INVOKE",
                    target = "Lyesman/epicfight/api/animation/AnimationVariables;put(Lyesman/epicfight/api/animation/AnimationVariables$IndependentVariableKey;Lyesman/epicfight/api/asset/AssetAccessor;Ljava/lang/Object;)V"),
            require = 0)
    private void citizenfix$safeComboPut(AnimationVariables variables, IndependentVariableKey<?> key, AssetAccessor<?> animation,
                                         Object value, Operation<Void> original,
                                         @Local(argsOnly = true) SkillContainer container, @Local(argsOnly = true) CompoundTag args) {
        try {
            original.call(variables, key, animation, value);
        } catch (UnsupportedOperationException e) {
            String who = "?";
            try { who = container.getExecutor().getOriginal().getGameProfile().getName(); } catch (Throwable ignored) { }
            CitizenFix.LOGGER.warn("Citizen Fix : combo Epic Fight corrigé pour {} (« {} » évité, le joueur n'est pas bloqué)", who, e.getMessage());
        }
    }
}
