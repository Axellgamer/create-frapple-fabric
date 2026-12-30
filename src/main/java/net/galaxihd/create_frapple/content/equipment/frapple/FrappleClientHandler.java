package net.galaxihd.create_frapple.content.equipment.frapple;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.galaxihd.create_frapple.compat.sable.Ships;
import net.galaxihd.create_frapple.infrastructure.config.AllConfigs;
import net.galaxihd.create_frapple.infrastructure.config.CClient;
import net.galaxihd.create_frapple.infrastructure.config.CServer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.Direction;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import org.joml.Quaternionf;

public final class FrappleClientHandler {
   private static final float LANDING = 0.5F;
   private static final double HAND = 0.4;
   public static final FrappleClientHandler.State[] SELF = new FrappleClientHandler.State[]{new FrappleClientHandler.State(), new FrappleClientHandler.State()};
   private static final Map<Integer, FrappleClientHandler.State[]> OTHERS = new HashMap<>();
   private static boolean wasUse;
   private static boolean wasAttack;
   private static boolean wasJump;
   private static boolean fresh;
   private static int grounded;
   private static Vec3 velocity = Vec3.ZERO;
   private static boolean coasting;
   private static final float WRENCH_RETURN = 0.42F;
   private static long usedAt;
   private static final double SPEED = 6.5;
   private static final double DRAG = 0.93;
   private static final double DROOP = 0.045;
   private static final double[] LEEWAY = new double[]{1.2, 2.4, 3.6, 5.0};
   private static final Map<Long, FrappleClientHandler.Aim> AIMED = new HashMap<>();
   private static int aimedAt = -1;
   private static boolean launch;

   public FrappleClientHandler() {
   }

   static boolean busy() {
      return SELF[0].hooked || SELF[1].hooked || coasting;
   }

   public static boolean holds(LocalPlayer p) {
      return has(p, false) || has(p, true);
   }

   static boolean canSwing(int me) {
      return Minecraft.getInstance().player.getId() == me && (SELF[0].ready && !SELF[0].active || SELF[1].ready && !SELF[1].active);
   }

   public static FrappleClientHandler.State of(int entityId, boolean offhand) {
      LocalPlayer me = Minecraft.getInstance().player;
      FrappleClientHandler.State[] both = me != null && me.getId() == entityId ? SELF : OTHERS.get(entityId);
      return both == null ? null : both[offhand ? 1 : 0];
   }

   public static void remote(FrappleTonguePacket msg) {
      ClientLevel level = Minecraft.getInstance().level;
      if (level != null && level.getEntity(msg.entity()) instanceof Player p) {
         FrappleShotPacket var9 = msg.shot();
         FrappleClientHandler.State s = OTHERS.computeIfAbsent(
            msg.entity(), k -> new FrappleClientHandler.State[]{new FrappleClientHandler.State(), new FrappleClientHandler.State()}
         )[var9.offhand() ? 1 : 0];
         if (var9.active()) {
            Vec3 from = Anchors.eye(p);
            int n = Math.max(2, (int)(from.distanceTo(var9.anchor()) / 4.5));
            List<Vec3> arc = new ArrayList<>();

            for (int i = 0; i <= n; i++) {
               arc.add(from.lerp(var9.anchor(), (double)i / n).add(0.0, 0.02 * i * (n - i), 0.0));
            }

            s.fire(arc, var9.hit(), var9.offhand());
            if (var9.entity() >= 0 || var9.ship()) {
               s.stuck = new Anchors.Hit(var9.anchor(), var9.entity(), var9.ship(), var9.local(), null);
            } else if (var9.hit()) {
               s.belt = Belt.at(level, var9.anchor(), null);
            }
         } else {
            s.letGo();
         }
      }
   }

   public static void cargo(FrappleCargoPacket msg) {
      FrappleClientHandler.State s = of(msg.entity(), msg.offhand());
      if (s != null) {
         s.cargo = msg.cargo();
         s.snap = s.snap | msg.snap();
      }
   }

   static boolean justUsed() {
      return System.currentTimeMillis() - usedAt < 600L;
   }

   public static void fire() {
      usedAt = System.currentTimeMillis();
      LocalPlayer p = Minecraft.getInstance().player;
      if (p != null && fresh && !p.isSpectator()) {
         fresh = false;
         boolean main = has(p, false);
         boolean off = has(p, true) && !split(p);
         if (main) {
            shoot(p, false);
         }

         if (off) {
            shoot(p, true);
         }
      }
   }

   static boolean split(LocalPlayer p) {
      return AllConfigs.client().dualControls.get() == CClient.DualControls.MOUSE && has(p, false) && has(p, true);
   }

   private static boolean keeps(LocalPlayer p, FrappleClientHandler.State s) {
      boolean offhand = s == SELF[1];
      return has(p, offhand) || (s.hooked || s.riding) && (offhand ? p.getOffhandItem() : p.getMainHandItem()).getItem() instanceof FrappleItem;
   }

   static boolean has(LocalPlayer p, boolean offhand) {
      return offhand && !AllConfigs.server().dualWield.get() && FrappleItem.usable(p.getMainHandItem())
         ? false
         : FrappleItem.usable(offhand ? p.getOffhandItem() : p.getMainHandItem());
   }

   public static void tick() {
      Minecraft mc = Minecraft.getInstance();
      LocalPlayer p = mc.player;
      if (p != null && !mc.isPaused()) {
         boolean use = mc.gui.screen() == null && mc.options.keyUse.isDown();
         boolean attack = mc.gui.screen() == null && mc.options.keyAttack.isDown();
         boolean split = split(p);
         boolean jump = mc.gui.screen() == null && mc.options.keyJump.isDown();
         CServer rules = AllConfigs.server();
         Swing.reelRate = rules.reelSpeed.getF();
         Swing.topSpeed = ((Integer)rules.maxSpeed.get()).intValue() / 100.0;
         Swing.airControl = rules.airControl.getF();
         Swing.vaultPower = ((Integer)rules.vaultPower.get()).intValue() / 100.0;
         Swing.rappel = ((Integer)rules.rappelSpeed.get()).intValue() / 100.0;
         Swing.pump = ((Integer)rules.swingPump.get()).intValue() / 100.0;
         Swing.swingSpeed = ((Integer)rules.swingSpeed.get()).intValue() / 100.0;
         Swing.catchKeep = ((Integer)rules.catchKeep.get()).intValue() / 100.0;
         Swing.give = ((Integer)rules.overStretch.get()).intValue() / 100.0;
         Swing.sneakLowers = (Boolean)rules.sneakLowers.get();
         Rope.wraps = (Boolean)rules.ropeWrapping.get();
         fresh = use && !wasUse;
         if (split && attack && !wasAttack && !p.isSpectator()) {
            shoot(p, true);
         }

         for (FrappleClientHandler.State s : SELF) {
            boolean held = split && s == SELF[1] ? attack : use;
            if (s.active
               && (
                  !held && s.parcel == null && s.wrench == null && (!s.riding || FrappleChainHandler.holdToRide())
                     || !keeps(p, s)
                     || !p.isAlive()
                     || p.isPassenger() && !s.mounted
               )) {
               release(p, s);
            }
         }

         grounded = p.onGround() ? 4 : Math.max(0, grounded - 1);
         if (jump && !wasJump && p.isShiftKeyDown() && (SELF[0].hooked && SELF[0].over > 0.4 || SELF[1].hooked && SELF[1].over > 0.4)) {
            launch = true;
         }

         Vec3 kicked = launch
            ? null
            : (
               (SELF[0].hooked || SELF[1].hooked) && jump && !wasJump && grounded == 0 && p.isShiftKeyDown()
                  ? Swing.kick(Swing.Body.of(p), SELF, velocity)
                  : null
            );
         if (kicked != null) {
            velocity = kicked;
            p.setDeltaMovement(velocity);
         } else if (!launch && (SELF[0].hooked || SELF[1].hooked) && jump && !wasJump && grounded == 0) {
            for (FrappleClientHandler.State sx : SELF) {
               if (sx.active) {
                  release(p, sx);
               }
            }

            velocity = Swing.vault(velocity, SELF);
            p.setDeltaMovement(velocity);
            p.resetFallDistance();
         }

         wasUse = use;
         wasAttack = attack;
         wasJump = jump;

         for (FrappleClientHandler.State sxx : SELF) {
            ItemStack stack = sxx == SELF[1] ? p.getOffhandItem() : p.getMainHandItem();
            if (has(p, sxx == SELF[1])) {
               sxx.reach = FrappleEnchantments.reach(p.level(), stack);
               sxx.grip = FrappleEnchantments.grip(p.level(), stack);
               sxx.leap = FrappleEnchantments.leap(p.level(), stack);
               sxx.reel = FrappleEnchantments.flycatcher(p.level(), stack) > 0.0;
            }

            FrappleClientHandler.Aim aim = has(p, sxx == SELF[1]) && FrappleItem.loaded(p, stack) && !sxx.active ? target(p, sxx.reach, sxx.reel) : null;
            boolean can = aim != null;
            if (can && aim.chain != null && !FrappleChainHandler.aboard()) {
               FrappleChainHandler.preview(aim.chain);
            }

            sxx.seen = can ? 4 : Math.max(0, sxx.seen - 1);
            sxx.ready = sxx.seen > 0 && !sxx.active;
            sxx.animate();
            if (sxx.active && !sxx.follow(p.level())) {
               release(p, sxx);
            }

            if (sxx.active && sxx.parcel != null && sxx.out >= 1.0F) {
               net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking.send(new FrappleGrabPacket(sxx.parcel.lift(), sxx.parcel.netId(), sxx.offhand));
               release(p, sxx);
            }

            if (sxx.active && sxx.wrench != null && sxx.out >= 1.0F) {
               net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking.send(sxx.wrench);
               release(p, sxx);
               sxx.snap = true;
            }

            if (sxx.active && sxx.hit && sxx.out >= 1.0F && !sxx.hooked && !sxx.fetching && !sxx.riding && sxx.wrench == null) {
               latch(p, sxx);
            }

            if (sxx.active && sxx.fetching && sxx.out >= 1.0F) {
               sxx.work = 1.0F;
               sxx.taut = 1.0F;
               if (Swing.Body.of(p).centre().distanceTo(sxx.anchor(1.0F)) > 2.0) {
                  rattle(p);
               }
            }
         }

         FrappleChainHandler.adopt(p);

         for (FrappleClientHandler.State sxx : SELF) {
            FrappleChainHandler.tick(p, sxx);
         }

         if (FrappleChainHandler.aboard()) {
            for (FrappleClientHandler.State sxx : SELF) {
               if (sxx.active && sxx.hooked) {
                  release(p, sxx);
               }
            }

            coasting = false;
         }

         if (SELF[0].hooked || SELF[1].hooked) {
            swing(p);
         } else if (coasting) {
            coast(p);
         }

         OTHERS.keySet().removeIf(id -> !(mc.level.getEntity(id) instanceof Player));
         OTHERS.forEach((id, both) -> {
            Player other = (Player)mc.level.getEntity(id);

            for (FrappleClientHandler.State sxxx : both) {
               sxxx.animate();
               if (!sxxx.active) {
                  sxxx.hooked = false;
               } else if (!sxxx.follow(mc.level)) {
                  sxxx.letGo();
               } else if (sxxx.hit && !(sxxx.out < 1.0F)) {
                  Vec3 centre = other.position().add(0.0, other.getBbHeight() / 2.0F, 0.0);
                  if (!sxxx.hooked) {
                     sxxx.hooked = true;
                     sxxx.rope.start(sxxx.anchor, centre);
                     sxxx.length = centre.distanceTo(sxxx.anchor);
                  }

                  sxxx.rope.update(other, centre);
                  sxxx.taut = 1.0F;
                  sxxx.work = 1.0F;
               }
            }
         });
      }
   }

   private static void latch(LocalPlayer p, FrappleClientHandler.State s) {
      if (!SELF[0].hooked && !SELF[1].hooked) {
         velocity = p.isPassenger() ? p.getVehicle().getDeltaMovement() : p.getDeltaMovement();
      }

      coasting = false;
      if (s.mounted && p.isPassenger() && Mounts.mode(p) == CServer.Mounted.DISMOUNT) {
         Entity mount = p.getVehicle();
         Vec3 carried = mount.position().subtract(mount.xo, mount.yo, mount.zo);
         p.stopRiding();
         p.setDeltaMovement(carried);
         velocity = carried;
         net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking.send(FrappleDismountPacket.INSTANCE);
      }

      s.latch(s.anchor, Swing.Body.of(p).centre(), s.direct);
      s.cord.flick(0.05);
      p.playSound(SoundEvents.SLIME_BLOCK_PLACE, 0.7F, 1.4F);
      p.playSound(SoundEvents.CHAIN_HIT, 0.8F, s.direct ? 1.5F : 1.1F);
   }

   private static Vec3 look(LocalPlayer p, Vec3 from, Vec3 dir, double reach, boolean items) {
      Anchors.Hit hit = Anchors.trace(p, from, from.add(dir.scale(reach)), items);
      return hit != null && !Anchors.slips(p.level(), hit) ? hit.point() : null;
   }

   private static FrappleClientHandler.Aim aim(LocalPlayer p, Vec3 dir, double reach, boolean items) {
      Vec3 eye = Anchors.eye(p);
      Vec3 point = look(p, eye, dir, reach, items);
      if (point != null) {
         return new FrappleClientHandler.Aim(point, true);
      } else {
         Vec3 side = dir.cross(new Vec3(0.0, 1.0, 0.0));
         side = side.lengthSqr() < 1.0E-4 ? new Vec3(1.0, 0.0, 0.0) : side.normalize();
         Vec3 up = side.cross(dir).normalize();

         for (double degrees : LEEWAY) {
            double r = Math.tan(Math.toRadians(degrees));
            Vec3 best = null;

            for (int i = 0; i < 8; i++) {
               double a = i * Math.PI / 4.0;
               Vec3 near = look(p, eye, dir.add(up.scale(Math.cos(a) * r)).add(side.scale(Math.sin(a) * r)).normalize(), reach, items);
               if (near != null && (best == null || near.distanceToSqr(eye) < best.distanceToSqr(eye))) {
                  best = near;
               }
            }

            if (best != null) {
               return new FrappleClientHandler.Aim(best, false);
            }
         }

         return null;
      }
   }

   private static FrappleChainHandler.Point nearChain(LocalPlayer p, Vec3 eye, Vec3 dir, double reach) {
      Vec3 side = dir.cross(new Vec3(0.0, 1.0, 0.0));
      side = side.lengthSqr() < 1.0E-4 ? new Vec3(1.0, 0.0, 0.0) : side.normalize();
      Vec3 up = side.cross(dir).normalize();

      for (double degrees : LEEWAY) {
         double r = Math.tan(Math.toRadians(degrees));
         FrappleChainHandler.Point best = null;

         for (int i = 0; i < 8; i++) {
            double a = i * Math.PI / 4.0;
            FrappleChainHandler.Point near = FrappleChainHandler.find(
               p.level(), eye, dir.add(up.scale(Math.cos(a) * r)).add(side.scale(Math.sin(a) * r)).normalize(), reach
            );
            if (near != null && (best == null || near.at().distanceToSqr(eye) < best.at().distanceToSqr(eye))) {
               best = near;
            }
         }

         if (best != null) {
            return best;
         }
      }

      return null;
   }

   private static Vec3 lob(Vec3 eye, Vec3 target) {
      double reach = eye.distanceTo(target);
      Vec3 want = target.subtract(eye);
      Vec3 dir = want.normalize();

      for (int pass = 0; pass < 4; pass++) {
         Vec3 at = eye;
         Vec3 speed = dir.scale(6.5);

         for (int i = 0; i < 40; i++) {
            Vec3 next = at.add(speed);
            if (eye.distanceTo(next) >= reach) {
               double was = eye.distanceTo(at);
               at = at.lerp(next, (reach - was) / Math.max(1.0E-6, eye.distanceTo(next) - was));
               break;
            }

            at = next;
            speed = speed.scale(0.93).add(0.0, -0.045, 0.0);
         }

         dir = dir.scale(reach).add(target.subtract(at)).normalize();
      }

      return dir;
   }

   private static FrappleClientHandler.Aim target(LocalPlayer p, double reach, boolean items) {
      if (aimedAt != p.tickCount) {
         AIMED.clear();
         aimedAt = p.tickCount;
      }

      return AIMED.computeIfAbsent(Double.doubleToLongBits(reach) * 2L + (items ? 1 : 0), k -> search(p, reach, items));
   }

   private static FrappleClientHandler.Aim search(LocalPlayer p, double reach, boolean items) {
      FrappleClientHandler.Aim aim = aim(p, p.getLookAngle(), reach, items);
      Vec3 eye = Anchors.eye(p);
      FrappleChainHandler.Point chain = FrappleChainHandler.find(p.level(), eye, p.getLookAngle(), reach);
      if (chain == null) {
         chain = nearChain(p, eye, p.getLookAngle(), reach);
      }

      Parcels.Point parcel = AllConfigs.server().grabPackages.get() ? Parcels.find(p.level(), eye, p.getLookAngle(), reach) : null;
      if (parcel == null
         || aim != null && aim.direct && !(parcel.at().distanceTo(eye) <= aim.point.distanceTo(eye) + 1.0)
         || chain != null && !(parcel.at().distanceTo(eye) <= chain.at().distanceTo(eye) + 0.5)) {
         return chain == null || aim != null && aim.direct && !(chain.at().distanceTo(eye) <= aim.point.distanceTo(eye) + 1.0)
            ? aim
            : new FrappleClientHandler.Aim(chain.at(), true, chain, null);
      } else {
         return new FrappleClientHandler.Aim(parcel.at(), true, null, parcel);
      }
   }

   private static void shoot(LocalPlayer p, boolean offhand) {
      if (FrappleItem.loaded(p, offhand ? p.getOffhandItem() : p.getMainHandItem())) {
         FrappleClientHandler.State s = SELF[offhand ? 1 : 0];
         FrappleClientHandler.Aim aim = target(p, s.reach, s.reel);
         Vec3 at = Anchors.eye(p);
         Vec3 speed = (aim == null ? p.getLookAngle() : lob(at, aim.point)).scale(6.5);
         List<Vec3> flight = new ArrayList<>(List.of(at));
         Anchors.Hit got = null;
         FrappleChainHandler.Point chain = aim == null ? null : aim.chain;
         Parcels.Point parcel = aim == null ? null : aim.parcel;
         if (chain != null || parcel != null) {
            Vec3 to = aim.point;
            got = new Anchors.Hit(to, -1, false, Vec3.ZERO, null);
            int steps = (int)Math.ceil(at.distanceTo(to) / 6.5);

            for (int i = 1; i <= steps; i++) {
               flight.add(at.lerp(to, (double)i / steps));
            }
         }

         for (double gone = 0.0; got == null && gone < s.reach + 3.0 && flight.size() < 60; speed = speed.scale(0.93).add(0.0, -0.045, 0.0)) {
            got = Anchors.trace(p, at, at.add(speed), s.reel);
            Vec3 next = got != null ? got.point() : at.add(speed);
            gone += at.distanceTo(next);
            at = next;
            flight.add(next);
         }

         if (got == null && aim != null) {
            Vec3 eye = Anchors.eye(p);
            got = Anchors.trace(p, eye, aim.point.add(aim.point.subtract(eye).normalize().scale(0.5)), s.reel);
            if (got != null) {
               flight = new ArrayList<>(List.of(eye, got.point()));
            }
         }

         if (got != null && Anchors.slips(p.level(), got)) {
            got = null;
         }

         if (SELF[0].riding || SELF[1].riding) {
            FrappleChainHandler.hopOff();
         }

         SELF[0].riding = SELF[1].riding = false;
         s.fire(flight, got != null, offhand);
         s.mounted = p.isPassenger();
         s.chain = chain;
         s.parcel = parcel;
         s.wrench = chain == null && parcel == null ? Wrenching.aim(p, got, offhand) : null;
         if (got != null && got.moves()) {
            s.stuck = got;
         } else if (got != null && chain == null && parcel == null) {
            s.belt = Belt.at(p.level(), got.point(), got.face());
         }

         s.ride = Ride.of(p.level(), got);
         s.face = got != null && !got.moves() && chain == null && parcel == null ? got.face() : null;
         s.fetching = s.reel
            && !p.isShiftKeyDown()
            && got != null
            && (got.entity() >= 0 && FrappleEnchantments.pull(p.level().getEntity(got.entity())) > 0.0 || got.ship() && Ships.draggable(p, got.local()));
         s.direct = aim != null && aim.direct;
         p.playSound(SoundEvents.FROG_TONGUE, 0.8F, 1.25F);
         net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking.send(
            FrappleShotPacket.fired(
               got != null,
               offhand,
               s.anchor,
               s.stuck == null ? -1 : s.stuck.entity(),
               s.stuck != null && s.stuck.ship(),
               s.stuck == null ? Vec3.ZERO : s.stuck.local()
            )
         );
      }
   }

   static void release(LocalPlayer p, FrappleClientHandler.State s) {
      boolean wasHooked = s.hooked;
      boolean wasRiding = s.riding;
      s.letGo();
      if (wasRiding && !SELF[0].riding && !SELF[1].riding) {
         FrappleChainHandler.hopOff();
         if (!p.onGround()) {
            velocity = ChainSwing.flung(p);
            coasting = true;
            p.setDeltaMovement(velocity);
         }
      }

      if (wasHooked && !SELF[0].hooked && !SELF[1].hooked && !p.onGround()) {
         coasting = true;
         p.setDeltaMovement(velocity);
      }

      p.playSound(SoundEvents.FROG_EAT, 0.6F, 1.1F);
      net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking.send(FrappleShotPacket.letGo(s.offhand));
   }

   private static void rattle(LocalPlayer p) {
      if (p.tickCount % 3 == 0) {
         float pitch = 1.1F + (float)Math.min(0.6, p.getDeltaMovement().length() * 0.5);
         p.playSound(SoundEvents.CHAIN_STEP, 0.3F, pitch);
      }
   }

   private static void coast(LocalPlayer p) {
      if (!p.onGround() && !bogged(p) && !p.isPassenger() && !p.isFallFlying() && !p.getAbilities().flying) {
         Swing.Body body = Swing.Body.of(p);
         velocity = Swing.fly(body, keys(p), Swing.bumped(body, velocity, FrappleClientHandler::hurt), null, false);
         p.setDeltaMovement(velocity);
      } else {
         coasting = false;
      }
   }

   private static Swing.Keys keys(LocalPlayer p) {
      boolean sneak = p.isShiftKeyDown() && !launch;
      net.minecraft.world.phys.Vec2 mv = p.input.getMoveVector();
      return new Swing.Keys(mv.y, mv.x, sneak);
   }

   private static void hurt(double lost) {
      net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking.send(new FrappleImpactPacket((float)lost));
   }

   private static void swing(LocalPlayer p) {
      Vec3 centre = Swing.Body.of(p).centre();

      for (FrappleClientHandler.State s : SELF) {
         if (s.hooked) {
            s.rope.update(p, centre);
            if (centre.distanceTo(s.rope.pivot()) + s.rope.wrapped() > s.reach * (1.0 + Swing.give) + 6.0) {
               release(p, s);
            }
         }
      }

      if (!SELF[0].hooked && !SELF[1].hooked) {
         launch = false;
      } else if (p.isPassenger()) {
         Entity mount = p.getVehicle();
         if (Mounts.mode(p) == CServer.Mounted.DRAG) {
            Swing.Body body = new Swing.Body(
               mount.position(),
               new Vec3(mount.getX() - mount.xo, mount.getY() - mount.yo, mount.getZ() - mount.zo),
               (float)(p.getY() + p.getBbHeight() - mount.getY()),
               mount.onGround(),
               mount.horizontalCollision,
               mount.verticalCollision,
               p.getYRot(),
               p.getLookAngle(),
               mount.getDeltaMovement(),
               false
            );
            Swing.Out out = Swing.step(body, SELF, velocity, new Swing.Keys(0.0F, 0.0F, false), lost -> {});
            velocity = out.velocity();
            mount.setDeltaMovement(out.move());
            mount.resetFallDistance();
         }

         launch = false;
      } else {
         if (bogged(p)) {
            velocity = p.getDeltaMovement();
         }

         double[] was = new double[]{SELF[0].over, SELF[1].over};

         for (FrappleClientHandler.State sx : SELF) {
            sx.hand = (sx.offhand == (p.getMainArm() == HumanoidArm.RIGHT) ? -1 : 1) * 0.4;
         }

         Swing.Out out = Swing.step(Swing.Body.of(p), SELF, velocity, keys(p), FrappleClientHandler::hurt);
         launch = false;
         if (out.pulling()) {
            rattle(p);
         }

         velocity = out.velocity();
         p.setDeltaMovement(out.move());
         p.resetFallDistance();

         for (FrappleClientHandler.State sx : SELF) {
            if (sx.hooked) {
               double strain = Swing.give > 0.0 ? Math.min(1.0, sx.over / (sx.reach * Swing.give)) : 0.0;
               float wobble = 0.9F + p.getRandom().nextFloat() * 0.2F;
               if (sx.snapped) {
                  p.playSound(SoundEvents.SLIME_JUMP, 0.45F, 1.3F * wobble);
                  release(p, sx);
               } else if (sx.over > (sx.offhand ? was[1] : was[0]) && p.tickCount % 8 == 0) {
                  p.playSound(SoundEvents.SLIME_SQUISH_SMALL, 0.12F + 0.1F * (float)strain, (0.85F + 0.5F * (float)strain) * wobble);
               } else if (sx.flung) {
                  p.playSound(SoundEvents.SLIME_JUMP_SMALL, 0.35F, 1.2F * wobble);
                  release(p, sx);
                  coasting = true;
               }
            }
         }
      }
   }

   static boolean bogged(LocalPlayer p) {
      BlockState in = p.getInBlockState();
      return p.onClimbable() || p.isInWater() || p.isInLava() || p.isInPowderSnow || in.is(Blocks.COBWEB) || in.is(Blocks.SWEET_BERRY_BUSH);
   }

   public static void leave() {
      drop();
   }

   private static void drop() {
      launch = false;
      velocity = Vec3.ZERO;

      for (FrappleClientHandler.State s : SELF) {
         s.active = false;
         s.hooked = false;
         s.riding = false;
         s.chain = null;
         s.parcel = null;
         s.wrench = null;
         s.cargo = ItemStack.EMPTY;
         s.stuck = null;
         s.belt = null;
         s.out = s.outOld = 0.0F;
      }

      coasting = false;
      RopeSlide.stop();
      ChainSwing.reset();
      OTHERS.clear();
   }

   private record Aim(Vec3 point, boolean direct, FrappleChainHandler.Point chain, Parcels.Point parcel) {
      Aim(Vec3 point, boolean direct) {
         this(point, direct, null, null);
      }
   }

   public static final class State extends Swing.Hook {
      public boolean active;
      public boolean hit;
      public boolean offhand;
      public Vec3 anchor = Vec3.ZERO;
      public float out;
      public float outOld;
      public float travel = 1.0F;
      public float jaw;
      public float jawOld;
      public float spin;
      public float spinOld;
      float stretch;
      float stretchOld;
      float squish;
      float squishOld;
      float landing;
      boolean reel;
      boolean fetching;
      boolean riding;
      int waiting;
      double closest;
      FrappleChainHandler.Point chain;
      Parcels.Point parcel;
      FrappleWrenchPacket wrench;
      boolean snap;
      boolean mounted;
      ItemStack cargo = ItemStack.EMPTY;
      final Cord cord = new Cord();
      final Drape.Ease ease = new Drape.Ease();
      Quaternionf rest;
      Vec3 frame;
      Direction face;
      List<Vec3> path = new ArrayList<>();
      boolean ready;
      boolean direct;
      int seen;
      Anchors.Hit stuck;
      Belt belt;
      Vec3 anchorOld = Vec3.ZERO;
      List<Vec3> back = new ArrayList<>();

      public State() {
      }

      boolean follow(Level level) {
         this.anchorOld = this.anchor;
         this.carry = Vec3.ZERO;
         if (this.parcel != null) {
            Vec3 at = Parcels.where(level, this.parcel.netId());
            if (at == null) {
               return false;
            } else {
               this.anchor = at;
               this.path.set(this.path.size() - 1, at);
               return true;
            }
         } else if (this.stuck == null && this.belt == null) {
            return true;
         } else {
            Vec3 now = this.belt != null ? this.belt.step(level) : Anchors.now(level, this.stuck.entity(), this.stuck.ship(), this.stuck.local());
            if (now == null) {
               return false;
            } else {
               if (now.distanceTo(this.anchor) < 3.0) {
                  this.carry = now.subtract(this.anchor);
               } else {
                  this.anchorOld = now;
               }

               this.anchor = now;
               if (!this.hooked) {
                  this.path.set(this.path.size() - 1, now);
               } else if (!this.rope.points.isEmpty()) {
                  this.rope.points.set(0, now);
               }

               return true;
            }
         }
      }

      void letGo() {
         if (this.active) {
            this.back = this.hooked && !this.rope.points.isEmpty() ? new ArrayList<>(this.rope.points) : new ArrayList<>(List.of(this.tip(this.out)));
            this.active = false;
            this.hooked = false;
            this.pulling = 0;
            this.taut = 0.0F;
            this.over = this.overOld = this.drawn = 0.0;
            this.riding = false;
            this.chain = null;
            this.parcel = null;
            this.wrench = null;
            this.out = this.outOld = 1.0F;
         }
      }

      public Vec3 anchor(float partial) {
         return this.anchorOld.lerp(this.anchor, partial);
      }

      boolean moving() {
         return this.belt != null || this.stuck != null && this.stuck.moves();
      }

      Vec3 riding(Level level, float partial) {
         if (this.belt != null && this.out >= 1.0F) {
            return this.anchor(partial);
         } else {
            return this.stuck != null && this.stuck.moves() && !(this.out < 1.0F)
               ? Anchors.at(level, this.stuck.entity(), this.stuck.ship(), this.stuck.local(), partial)
               : null;
         }
      }

      float stretch(float partial) {
         return this.stretchOld + (this.stretch - this.stretchOld) * partial;
      }

      float squish(float partial) {
         return this.squishOld + (this.squish - this.squishOld) * partial;
      }

      public float out(float partial) {
         return this.outOld + (this.out - this.outOld) * partial;
      }

      public float spin(float partial) {
         return this.spinOld + (this.spin - this.spinOld) * partial;
      }

      public float jaw(float partial) {
         return this.jawOld + (this.jaw - this.jawOld) * partial;
      }

      void fire(List<Vec3> flight, boolean hit, boolean offhand) {
         this.path = flight;
         this.anchor = flight.get(flight.size() - 1);
         this.hit = hit;
         this.offhand = offhand;
         this.active = true;
         this.hooked = false;
         this.out = this.outOld = 0.0F;
         this.work = 1.0F;
         this.stuck = null;
         this.belt = null;
         this.chain = null;
         this.parcel = null;
         this.wrench = null;
         this.snap = false;
         this.mounted = false;
         this.cargo = ItemStack.EMPTY;
         this.riding = false;
         this.waiting = 0;
         this.closest = Double.MAX_VALUE;
         this.rest = null;
         this.frame = null;
         this.face = null;
         this.cord.reset();
         this.ease.reset();
         this.anchorOld = this.anchor;
         this.carry = Vec3.ZERO;
         this.travel = Math.max(1, flight.size() - 1);
      }

      Vec3 tip(float part) {
         float at = Math.clamp(part, 0.0F, 1.0F) * (this.path.size() - 1);
         int i = Math.min((int)at, this.path.size() - 2);
         return this.path.get(i).lerp(this.path.get(i + 1), at - i);
      }

      void animate() {
         this.outOld = this.out;
         this.jawOld = this.jaw;
         this.out = this.active ? Math.min(1.0F, this.out + 1.0F / this.travel) : Math.max(0.0F, this.out - (this.snap ? 0.42F : 0.17F));
         if (this.active && this.out >= 1.0F && !this.hit) {
            this.letGo();
         }

         if (!this.active && this.out == 0.0F) {
            this.cargo = ItemStack.EMPTY;
            this.snap = false;
         }

         float open = !this.active && !(this.out > 0.0F) ? (this.ready ? 20.0F : 0.0F) : 36.0F;
         this.jaw = this.jaw + (open - this.jaw) * 0.55F;
         this.work *= 0.9F;
         float pull = this.active && this.out >= 1.0F && this.hit
            ? (this.hooked ? (this.taut == 1.0F ? 0.55F + 0.45F * Math.min(1.0F, this.work) : 0.2F) : 0.35F)
            : 0.0F;
         this.stretchOld = this.stretch;
         this.squishOld = this.squish;
         if (this.active && this.hit && this.outOld < 1.0F && this.out >= 1.0F) {
            this.landing = 0.5F;
         }

         this.stretch = this.stretch + (pull - this.stretch) * 0.5F;
         this.squish = this.squish + (this.landing - this.squish) * 0.5F;
         this.landing *= 0.6F;
         this.spinOld = this.spin;
         if (!this.active || !(this.out < 1.0F) && !(this.work > 0.85F)) {
            if (!this.active && this.out > 0.0F) {
               this.spin += 22.5F;
            } else {
               this.spin = this.spin + Math.clamp(Math.round(this.spin / 45.0F) * 45 - this.spin, -11.25F, 11.25F);
            }
         } else {
            this.spin -= 22.5F;
         }
      }
   }
}
