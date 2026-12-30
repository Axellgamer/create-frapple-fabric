package net.galaxihd.create_frapple.content.equipment.frapple;

import net.galaxihd.create_frapple.CreateFrapple;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload.Type;
import net.minecraft.world.phys.Vec3;

public record FrappleShotPacket(boolean active, boolean hit, boolean offhand, Vec3 anchor, int entity, boolean ship, Vec3 local) implements CustomPacketPayload {
   public static final Type<FrappleShotPacket> TYPE = new Type(CreateFrapple.asResource("shot"));
   public static final StreamCodec<RegistryFriendlyByteBuf, FrappleShotPacket> STREAM_CODEC = StreamCodec.of(
      (buffer, packet) -> {
         buffer.writeBoolean(packet.active);
         buffer.writeBoolean(packet.hit);
         buffer.writeBoolean(packet.offhand);
         writeVec(buffer, packet.anchor);
         buffer.writeInt(packet.entity);
         buffer.writeBoolean(packet.ship);
         writeVec(buffer, packet.local);
      },
      buffer -> new FrappleShotPacket(
         buffer.readBoolean(), buffer.readBoolean(), buffer.readBoolean(), readVec(buffer), buffer.readInt(), buffer.readBoolean(), readVec(buffer)
      )
   );

   private static void writeVec(RegistryFriendlyByteBuf buffer, Vec3 vec) {
      buffer.writeDouble(vec.x);
      buffer.writeDouble(vec.y);
      buffer.writeDouble(vec.z);
   }

   private static Vec3 readVec(RegistryFriendlyByteBuf buffer) {
      return new Vec3(buffer.readDouble(), buffer.readDouble(), buffer.readDouble());
   }

   public static FrappleShotPacket fired(boolean hit, boolean offhand, Vec3 anchor, int entity, boolean ship, Vec3 local) {
      return new FrappleShotPacket(true, hit, offhand, anchor, entity, ship, local);
   }

   public static FrappleShotPacket letGo(boolean offhand) {
      return new FrappleShotPacket(false, false, offhand, Vec3.ZERO, -1, false, Vec3.ZERO);
   }

   public Type<FrappleShotPacket> type() {
      return TYPE;
   }
}
