package net.galaxihd.create_frapple.content.equipment.frapple;

import net.galaxihd.create_frapple.CreateFrapple;
import net.minecraft.core.BlockPos;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload.Type;

public record FrappleGrabPacket(BlockPos lift, int netId, boolean offhand) implements CustomPacketPayload {
   public static final Type<FrappleGrabPacket> TYPE = new Type(CreateFrapple.asResource("grab"));
   public static final StreamCodec<RegistryFriendlyByteBuf, FrappleGrabPacket> STREAM_CODEC = StreamCodec.composite(
      BlockPos.STREAM_CODEC,
      FrappleGrabPacket::lift,
      ByteBufCodecs.INT,
      FrappleGrabPacket::netId,
      ByteBufCodecs.BOOL,
      FrappleGrabPacket::offhand,
      FrappleGrabPacket::new
   );

   public Type<FrappleGrabPacket> type() {
      return TYPE;
   }
}
