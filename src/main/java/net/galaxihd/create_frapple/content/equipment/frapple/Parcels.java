package net.galaxihd.create_frapple.content.equipment.frapple;

import com.zurrtum.create.content.kinetics.chainConveyor.ChainConveyorBlockEntity;
import net.galaxihd.create_frapple.compat.sable.Ships;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ClipContext.Block;
import net.minecraft.world.level.ClipContext.Fluid;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.HitResult.Type;
import net.minecraft.world.phys.shapes.CollisionContext;

final class Parcels {
   Parcels() {
   }

   static Parcels.Point find(Level level, Vec3 eye, Vec3 dir, double reach) {
      return null;
   }

   static boolean clear(Level level, Vec3 eye, Vec3 at) {
      BlockHitResult block = level.clip(new ClipContext(eye, at, Block.COLLIDER, Fluid.NONE, CollisionContext.empty()));
      return block.getType() == Type.MISS
         || Ships.world(level, block.getLocation()).distanceTo(at) < 1.0
         || level.getBlockEntity(block.getBlockPos()) instanceof ChainConveyorBlockEntity;
   }

   static Vec3 where(Level level, int netId) {
      return null;
   }

   record Point(BlockPos lift, int netId, Vec3 at) {
   }
}
