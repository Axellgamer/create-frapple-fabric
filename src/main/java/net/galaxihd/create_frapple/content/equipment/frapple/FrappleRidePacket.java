package net.galaxihd.create_frapple.content.equipment.frapple;

import net.galaxihd.create_frapple.CreateFrapple;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload.Type;

public record FrappleRidePacket() implements CustomPacketPayload {
   public static final Type<FrappleRidePacket> TYPE = new Type(CreateFrapple.asResource("ride"));
   public static final StreamCodec<RegistryFriendlyByteBuf, FrappleRidePacket> STREAM_CODEC = StreamCodec.unit(new FrappleRidePacket());

   public Type<FrappleRidePacket> type() {
      return TYPE;
   }
}
