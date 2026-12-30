package net.galaxihd.create_frapple.content.equipment.frapple;

import com.zurrtum.create.content.contraptions.AbstractContraptionEntity;
import com.zurrtum.create.client.content.contraptions.ContraptionHandlerClient;
import net.galaxihd.create_frapple.AllTags;
import net.galaxihd.create_frapple.compat.sable.Ships;
import net.galaxihd.create_frapple.infrastructure.config.AllConfigs;
import net.galaxihd.create_frapple.infrastructure.config.CServer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.ExperienceOrb;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.item.FallingBlockEntity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.item.PrimedTnt;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.arrow.AbstractArrow;
import net.minecraft.world.entity.vehicle.VehicleEntity;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ClipContext.Block;
import net.minecraft.world.level.ClipContext.Fluid;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.HitResult.Type;

final class Anchors {
   Anchors() {
   }

   static Vec3 eye(Player player) {
      return player.pick(0.0, 1.0F, false).getLocation();
   }

   private static boolean fetchable(Entity e) {
      return e instanceof ItemEntity
         || e instanceof ExperienceOrb
         || e instanceof PrimedTnt
         || e instanceof FallingBlockEntity
         || e instanceof AbstractArrow
         || e.getClass().getSimpleName().equals("LaunchedPlungerEntity");
   }

   private static Vec3 touch(AABB body, Vec3 from, Vec3 to) {
      Vec3 exact = (Vec3)body.clip(from, to).orElse(null);
      if (exact != null) {
         double sink = Math.min(0.1, Math.min(body.getXsize(), body.getZsize()) / 4.0);
         return exact.add(to.subtract(from).normalize().scale(sink));
      } else {
         Vec3 near = (Vec3)body.inflate(0.2).clip(from, to).orElse(null);
         if (near == null) {
            return null;
         } else {
            body = body.deflate(Math.min(0.1, body.getXsize() / 4.0), Math.min(0.1, body.getYsize() / 4.0), Math.min(0.1, body.getZsize() / 4.0));
            return new Vec3(Math.clamp(near.x, body.minX, body.maxX), Math.clamp(near.y, body.minY, body.maxY), Math.clamp(near.z, body.minZ, body.maxZ));
         }
      }
   }

   private static float facing(Entity e, float partial) {
      float yaw = e instanceof LivingEntity living ? Mth.rotLerp(partial, living.yBodyRotO, living.yBodyRot) : e.getViewYRot(partial);
      return yaw * (float) (Math.PI / 180.0);
   }

   static Anchors.Hit trace(Player player, Vec3 from, Vec3 to, boolean items) {
      Level level = player.level();
      BlockHitResult block = level.clip(new ClipContext(from, to, Block.COLLIDER, Fluid.NONE, player));
      Anchors.Hit best = null;
      double near = from.distanceToSqr(to);
      CServer rules = AllConfigs.server();
      if (block.getType() == Type.BLOCK) {
         Vec3 spot = block.getLocation().add(Vec3.atLowerCornerOf(block.getDirection().getStep()).scale(0.06));
         Vec3 ship = Ships.on(level, spot) ? Ships.toWorld(level, spot) : null;
         if (ship == null || (Boolean)rules.stickToContraptions.get()) {
            best = new Anchors.Hit(
               ship != null ? ship : spot, -1, ship != null, spot, ship != null ? Ships.face(level, spot, block.getDirection()) : block.getDirection()
            );
            near = from.distanceToSqr(best.point);
         }
      }

      for (Entity e : level.getEntities(
         player,
         new AABB(from, to).inflate(2.0),
         ex -> ex != player.getVehicle()
            && !ex.isRemoved()
            && (ex.getBoundingBox().inflate(1.0).clip(from, to).isPresent() || ex.getBoundingBox().inflate(1.0).contains(from))
      )) {
         Anchors.Hit found = null;
         if (e instanceof AbstractContraptionEntity contraption && (Boolean)rules.stickToContraptions.get()) {
            BlockHitResult hit = ContraptionHandlerClient.rayTraceContraption(from, to, contraption);
            if (hit != null && hit.getType() == Type.BLOCK) {
               found = new Anchors.Hit(contraption.toGlobalVector(hit.getLocation(), 1.0F), e.getId(), false, hit.getLocation(), hit.getDirection());
            }
         } else if ((Boolean)rules.stickToEntities.get()
               && (e instanceof LivingEntity living && living.isAlive() && !living.isSpectator() || e instanceof VehicleEntity)
            || items && fetchable(e)) {
            Vec3 spot = touch(e.getBoundingBox(), from, to);
            if (spot != null) {
               found = new Anchors.Hit(spot, e.getId(), false, spot.subtract(e.position()).yRot(facing(e, 1.0F)), null);
            }
         }

         if (found != null && from.distanceToSqr(found.point) < near) {
            best = found;
            near = from.distanceToSqr(found.point);
         }
      }

      return best;
   }

   static boolean slips(Level level, Anchors.Hit hit) {
      if (hit.face() != null && hit.entity() < 0 && !hit.ship()) {
         Vec3 into = Vec3.atLowerCornerOf(hit.face().getStep()).scale(0.12);
         BlockPos in = BlockPos.containing(hit.point().subtract(into));
         if (!level.isLoaded(in)) {
            return false;
         } else {
            BlockState state = level.getBlockState(in);
            if (state.isAir() && level.isLoaded(in.relative(hit.face().getOpposite()))) {
               state = level.getBlockState(in.relative(hit.face().getOpposite()));
            }

            return state.is(AllTags.UNSTICKABLE);
         }
      } else {
         return false;
      }
   }

   static Vec3 now(Level level, int entity, boolean ship, Vec3 local) {
      return ship ? Ships.toWorld(level, local) : at(level, entity, false, local, 1.0F);
   }

   static Vec3 at(Level level, int entity, boolean ship, Vec3 local, float partial) {
      if (ship) {
         return Ships.drawn(level, local, partial);
      } else {
         Entity e = level.getEntity(entity);
         if (e != null && !e.isRemoved() && !(e instanceof LivingEntity living && !living.isAlive())) {
            Vec3 out;
            if (e instanceof AbstractContraptionEntity contraption) {
               out = contraption.toGlobalVector(local, partial, true).lerp(contraption.toGlobalVector(local, partial), partial);
            } else {
               out = e.getPosition(partial).add(local.yRot(-facing(e, partial)));
            }

            return Double.isFinite(out.x) && Double.isFinite(out.y) && Double.isFinite(out.z) ? out : null;
         } else {
            return null;
         }
      }
   }

   record Hit(Vec3 point, int entity, boolean ship, Vec3 local, Direction face) {
      boolean moves() {
         return this.entity >= 0 || this.ship;
      }
   }
}
