package net.galaxihd.create_frapple.content.equipment.frapple;

import com.zurrtum.create.content.kinetics.belt.BeltBlock;
import com.zurrtum.create.content.kinetics.belt.BeltBlockEntity;
import com.zurrtum.create.content.kinetics.belt.BeltHelper;
import com.zurrtum.create.content.kinetics.belt.BeltSlope;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

final class Belt {
   private final BlockPos controller;
   private final Vec3 off;
   private float along;

   private Belt(BlockPos controller, float along, Vec3 off) {
      this.controller = controller;
      this.along = along;
      this.off = off;
   }

   static Belt at(Level level, Vec3 point, Direction face) {
      for (Direction side : Direction.values()) {
         BlockPos pos = BlockPos.containing(point.add(Vec3.atLowerCornerOf(side.getStep()).scale(0.1)));
         if (level.getBlockEntity(pos) instanceof BeltBlockEntity belt) {
            BeltBlockEntity controller = belt.getControllerBE();
            if (controller != null && controller.getBlockState().getValue(BeltBlock.SLOPE) != BeltSlope.VERTICAL) {
               Vec3 facing = Vec3.atLowerCornerOf(((Direction)controller.getBlockState().getValue(BeltBlock.HORIZONTAL_FACING)).getStep());
               float along = (float)point.subtract(Vec3.atCenterOf(controller.getBlockPos())).dot(facing) + 0.5F;
               Vec3 off = point.subtract(BeltHelper.getVectorForOffset(controller, along));
               if (face != null) {
                  off = off.add(Vec3.atLowerCornerOf(face.getStep()).scale(0.09375));
               }

               return new Belt(controller.getBlockPos(), along, off);
            }

            return null;
         }
      }

      return null;
   }

   Vec3 step(Level level) {
      if (level.getBlockEntity(this.controller) instanceof BeltBlockEntity belt && belt.beltLength >= 1) {
         float end = belt.beltLength - 0.25F;
         this.along = Math.clamp(this.along + belt.getDirectionAwareBeltMovementSpeed(), Math.min(this.along, 0.25F), Math.max(this.along, end));
         return BeltHelper.getVectorForOffset(belt, this.along).add(this.off);
      } else {
         return null;
      }
   }
}
