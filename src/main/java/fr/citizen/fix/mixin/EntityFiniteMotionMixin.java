package fr.citizen.fix.mixin;

import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.phys.Vec3;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Protection contre le crash « Ticking entity : Start element is larger than end element ».
 * Un mod donne parfois une vitesse infinie (ou NaN) à une entité ; au déplacement suivant,
 * Minecraft cherche les collisions dans une zone infinie et le serveur plante.
 * Ici, toute vitesse non finie est remise à zéro, et un déplacement non fini est ignoré.
 */
@Mixin(Entity.class)
public abstract class EntityFiniteMotionMixin {
    @Unique
    private static final Logger CITIZENFIX$LOG = LoggerFactory.getLogger("CitizenFix");
    @Unique
    private static long citizenfix$lastLog;

    @Shadow
    public abstract void setDeltaMovement(Vec3 motion);

    @ModifyVariable(method = "setDeltaMovement(Lnet/minecraft/world/phys/Vec3;)V", at = @At("HEAD"), argsOnly = true)
    private Vec3 citizenfix$finiteDelta(Vec3 motion) {
        if (motion != null && !citizenfix$finite(motion)) {
            citizenfix$log("vitesse", motion);
            return Vec3.ZERO;
        }
        return motion;
    }

    @Inject(method = "move", at = @At("HEAD"), cancellable = true)
    private void citizenfix$finiteMove(MoverType type, Vec3 movement, CallbackInfo ci) {
        if (movement != null && !citizenfix$finite(movement)) {
            citizenfix$log("déplacement", movement);
            setDeltaMovement(Vec3.ZERO);
            ci.cancel();
        }
    }

    @Unique
    private static boolean citizenfix$finite(Vec3 v) {
        return Double.isFinite(v.x) && Double.isFinite(v.y) && Double.isFinite(v.z);
    }

    @Unique
    private void citizenfix$log(String what, Vec3 v) {
        long now = System.currentTimeMillis();
        if (now - citizenfix$lastLog < 10_000L) return;
        citizenfix$lastLog = now;
        Entity self = (Entity) (Object) this;
        CITIZENFIX$LOG.warn("[CitizenFix] {} infinie bloquée sur {} à {} ({}) — crash évité. Origine :",
                what, self.getType(), self.blockPosition(), v, new Throwable("trace"));
    }
}
