package net.galaxihd.create_frapple;

import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.galaxihd.create_frapple.content.equipment.frapple.FrappleCargoPacket;
import net.galaxihd.create_frapple.content.equipment.frapple.FrappleClientHandler;
import net.galaxihd.create_frapple.content.equipment.frapple.FrappleDismountPacket;
import net.galaxihd.create_frapple.content.equipment.frapple.FrappleGrabPacket;
import net.galaxihd.create_frapple.content.equipment.frapple.FrappleImpactPacket;
import net.galaxihd.create_frapple.content.equipment.frapple.FrappleRidePacket;
import net.galaxihd.create_frapple.content.equipment.frapple.FrappleServerHandler;
import net.galaxihd.create_frapple.content.equipment.frapple.FrappleShotPacket;
import net.galaxihd.create_frapple.content.equipment.frapple.FrappleTonguePacket;
import net.galaxihd.create_frapple.content.equipment.frapple.FrappleWrenchPacket;
import net.galaxihd.create_frapple.content.equipment.frapple.Wrenching;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;

public class AllPackets {
   public AllPackets() {
   }

   public static void register() {
      PayloadTypeRegistry.serverboundPlay().register(FrappleShotPacket.TYPE, FrappleShotPacket.STREAM_CODEC);
      PayloadTypeRegistry.serverboundPlay().register(FrappleImpactPacket.TYPE, FrappleImpactPacket.STREAM_CODEC);
      PayloadTypeRegistry.serverboundPlay().register(FrappleGrabPacket.TYPE, FrappleGrabPacket.STREAM_CODEC);
      PayloadTypeRegistry.serverboundPlay().register(FrappleDismountPacket.TYPE, FrappleDismountPacket.STREAM_CODEC);
      PayloadTypeRegistry.serverboundPlay().register(FrappleRidePacket.TYPE, FrappleRidePacket.STREAM_CODEC);
      PayloadTypeRegistry.serverboundPlay().register(FrappleWrenchPacket.TYPE, FrappleWrenchPacket.STREAM_CODEC);
      PayloadTypeRegistry.clientboundPlay().register(FrappleCargoPacket.TYPE, FrappleCargoPacket.STREAM_CODEC);
      PayloadTypeRegistry.clientboundPlay().register(FrappleTonguePacket.TYPE, FrappleTonguePacket.STREAM_CODEC);

      ServerPlayNetworking.registerGlobalReceiver(
         FrappleShotPacket.TYPE, (packet, context) -> context.server().execute(() -> FrappleServerHandler.shot(context.player(), packet))
      );
      ServerPlayNetworking.registerGlobalReceiver(
         FrappleImpactPacket.TYPE, (packet, context) -> context.server().execute(() -> FrappleServerHandler.impact(context.player(), packet))
      );
      ServerPlayNetworking.registerGlobalReceiver(
         FrappleGrabPacket.TYPE, (packet, context) -> context.server().execute(() -> FrappleServerHandler.grab(context.player(), packet))
      );
      ServerPlayNetworking.registerGlobalReceiver(
         FrappleDismountPacket.TYPE, (packet, context) -> context.server().execute(() -> FrappleServerHandler.dismount(context.player()))
      );
      ServerPlayNetworking.registerGlobalReceiver(
         FrappleRidePacket.TYPE, (packet, context) -> context.server().execute(() -> FrappleServerHandler.ride(context.player()))
      );
      ServerPlayNetworking.registerGlobalReceiver(
         FrappleWrenchPacket.TYPE, (packet, context) -> context.server().execute(() -> Wrenching.wrench(context.player(), packet))
      );
   }

   public static void sendToTracking(Entity entity, CustomPacketPayload payload) {
      if (entity.level() instanceof ServerLevel level) {
         for (ServerPlayer player : level.players()) {
            if (player != entity) {
               ServerPlayNetworking.send(player, payload);
            }
         }
      }
   }

   public static void sendToTrackingAndSelf(ServerPlayer entity, CustomPacketPayload payload) {
      sendToTracking(entity, payload);
      ServerPlayNetworking.send(entity, payload);
   }
}
