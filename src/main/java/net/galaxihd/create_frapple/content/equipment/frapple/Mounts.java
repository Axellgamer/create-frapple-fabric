package net.galaxihd.create_frapple.content.equipment.frapple;

import com.zurrtum.create.content.contraptions.AbstractContraptionEntity;
import com.zurrtum.create.content.contraptions.actors.seat.SeatEntity;
import net.galaxihd.create_frapple.infrastructure.config.AllConfigs;
import net.galaxihd.create_frapple.infrastructure.config.CServer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;

public final class Mounts {
   private static final double START = 0.3;
   private static final double RAMP = 0.1;
   private static final double TOP = 0.9;
   private static final double ACCEL = 0.15;
   private static final double CLOSE = 1.5;

   public Mounts() {
   }

   static boolean draggable(Entity vehicle) {
      return vehicle != null
         && vehicle.isAlive()
         && !(vehicle instanceof SeatEntity)
         && !(vehicle instanceof AbstractContraptionEntity);
   }

   static CServer.Mounted mode(Player p) {
      CServer.Mounted mode = (CServer.Mounted)AllConfigs.server().whenMounted.get();
      return mode == CServer.Mounted.DRAG && !draggable(p.getVehicle()) ? CServer.Mounted.DISMOUNT : mode;
   }

   static void drag(Entity vehicle, Vec3 anchor, double grip) {
      Vec3 to = anchor.subtract(vehicle.position());
      double dist = to.length();
      if (dist >= 1.5 && Double.isFinite(dist)) {
         Vec3 dir = to.scale(1.0 / dist);
         Vec3 v = vehicle.getDeltaMovement();
         double along = v.dot(dir);
         if (along < 0.0) {
            v = v.subtract(dir.scale(along));
         }

         double want = Math.min(0.9, 0.3 + 0.1 * (dist - 1.5)) * grip;
         double now = Math.max(along, 0.0);
         if (now < want) {
            v = v.add(dir.scale(Math.min(want - now, 0.15 * grip)));
         }

         vehicle.setDeltaMovement(v);
                  vehicle.resetFallDistance();
      }
   }
}
