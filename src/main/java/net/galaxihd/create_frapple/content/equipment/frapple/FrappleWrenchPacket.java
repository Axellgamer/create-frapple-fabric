package net.galaxihd.create_frapple.content.equipment.frapple;

import net.galaxihd.create_frapple.CreateFrapple;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload.Type;

public record FrappleWrenchPacket(BlockPos pos, Direction face, boolean offhand) implements CustomPacketPayload {
   public static final Type<FrappleWrenchPacket> TYPE = new Type(CreateFrapple.asResource("wrench"));
   public static final StreamCodec<RegistryFriendlyByteBuf, FrappleWrenchPacket> STREAM_CODEC = StreamCodec.composite(
      BlockPos.STREAM_CODEC,
      FrappleWrenchPacket::pos,
      Direction.STREAM_CODEC,
      FrappleWrenchPacket::face,
      ByteBufCodecs.BOOL,
      FrappleWrenchPacket::offhand,
      FrappleWrenchPacket::new
   );

   public Type<FrappleWrenchPacket> type() {
      return TYPE;
   }
}
