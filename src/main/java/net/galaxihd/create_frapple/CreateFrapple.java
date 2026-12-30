package net.galaxihd.create_frapple;

import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.galaxihd.create_frapple.content.equipment.frapple.FrappleMotion;
import net.galaxihd.create_frapple.content.equipment.frapple.FrappleServerHandler;
import net.minecraft.server.level.ServerPlayer;
import net.galaxihd.create_frapple.infrastructure.config.AllConfigs;
import net.minecraft.resources.Identifier;

public class CreateFrapple implements ModInitializer {
   public static final String ID = "create_frapple";

   @Override
   public void onInitialize() {
      AllConfigs.register();
      AllItems.register();
      AllDataComponents.register();
      AllPackets.register();
      AllCreativeModeTabs.register();
      ServerTickEvents.END_SERVER_TICK.register(server -> {
         for (ServerPlayer player : server.getPlayerList().getPlayers()) {
            FrappleServerHandler.tickPlayer(player);
         }
      });
      ServerPlayConnectionEvents.DISCONNECT.register((handler, server) -> FrappleServerHandler.forget(handler.player));
      ServerLivingEntityEvents.AFTER_DEATH.register((entity, source) -> {
         if (entity instanceof ServerPlayer player) {
            FrappleServerHandler.forget(player);
         }
      });
   }

   public static Identifier asResource(String path) {
      return Identifier.fromNamespaceAndPath(ID, path);
   }
}
