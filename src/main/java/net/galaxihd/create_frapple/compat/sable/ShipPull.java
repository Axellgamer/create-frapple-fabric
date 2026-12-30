package net.galaxihd.create_frapple.compat.sable;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;

/**
 * Sable (Create Aeronautics) compatibility stub. Sable is not available on Fabric 26.3 yet.
 */
public final class ShipPull {
   public ShipPull() {
   }

   public static boolean aboard(Player player, Vec3 plot) {
      return false;
   }

   public static boolean onShip(ServerPlayer player, Vec3 plot) {
      return false;
   }

   public static boolean brake(ServerPlayer player, Vec3 plot, double grip) {
      return false;
   }

   public static boolean pull(ServerPlayer player, Vec3 plot, double grip, double reach, int held) {
      return false;
   }

   public static void carry(ServerPlayer player, Vec3 plot, Vec3 accel, double reach) {
   }
}
