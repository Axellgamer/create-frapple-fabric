package net.galaxihd.create_frapple;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.galaxihd.create_frapple.content.equipment.frapple.FrappleCargoPacket;
import net.galaxihd.create_frapple.content.equipment.frapple.FrappleClientHandler;
import net.galaxihd.create_frapple.content.equipment.frapple.FrappleTonguePacket;
import net.galaxihd.create_frapple.content.equipment.frapple.FrappleMotion;

public class CreateFrappleClient implements ClientModInitializer {
   @Override
   public void onInitializeClient() {
      ClientTickEvents.START_CLIENT_TICK.register(client -> FrappleClientHandler.tick());
      ClientTickEvents.END_CLIENT_TICK.register(client -> FrappleMotion.tick());
      ClientPlayConnectionEvents.DISCONNECT.register((handler, client) -> FrappleClientHandler.leave());
      ClientPlayNetworking.registerGlobalReceiver(
         FrappleCargoPacket.TYPE, (packet, context) -> context.client().execute(() -> FrappleClientHandler.cargo(packet))
      );
      ClientPlayNetworking.registerGlobalReceiver(
         FrappleTonguePacket.TYPE, (packet, context) -> context.client().execute(() -> FrappleClientHandler.remote(packet))
      );
   }
}
