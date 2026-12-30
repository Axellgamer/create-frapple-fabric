package net.galaxihd.create_frapple.content.equipment.frapple;

import net.galaxihd.create_frapple.compat.sable.Ships;
import net.galaxihd.create_frapple.infrastructure.config.AllConfigs;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Direction.Axis;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.VoxelShape;

record Ride(Ride.Kind kind, Vec3 to, double top, double accel, double stop) {
   static final double TOP = 2.01;
   static final Ride PULL = new Ride(Ride.Kind.PULL, Vec3.ZERO, 0.95, 0.2, 1.5);

   static Ride of(Level level, Anchors.Hit hit) {
      if (hit != null && hit.face() != null) {
         if (hit.face() == Direction.UP) {
            return land(new Vec3(0.0, 1.2, 0.0));
         } else if (hit.face() == Direction.DOWN) {
            return hanging();
         } else {
            Direction face = hit.entity() >= 0 ? null : (hit.ship() ? Ships.plotFace(level, hit.local(), hit.face()) : hit.face());
            if (face != null && face.getAxis() != Axis.Y) {
               Vec3 at = hit.ship() ? hit.local() : hit.point();
               Vec3 in = Vec3.atLowerCornerOf(face.getStep()).scale(-1.0);
               BlockPos block = BlockPos.containing(at.add(in.scale(0.2)));

               for (int up = 0; up <= 2; up++) {
                  BlockPos pos = block.above(up);
                  VoxelShape shape = level.getBlockState(pos).getCollisionShape(level, pos);
                  if (shape.isEmpty()) {
                     break;
                  }

                  Vec3 top = new Vec3(at.x, pos.getY() + shape.max(Axis.Y), at.z);
                  double below = (hit.ship() ? Ships.world(level, top) : top).y - hit.point().y;
                  if (below > 2.01) {
                     break;
                  }

                  if (level.getBlockState(pos.above()).getCollisionShape(level, pos.above()).isEmpty()
                     && level.getBlockState(pos.above(2)).getCollisionShape(level, pos.above(2)).isEmpty()) {
                     Vec3 inWorld = Vec3.atLowerCornerOf(hit.face().getStep()).scale(-1.0);
                     return land(inWorld.scale(0.7).add(0.0, below + 1.1, 0.0));
                  }
               }
            }

            return swinging();
         }
      } else {
         return PULL;
      }
   }

   static Ride swinging() {
      return new Ride(Ride.Kind.SWING, Vec3.ZERO, 0.75, 0.12, 1.5);
   }

   static Ride hanging() {
      double length = AllConfigs.server() == null ? 0.75 : AllConfigs.server().hangLength.getF();
      return new Ride(Ride.Kind.HANG, Vec3.ZERO, 0.65, 0.14, length + 0.9);
   }

   static Ride land(Vec3 to) {
      return new Ride(Ride.Kind.LAND, to, 0.85, 0.2, 0.7);
   }

   Vec3 goal(Vec3 anchor, Vec3 centre) {
      Vec3 goal = anchor.add(this.to);
      if (this.kind != Ride.Kind.LAND) {
         return goal;
      } else {
         double across = goal.subtract(centre).horizontalDistance();
         return goal.add(0.0, Math.min(2.0, Math.max(0.0, across - 1.0) * 0.25), 0.0);
      }
   }

   static enum Kind {
      PULL,
      LAND,
      HANG,
      SWING;

      private Kind() {
      }
   }
}
