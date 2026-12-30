package net.galaxihd.create_frapple.content.equipment.frapple;

import com.zurrtum.create.Create;
import com.zurrtum.create.content.equipment.armor.BacktankUtil;
import com.zurrtum.create.content.kinetics.chainConveyor.ChainConveyorBlockEntity;
import com.zurrtum.create.content.kinetics.chainConveyor.ChainConveyorPackage;
import com.zurrtum.create.content.trains.entity.Carriage;
import com.zurrtum.create.content.trains.entity.CarriageContraptionEntity;
import com.zurrtum.create.content.trains.entity.Train;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.Map.Entry;
import net.galaxihd.create_frapple.AllAdvancements;
import net.galaxihd.create_frapple.AllPackets;
import net.galaxihd.create_frapple.AllDamageTypes;
import net.galaxihd.create_frapple.AllDataComponents;
import net.galaxihd.create_frapple.AllEnchantments;
import net.galaxihd.create_frapple.AllTags;
import net.galaxihd.create_frapple.compat.sable.ShipPull;
import net.galaxihd.create_frapple.compat.sable.Ships;
import net.galaxihd.create_frapple.infrastructure.config.AllConfigs;
import net.galaxihd.create_frapple.infrastructure.config.CServer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.arrow.AbstractArrow;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.phys.Vec3;

public class FrappleServerHandler {
   private static final boolean SABLE = net.fabricmc.loader.api.FabricLoader.getInstance().isModLoaded("sable");
   private static final Map<UUID, Vec3[]> SHIPS = new HashMap<>();
   private static final Map<UUID, int[]> REELED = new HashMap<>();
   private static final Map<UUID, int[]> REELING = new HashMap<>();
   private static final Map<UUID, Integer> HOOKED = new HashMap<>();
   private static final Map<UUID, FrappleShotPacket[]> STUCK = new HashMap<>();
   private static final Map<UUID, Vec3[]> TRAIL = new HashMap<>();
   private static final double STALL = 0.012;
   private static final double GAP = 0.33;
   private static final Map<UUID, FrappleServerHandler.Fall> FALLS = new HashMap<>();
   private static final Map<UUID, Integer> SAILING = new HashMap<>();
   private static final double LEAP = 100.0;

   public FrappleServerHandler() {
   }

   public static void impact(ServerPlayer player, FrappleImpactPacket packet) {
      float damage = (Math.min(packet.speed(), 2.5F) - 0.95F) * 10.0F;
      damage *= ((Integer)AllConfigs.server().wallDamage.get()).intValue() / 100.0F;
      if (damage > 0.0F) {
         player.hurtServer(player.level(), player.damageSources().source(AllDamageTypes.TONGUE_IMPACT), damage);
      }
   }

   public static void shot(ServerPlayer player, FrappleShotPacket shot) {
      ItemStack stack = shot.offhand() ? player.getOffhandItem() : player.getMainHandItem();
      int hand = shot.offhand() ? 1 : 0;
      if (!shot.active()
         || finite(shot.anchor())
            && finite(shot.local())
            && FrappleItem.usable(stack)
            && (!shot.offhand() || (Boolean)AllConfigs.server().dualWield.get() || !FrappleItem.usable(player.getMainHandItem()))
            && player.getEyePosition().distanceTo(shot.anchor()) <= FrappleEnchantments.reach(player.level(), stack) + 8.0
            && load(player, stack)) {
         int bit = 1 << hand;
         int hands = HOOKED.getOrDefault(player.getUUID(), 0);
         int[] reeled = REELED.computeIfAbsent(player.getUUID(), id -> new int[2]);
         drop(player.level().getEntity(reeled[hand]));
         reeled[hand] = 0;
         Vec3[] ships = SHIPS.computeIfAbsent(player.getUUID(), id -> new Vec3[2]);
         ships[hand] = null;
         boolean hooked = shot.active() && shot.hit();
         Seats.aim(player, hand, shot, hooked);
         Wrenching.aim(player, hand, shot, hooked);
         STUCK.computeIfAbsent(player.getUUID(), id -> new FrappleShotPacket[2])[hand] = hooked ? shot : null;
         if (hooked) {
            Entity target = shot.entity() < 0 ? null : player.level().getEntity(shot.entity());
            boolean catcher = !player.isShiftKeyDown() && FrappleEnchantments.flycatcher(player.level(), stack) > 0.0;
            if (target != null && catcher && FrappleEnchantments.pull(target) > 0.0 && !(target instanceof Player other && !player.canHarmPlayer(other))) {
               reeled[hand] = target.getId();
               loosen(target);
            }

            if (target != null
               && !player.isShiftKeyDown()
               && isBoss(target)
               && FrappleEnchantments.level(player.level(), stack, AllEnchantments.FLYCATCHER) > 0) {
               AllAdvancements.award(player, "bigger_fish");
            }

            if (SABLE && shot.ship() && catcher && (Boolean)AllConfigs.server().stickToContraptions.get() && !ShipPull.aboard(player, shot.local())) {
               ships[hand] = shot.local();
            }

            wear(player, stack);
         }

         hands = hooked && reeled[hand] == 0 && ships[hand] == null ? hands | bit : hands & ~bit;
         if (hands == 0) {
            HOOKED.remove(player.getUUID());
         } else {
            HOOKED.put(player.getUUID(), hands);
         }

         int sailing = SAILING.getOrDefault(player.getUUID(), 0) & ~bit;
         if (SABLE && hooked && shot.ship() && ships[hand] == null && ShipPull.onShip(player, shot.local())) {
            sailing |= bit;
         }

         SAILING.put(player.getUUID(), sailing);
         player.level()
            .playSound(player, player.blockPosition(), shot.active() ? SoundEvents.FROG_TONGUE : SoundEvents.FROG_EAT, SoundSource.PLAYERS, 0.8F, 1.0F);
         AllPackets.sendToTracking(player, new FrappleTonguePacket(player.getId(), shot));
      }
   }

   private static boolean isBoss(Entity target) {
      return target instanceof net.minecraft.world.entity.boss.enderdragon.EnderDragon
         || target instanceof net.minecraft.world.entity.boss.wither.WitherBoss;
   }

   private static boolean finite(Vec3 v) {
      return Double.isFinite(v.x) && Double.isFinite(v.y) && Double.isFinite(v.z);
   }

   public static void grab(ServerPlayer player, FrappleGrabPacket grab) {
      ServerLevel level = player.level();
      ItemStack stack = grab.offhand() ? player.getOffhandItem() : player.getMainHandItem();
      if ((Boolean)AllConfigs.server().grabPackages.get()
         && stack.getItem() instanceof FrappleItem
         && !player.isSpectator()
         && player.mayBuild()
         && level.isLoaded(grab.lift())
         && level.mayInteract(player, grab.lift())
         && level.getBlockEntity(grab.lift()) instanceof ChainConveyorBlockEntity lift) {
         java.util.ArrayList<ChainConveyorBlockEntity> var12 = new java.util.ArrayList<>(List.of(lift));

         for (BlockPos connection : lift.connections) {
            if (level.getBlockEntity(grab.lift().offset(connection)) instanceof ChainConveyorBlockEntity next) {
               var12.add(next);
            }
         }

         double reach = FrappleEnchantments.reach(level, stack) + 8.0;

         for (ChainConveyorBlockEntity conveyor : var12) {
            if (take(player, grab, conveyor, conveyor.getLoopingPackages(), null, reach)) {
               return;
            }

            for (Entry<BlockPos, List<ChainConveyorPackage>> line : conveyor.getTravellingPackages().entrySet()) {
               if (take(player, grab, conveyor, line.getValue(), line.getKey(), reach)) {
                  return;
               }
            }
         }
      }
   }

   private static boolean take(
      ServerPlayer player, FrappleGrabPacket grab, ChainConveyorBlockEntity conveyor, List<ChainConveyorPackage> line, BlockPos towards, double reach
   ) {
      Iterator<ChainConveyorPackage> boxes = line.iterator();

      while (boxes.hasNext()) {
         ChainConveyorPackage box = boxes.next();
         if (box.netId == grab.netId()) {
            Vec3 at = Ships.world(player.level(), conveyor.getPackagePosition(box.chainPosition, towards));
            if (!(player.getEyePosition().distanceTo(at) > reach) && Parcels.clear(player.level(), player.getEyePosition(), at)) {
               boxes.remove();
               conveyor.notifyUpdate();
               AllPackets.sendToTrackingAndSelf(
                  player, new FrappleCargoPacket(player.getId(), grab.offhand(), box.item.copy(), false)
               );
               player.getInventory().placeItemBackInInventory(box.item.copy(), net.minecraft.util.Prediction.SERVER_ONLY);
               AllAdvancements.award(player, "porch_pirate");
               return true;
            }

            return true;
         }
      }

      return false;
   }

   public static void dismount(ServerPlayer player) {
      FrappleShotPacket[] stuck = STUCK.get(player.getUUID());
      if (player.isPassenger() && stuck != null && (stuck[0] != null || stuck[1] != null) && Mounts.mode(player) == CServer.Mounted.DISMOUNT) {
         player.stopRiding();
      }
   }

   public static void ride(ServerPlayer player) {
      if (player.getMainHandItem().getItem() instanceof FrappleItem || player.getOffhandItem().getItem() instanceof FrappleItem) {
         AllAdvancements.award(player, "tongue_tied_transit");
      }
   }

   private static void leap(ServerPlayer p) {
      FrappleServerHandler.Fall fall = FALLS.computeIfAbsent(p.getUUID(), id -> new FrappleServerHandler.Fall());
      if (!p.onGround() && !p.isInWater() && !p.onClimbable() && !p.isPassenger() && !p.isFallFlying() && !p.getAbilities().flying) {
         if (HOOKED.containsKey(p.getUUID())) {
            if (fall.peak - p.getY() >= 100.0) {
               fall.caught = p.getHealth() + p.getAbsorptionAmount();
            }

            fall.peak = p.getY();
         } else {
            fall.peak = Math.max(fall.peak, p.getY());
         }
      } else {
         if (fall.caught >= 0.0F && p.isAlive() && p.getHealth() + p.getAbsorptionAmount() >= fall.caught) {
            AllAdvancements.award(p, "leap_of_faith");
         }

         fall.caught = -1.0F;
         fall.peak = p.getY();
      }
   }

   private static boolean load(ServerPlayer player, ItemStack stack) {
      if (AllConfigs.server().mode() == CServer.AmmoMode.BACKTANK) {
         return FrappleItem.loaded(player, stack);
      } else if (AllConfigs.server().usesSlime() && !player.isCreative() && FrappleItem.charges(stack) <= 0) {
         Inventory items = player.getInventory();

         for (int i = 0; i < items.getContainerSize(); i++) {
            if (items.getItem(i).is(AllTags.AMMO)) {
               items.removeItem(i, 1);
               stack.set(AllDataComponents.CHARGES, FrappleItem.capacity(stack));
               return true;
            }
         }

         return false;
      } else {
         return true;
      }
   }

   private static void wear(ServerPlayer player, ItemStack stack) {
      CServer rules = AllConfigs.server();
      CServer.AmmoMode mode = rules.mode();
      if (!player.isCreative() && mode != CServer.AmmoMode.FREE) {
         if (mode == CServer.AmmoMode.SLIME) {
            stack.set(AllDataComponents.CHARGES, Math.max(0, FrappleItem.charges(stack) - 1));
         } else if (mode != CServer.AmmoMode.BACKTANK
            || !BacktankUtil.canAbsorbDamage(player, (Integer)rules.shotsPerTank.get()) && (Boolean)rules.backtankFallback.get()) {
            if (mode != CServer.AmmoMode.DURABILITY || player.getRandom().nextInt((Integer)rules.sticksPerWear.get()) == 0) {
               int cost = EnchantmentHelper.processDurabilityChange(player.level(), stack, 1);
               stack.setDamageValue(Math.min(stack.getMaxDamage() - 1, stack.getDamageValue() + cost));
            }
         }
      }
   }

   private static void brake(ServerPlayer p) {
      FrappleShotPacket[] stuck = STUCK.get(p.getUUID());
      if (stuck != null && p.isShiftKeyDown()) {
         for (int hand = 0; hand < 2; hand++) {
            FrappleShotPacket shot = stuck[hand];
            ItemStack stack = hand == 1 ? p.getOffhandItem() : p.getMainHandItem();
            if (shot != null && stack.getItem() instanceof FrappleItem) {
               Entity car0 = shot.entity() >= 0 ? p.level().getEntity(shot.entity()) : null;
               Vec3 at = SABLE && shot.ship() ? Ships.toWorld(p.level(), shot.local()) : (car0 != null ? car0.position() : null);
               if (at != null && p.getEyePosition().distanceTo(at) <= FrappleEnchantments.reach(p.level(), stack) + 8.0) {
                  double grip = FrappleEnchantments.grip(p.level(), stack) * AllConfigs.server().reelSpeed.getF();
                  boolean held = SABLE && shot.ship()
                     ? ShipPull.brake(p, shot.local(), grip)
                     : shot.entity() >= 0 && p.level().getEntity(shot.entity()) instanceof CarriageContraptionEntity car && stall(p, car, grip);
                  if (held && p.tickCount % 7 == hand * 3) {
                     p.level()
                        .playSound(null, p.blockPosition(), SoundEvents.CHAIN_STEP, SoundSource.PLAYERS, 0.25F, 0.75F + p.getRandom().nextFloat() * 0.1F);
                  }
               }
            }
         }
      }
   }

   private static void weigh(ServerPlayer p) {
      Vec3[] trail = TRAIL.computeIfAbsent(p.getUUID(), id -> new Vec3[]{p.position(), p.position()});
      Vec3 accel = p.position().subtract(trail[0].scale(2.0)).add(trail[1]);
      trail[1] = trail[0];
      trail[0] = p.position();
      FrappleShotPacket[] stuck = STUCK.get(p.getUUID());
      if (stuck != null && !p.onGround() && !p.isPassenger() && !p.isShiftKeyDown()) {
         for (int hand = 0; hand < 2; hand++) {
            FrappleShotPacket shot = stuck[hand];
            ItemStack stack = hand == 1 ? p.getOffhandItem() : p.getMainHandItem();
            if (shot != null && shot.ship() && stack.getItem() instanceof FrappleItem) {
               ShipPull.carry(p, shot.local(), accel, FrappleEnchantments.reach(p.level(), stack));
            }
         }
      }
   }

   private static boolean stall(ServerPlayer p, CarriageContraptionEntity car, double grip) {
      Train train = (Train)Create.RAILWAYS.trains.get(car.trainId);
      if (train != null && train.graph != null && !train.derailed && train.speed != 0.0 && car.carriageIndex < train.carriages.size()) {
         Carriage carriage = (Carriage)train.carriages.get(car.carriageIndex);
         Vec3 ahead = carriage.getLeadingPoint().getPosition(train.graph).subtract(carriage.getTrailingPoint().getPosition(train.graph)).normalize();
         if (ahead.dot(p.position().subtract(car.getBoundingBox().getCenter())) * train.speed >= 0.0) {
            return false;
         } else {
            double bite = 0.012 * grip * (p.onGround() ? 2 : 1) / train.carriages.size();
            train.speed = train.speed - Math.signum(train.speed) * Math.min(Math.abs(train.speed), bite);
            return true;
         }
      } else {
         return false;
      }
   }

   private static void reelShips(ServerPlayer p) {
      Vec3[] ships = SHIPS.get(p.getUUID());
      if (ships != null) {
         for (int hand = 0; hand < 2; hand++) {
            ItemStack stack = hand == 1 ? p.getOffhandItem() : p.getMainHandItem();
            if ((!p.isShiftKeyDown() || !(stack.getItem() instanceof FrappleItem))
               && ships[hand] != null
               && (
                  !(stack.getItem() instanceof FrappleItem)
                     || !ShipPull.pull(p, ships[hand], strength(p, stack), FrappleEnchantments.reach(p.level(), stack), ticks(p, hand, ships[hand].hashCode()))
               )) {
               ships[hand] = null;
            }
         }
      }
   }

   private static int ticks(ServerPlayer p, int hand, int what) {
      int[] t = REELING.computeIfAbsent(p.getUUID(), id -> new int[4]);
      if (t[hand + 2] != what) {
         t[hand + 2] = what;
         t[hand] = 0;
      }

      return (int)(t[hand]++);
   }

   private static void reel(ServerPlayer p) {
      int[] reeled = REELED.get(p.getUUID());
      if (reeled != null) {
         for (int hand = 0; hand < 2; hand++) {
            if (reeled[hand] != 0) {
               ItemStack stack = hand == 1 ? p.getOffhandItem() : p.getMainHandItem();
               Entity target = p.level().getEntity(reeled[hand]);
               if (target != null && target.isAlive() && stack.getItem() instanceof FrappleItem) {
                  Vec3 to = p.position().add(0.0, p.getBbHeight() / 2.0F, 0.0).subtract(target.position().add(0.0, target.getBbHeight() / 2.0F, 0.0));
                  double far = to.length();
                  double give = FrappleEnchantments.pull(target);
                  if (give <= 0.0 || strength(p, stack) <= 0.0 || far > FrappleEnchantments.reach(p.level(), stack) + 8.0) {
                     drop(target);
                     reeled[hand] = 0;
                  } else if (target instanceof CarriageContraptionEntity car) {
                     haul(p, car, strength(p, stack) * give);
                  } else {
                     winch(p, target, to, far, strength(p, stack) * give, ticks(p, hand, target.getId()));
                  }
               } else {
                  drop(target);
                  reeled[hand] = 0;
               }
            }
         }
      }
   }

   private static void haulMount(ServerPlayer p) {
      FrappleShotPacket[] stuck = STUCK.get(p.getUUID());
      Entity mount = p.getVehicle();
      if (stuck != null && mount != null && Mounts.mode(p) == CServer.Mounted.DRAG && (stuck[0] != null || stuck[1] != null)) {
         mount.resetFallDistance();
         if (!(mount.getControllingPassenger() instanceof Player)) {
            for (int hand = 0; hand < 2; hand++) {
               FrappleShotPacket shot = stuck[hand];
               ItemStack stack = hand == 1 ? p.getOffhandItem() : p.getMainHandItem();
               int[] reeled = REELED.get(p.getUUID());
               if (shot != null && stack.getItem() instanceof FrappleItem && (reeled == null || reeled[hand] == 0)) {
                  Entity on = shot.entity() < 0 ? null : p.level().getEntity(shot.entity());
                  Vec3 anchor = shot.ship()
                     ? Ships.toWorld(p.level(), shot.local())
                     : (on != null ? on.position().add(0.0, on.getBbHeight() / 2.0F, 0.0) : shot.anchor());
                  if (anchor != null) {
                     Mounts.drag(mount, anchor, FrappleEnchantments.grip(p.level(), stack) * AllConfigs.server().reelSpeed.getF());
                  }
               }
            }
         }
      }
   }

   private static double strength(ServerPlayer p, ItemStack stack) {
      return FrappleEnchantments.grip(p.level(), stack) * AllConfigs.server().reelSpeed.getF() * FrappleEnchantments.flycatcher(p.level(), stack);
   }

   private static void haul(ServerPlayer p, CarriageContraptionEntity car, double grip) {
      Train train = (Train)Create.RAILWAYS.trains.get(car.trainId);
      if (train != null && train.graph != null && !train.derailed && train.navigation.destination == null && car.carriageIndex < train.carriages.size()) {
         Carriage carriage = (Carriage)train.carriages.get(car.carriageIndex);
         Vec3 ahead = carriage.getLeadingPoint().getPosition(train.graph).subtract(carriage.getTrailingPoint().getPosition(train.graph)).normalize();
         double along = p.position().subtract(car.getBoundingBox().getCenter()).dot(ahead);
         double want = Math.abs(along) < 2.0 ? 0.0 : Math.clamp(along * 0.06, -0.35 * grip, 0.35 * grip);
         if (train.getCurrentStation() != null) {
            train.leaveStation();
         }

         train.speed = train.speed + Math.clamp(want - train.speed, -0.04, 0.04);
      }
   }

   private static boolean clears(Entity target, Vec3 dir) {
      Vec3 ahead = dir.multiply(1.0, 0.0, 1.0);
      ahead = ahead.lengthSqr() > 1.0E-4 ? ahead.normalize().scale(0.4) : Vec3.ZERO;
      return target.level().noCollision(target, target.getBoundingBox().move(ahead.x, 1.1, ahead.z));
   }

   private static void loosen(Entity target) {
      if (target instanceof AbstractArrow arrow) {
         arrow.setNoPhysics(true);
      }

      if (target.getClass().getSimpleName().equals("LaunchedPlungerEntity")) {
         try {
            target.getClass().getMethod("resetPlunged").invoke(target);
         } catch (ReflectiveOperationException var2) {
         }
      }
   }

   private static void drop(Entity target) {
      if (target instanceof AbstractArrow arrow) {
         arrow.setNoPhysics(false);
      }
   }

   private static void winch(ServerPlayer p, Entity target, Vec3 to, double far, double grip, int held) {
      Vec3 now = target.getDeltaMovement();
      target.resetFallDistance();
      Vec3 dir = to.scale(1.0 / far);
      double hold = 0.33 + p.getBbWidth() / 2.0F + target.getBbWidth() / 2.0F;
      if (far < hold + 0.25) {
         drop(target);
         double away = -now.dot(dir);
         if (far > hold && away > 0.0) {
            target.setDeltaMovement(now.add(dir.scale(away)));
                     }
      } else {
         Swing.Tune tune = Swing.tune;
         double bulk = target.getBbWidth() * target.getBbWidth() * target.getBbHeight();
         double share = 6.0 * grip / (6.0 * grip + bulk);
         double speed = Math.min(tune.top(), tune.start() + held * tune.ramp()) * share;
         speed = Math.min(speed, 0.3 + (far - hold) * 0.16);
         boolean dragged = target.onGround() && dir.y < 0.5;
         Vec3 way = dragged ? dir.multiply(1.0, 0.0, 1.0).normalize() : dir;
         double along = now.dot(way);
         Vec3 v = now;
         if (along < speed) {
            v = now.add(way.scale(dragged ? speed - along : Math.min(Ride.PULL.accel() * tune.accel() * share, speed - along)));
         } else if (along > speed * 1.5) {
            v = now.subtract(dir.scale((along - speed * 1.5) * 0.5));
         }

         Vec3 sway = v.subtract(dir.scale(v.dot(dir))).multiply(1.0, 0.0, 1.0);
         v = v.subtract(sway.scale(0.07));
         double up = dragged ? 0.0 : Math.clamp(dir.y / 0.5, 0.0, 1.0);
         v = v.add(0.0, target.getGravity() * (tune.lift() / tune.gravity()) * up, 0.0);
         if (target.horizontalCollision && v.y < 0.3 && clears(target, dir)) {
            v = new Vec3(v.x, 0.45, v.z);
         }

         target.setDeltaMovement(v);
               }
   }

   public static void tickPlayer(ServerPlayer p) {
      {
         unhook(p);
         reel(p);
         Seats.tick(p);
         haulMount(p);
         brake(p);
         if (SABLE) {
            reelShips(p);
            weigh(p);
         }

         leap(p);
         if (SAILING.getOrDefault(p.getUUID(), 0) != 0 && !p.onGround()) {
            AllAdvancements.award(p, "frappleman");
         }

         if (HOOKED.getOrDefault(p.getUUID(), 0) == 3 && !p.onGround()) {
            AllAdvancements.award(p, "dedicate_your_heart");
         }

         if (HOOKED.containsKey(p.getUUID())) {
            p.resetFallDistance();
         }
      }
   }

   private static void unhook(ServerPlayer p) {
      int hooked = HOOKED.getOrDefault(p.getUUID(), 0);
      FrappleShotPacket[] stuck = STUCK.get(p.getUUID());

      for (int hand = 0; hand < 2; hand++) {
         if (!FrappleItem.usable(hand == 1 ? p.getOffhandItem() : p.getMainHandItem())) {
            hooked &= ~(1 << hand);
            if (stuck != null) {
               stuck[hand] = null;
            }

            int bit = 1 << hand;
            SAILING.computeIfPresent(p.getUUID(), (id, s) -> s & ~bit);
         }
      }

      if (hooked == 0) {
         HOOKED.remove(p.getUUID());
      } else {
         HOOKED.put(p.getUUID(), hooked);
      }
   }

   public static void forget(Entity who) {
      int[] reeled = REELED.remove(who.getUUID());
      if (reeled != null) {
         for (int id : reeled) {
            drop(who.level().getEntity(id));
         }
      }

      HOOKED.remove(who.getUUID());
      FALLS.remove(who.getUUID());
      SAILING.remove(who.getUUID());
      SHIPS.remove(who.getUUID());
      REELING.remove(who.getUUID());
      TRAIL.remove(who.getUUID());
      Seats.forget(who.getUUID());
      STUCK.remove(who.getUUID());
      Wrenching.forget(who.getUUID());
   }

   private static final class Fall {
      double peak = -Double.MAX_VALUE;
      float caught = -1.0F;

      private Fall() {
      }
   }
}
