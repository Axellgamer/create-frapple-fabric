package net.galaxihd.create_frapple.compat.sable;

import net.minecraft.core.Direction;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/**
 * Sable (Create Aeronautics) compatibility stub. Sable is not available on Fabric 26.3 yet.
 */
public final class Ships {
   public Ships() {
   }

   public static boolean draggable(Player player, Vec3 plot) {
      return false;
   }

   public static boolean on(Level level, Vec3 plot) {
      return false;
   }

   public static Vec3 world(Level level, Vec3 at) {
      return at;
   }

   public static Direction face(Level level, Vec3 plot, Direction local) {
      return local;
   }

   public static Direction plotFace(Level level, Vec3 plot, Direction world) {
      return world;
   }

   public static Vec3 drawn(Level level, Vec3 plot, float partial) {
      return null;
   }

   public static Vec3 toWorld(Level level, Vec3 plot) {
      return null;
   }
}
