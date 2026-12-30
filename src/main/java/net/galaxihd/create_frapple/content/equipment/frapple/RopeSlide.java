package net.galaxihd.create_frapple.content.equipment.frapple;

import java.util.UUID;
import net.galaxihd.create_frapple.compat.simulated.Ziplines;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.network.chat.Component;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

final class RopeSlide {
   private static final double DOWNHILL = 0.05;
   private static final double FRICTION = 0.99;
   private static final double TOP = 1.4;
   private static UUID rope;
   private static double along;
   private static double speed;

   RopeSlide() {
   }

   static boolean riding() {
      return rope != null;
   }

   static boolean start(LocalPlayer p, UUID id, Vec3 at) {
      Ziplines.Strand strand = strand(p.level(), id);
      if (strand == null) {
         return false;
      } else {
         rope = id;
         along = strand.along(at);
         double v = p.getDeltaMovement().dot(strand.slope(along));
         speed = Double.isFinite(v) ? Math.clamp(v, -1.4, 1.4) : 0.0;
         ChainSwing.reset();
         FrappleChainHandler.hint(Minecraft.getInstance().gui, Component.empty(), false);
         return true;
      }
   }

   static void tick(LocalPlayer p) {
      if (rope != null) {
         Ziplines.Strand strand = strand(p.level(), rope);
         if (strand != null && p.isHolding(FrappleItem::usable) && (!p.isShiftKeyDown() || FrappleChainHandler.holdToRide())) {
            speed = Math.clamp((speed - 0.05 * strand.slope(along).y) * 0.99, -1.4, 1.4);
            along = along + speed;
            if (!(along <= 0.0) && !(along >= strand.length())) {
               ChainSwing.hangFrom(p, strand.at(along));
            } else {
               stop();
            }
         } else {
            stop();
         }
      }
   }

   static void stop() {
      rope = null;
   }

   private static Ziplines.Strand strand(Level level, UUID id) {
      for (Ziplines.Strand strand : Ziplines.strands(level, 1.0F)) {
         if (strand.id().equals(id)) {
            return strand;
         }
      }

      return null;
   }
}
