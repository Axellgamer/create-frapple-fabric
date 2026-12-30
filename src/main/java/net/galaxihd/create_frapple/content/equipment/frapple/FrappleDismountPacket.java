package net.galaxihd.create_frapple.content.equipment.frapple;

import net.galaxihd.create_frapple.CreateFrapple;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload.Type;

public record FrappleDismountPacket() implements CustomPacketPayload {
   public static final FrappleDismountPacket INSTANCE = new FrappleDismountPacket();
   public static final Type<FrappleDismountPacket> TYPE = new Type(CreateFrapple.asResource("dismount"));
   public static final StreamCodec<RegistryFriendlyByteBuf, FrappleDismountPacket> STREAM_CODEC = StreamCodec.unit(INSTANCE);

   public Type<FrappleDismountPacket> type() {
      return TYPE;
   }
}
