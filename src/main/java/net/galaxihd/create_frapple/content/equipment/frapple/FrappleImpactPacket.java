package net.galaxihd.create_frapple.content.equipment.frapple;

import net.galaxihd.create_frapple.CreateFrapple;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload.Type;

public record FrappleImpactPacket(float speed) implements CustomPacketPayload {
   public static final Type<FrappleImpactPacket> TYPE = new Type(CreateFrapple.asResource("impact"));
   public static final StreamCodec<RegistryFriendlyByteBuf, FrappleImpactPacket> STREAM_CODEC = StreamCodec.composite(
      ByteBufCodecs.FLOAT, FrappleImpactPacket::speed, FrappleImpactPacket::new
   );

   public Type<FrappleImpactPacket> type() {
      return TYPE;
   }
}
