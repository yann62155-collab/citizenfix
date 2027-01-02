package fr.citizen.fix.mixin;

import fr.citizen.fix.GrosPaquets;
import io.netty.buffer.ByteBuf;
import io.netty.channel.ChannelHandlerContext;
import net.minecraft.network.Varint21LengthFieldPrepender;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Constant;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyConstant;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Envoi : un message peut dépasser 2 Mo (longueur écrite sur 4 octets au lieu de 3). */
@Mixin(Varint21LengthFieldPrepender.class)
public abstract class FrameEncoderMixin {
    @ModifyConstant(method = "encode(Lio/netty/channel/ChannelHandlerContext;Lio/netty/buffer/ByteBuf;Lio/netty/buffer/ByteBuf;)V",
            constant = @Constant(intValue = 3))
    private int citizenfix$octetsLongueur(int original) {
        return GrosPaquets.OCTETS_LONGUEUR;
    }

    @Inject(method = "encode(Lio/netty/channel/ChannelHandlerContext;Lio/netty/buffer/ByteBuf;Lio/netty/buffer/ByteBuf;)V", at = @At("HEAD"))
    private void citizenfix$journal(ChannelHandlerContext ctx, ByteBuf in, ByteBuf out, CallbackInfo ci) {
        GrosPaquets.gros(in.readableBytes());
    }
}
