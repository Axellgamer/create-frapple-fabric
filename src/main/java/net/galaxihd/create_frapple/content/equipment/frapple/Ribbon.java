package net.galaxihd.create_frapple.content.equipment.frapple;

import net.minecraft.world.phys.Vec3;

/**
 * Tongue ribbon shape helper. Only the node type is kept; the 3D renderer that
 * consumed the ribbon was removed for the 26.3 port.
 */
final class Ribbon {
   Ribbon() {
   }

   record Node(Vec3 at, Vec3 lie) {
   }
}
