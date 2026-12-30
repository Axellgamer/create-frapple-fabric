package net.galaxihd.create_frapple.content.equipment.frapple;

import java.util.UUID;
import net.galaxihd.create_frapple.infrastructure.config.AllConfigs;
import net.galaxihd.create_frapple.infrastructure.config.CClient;
import net.minecraft.client.gui.Gui;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/**
 * Chain, cogwheel-chain and zipline riding integration.
 *
 * The 26.3 Create-Fly port does not yet expose the chain riding hooks this class
 * used in the NeoForge 1.21.1 version, so the integration is disabled for now.
 * The core Frapple behaviour (shooting, reeling, swinging, slingshot, flycatcher)
 * does not need it.
 */
public final class FrappleChainHandler {
   public FrappleChainHandler() {
   }

   static Point find(Level level, Vec3 eye, Vec3 dir, double reach) {
      return null;
   }

   public static boolean holdToRide() {
      return AllConfigs.client().chainControls.get() == CClient.ChainControls.FRAPPLE;
   }

   public static void hint(Gui gui, Component message, boolean animate) {
      gui.hud.setOverlayMessage(message, animate);
   }

   public static boolean frappleRiding() {
      return FrappleClientHandler.SELF[0].riding || FrappleClientHandler.SELF[1].riding;
   }

   public static void follow(LocalPlayer p, Vec3 wanted) {
      if (Double.isFinite(wanted.lengthSqr())) {
         p.setDeltaMovement(wanted);
      }
   }

   static Vec3 run() {
      return null;
   }

   static boolean aboard() {
      return false;
   }

   static void preview(Point point) {
   }

   static void hopOff() {
   }

   static void tick(LocalPlayer p, FrappleClientHandler.State s) {
      if (s.riding) {
         FrappleClientHandler.release(p, s);
      }
   }

   static void adopt(LocalPlayer p) {
   }

   static Vec3 hook(net.minecraft.world.entity.player.Player p, float partial, boolean offhand) {
      return hook(p, partial);
   }

   static Vec3 hook(net.minecraft.world.entity.player.Player p, float partial) {
      return p.getPosition(partial).add(0.0, p.getBoundingBox().getYsize() + 0.5 * p.getScale(), 0.0);
   }

   record Point(BlockPos lift, float position, BlockPos connection, UUID rope, Vec3 at, Object cog) {
   }
}
