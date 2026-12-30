package net.galaxihd.create_frapple.content.equipment.frapple;

import net.galaxihd.create_frapple.CreateFrapple;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload.Type;
import net.minecraft.world.item.ItemStack;

public record FrappleCargoPacket(int entity, boolean offhand, ItemStack cargo, boolean snap) implements CustomPacketPayload {
   public static final Type<FrappleCargoPacket> TYPE = new Type(CreateFrapple.asResource("cargo"));
   public static final StreamCodec<RegistryFriendlyByteBuf, FrappleCargoPacket> STREAM_CODEC = StreamCodec.composite(
      ByteBufCodecs.INT,
      FrappleCargoPacket::entity,
      ByteBufCodecs.BOOL,
      FrappleCargoPacket::offhand,
      ItemStack.STREAM_CODEC,
      FrappleCargoPacket::cargo,
      ByteBufCodecs.BOOL,
      FrappleCargoPacket::snap,
      FrappleCargoPacket::new
   );

   public Type<FrappleCargoPacket> type() {
      return TYPE;
   }
}
