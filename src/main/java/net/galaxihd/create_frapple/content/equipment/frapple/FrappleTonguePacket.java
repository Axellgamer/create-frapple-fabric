package net.galaxihd.create_frapple.content.equipment.frapple;

import net.galaxihd.create_frapple.CreateFrapple;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload.Type;

public record FrappleTonguePacket(int entity, FrappleShotPacket shot) implements CustomPacketPayload {
   public static final Type<FrappleTonguePacket> TYPE = new Type(CreateFrapple.asResource("tongue"));
   public static final StreamCodec<RegistryFriendlyByteBuf, FrappleTonguePacket> STREAM_CODEC = StreamCodec.composite(
      ByteBufCodecs.VAR_INT, FrappleTonguePacket::entity, FrappleShotPacket.STREAM_CODEC, FrappleTonguePacket::shot, FrappleTonguePacket::new
   );

   public Type<FrappleTonguePacket> type() {
      return TYPE;
   }
}
