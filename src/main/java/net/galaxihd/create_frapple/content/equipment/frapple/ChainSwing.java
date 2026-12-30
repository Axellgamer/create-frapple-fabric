package net.galaxihd.create_frapple.content.equipment.frapple;

import net.galaxihd.create_frapple.infrastructure.config.AllConfigs;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.phys.Vec3;

public final class ChainSwing {
   private static final double GRAVITY = 0.08;
   private static final double DRAG = 0.985;
   private static final double PUMP = 0.012;
   private static final double REEL = 0.5;
   private static final double CEILING = 0.8;
   private static final double MOST = 72.0;
   private static final double SPIN = 0.045;
   private static final double SMOOTH = 0.25;
   private static final double RAMP = 0.04;
   private static final double SETTLE = 0.95;
   private static final double TWIST = 1.0;
   private static final ChainSwing.Line LINE = new ChainSwing.Line();
   private static Vec3 last;
   private static Vec3 velocity = Vec3.ZERO;
   private static int swungAt = -100;

   public ChainSwing() {
   }

   public static void move(LocalPlayer p, Vec3 wanted) {
      hangFrom(p, hang(p).add(wanted.subtract(p.getDeltaMovement().scale(0.75)).scale(4.0)));
   }

   static void hangFrom(LocalPlayer p, Vec3 target) {
      Vec3 hang = hang(p);
      Vec3 moved = LINE.anchor == null ? p.getDeltaMovement() : hang.subtract(last);
      last = hang;
      swungAt = p.tickCount;
      Vec3 look = p.getLookAngle().multiply(1.0, 0.0, 1.0).normalize();
      net.minecraft.world.phys.Vec2 mv = p.input.getMoveVector();
      Vec3 pump = look.scale(mv.y).add(look.yRot((float) (Math.PI / 2)).scale(mv.x));
      velocity = LINE.step(
         hang, moved, target, pump, ((Integer)AllConfigs.server().chainSway.get()).intValue() / 100.0, AllConfigs.server().hangLength.getF() - 0.5
      );
      p.setDeltaMovement(velocity);
   }

   static Vec3 flung(LocalPlayer p) {
      return p.tickCount - swungAt <= 2 ? velocity : p.getDeltaMovement();
   }

   public static boolean on() {
      return LINE.anchor != null;
   }

   static Vec3 anchor(float partial) {
      return LINE.anchor == null ? null : LINE.old.lerp(LINE.anchor, partial);
   }

   static void reset() {
      ChainSwing.Line var10000 = LINE;
      ChainSwing.Line var10001 = LINE;
      ChainSwing.Line var10002 = LINE;
      last = null;
      var10000.anchor = var10001.old = var10002.older = null;
      LINE.turning = LINE.carried = Vec3.ZERO;
      LINE.lean = 0.0;
      swungAt = -100;
      velocity = Vec3.ZERO;
   }

   private static Vec3 hang(LocalPlayer p) {
      return p.position().add(0.0, p.getBoundingBox().getYsize() + 0.5 * p.getScale(), 0.0);
   }

   static final class Line {
      Vec3 anchor;
      Vec3 old;
      Vec3 older;
      Vec3 turning = Vec3.ZERO;
      Vec3 carried = Vec3.ZERO;
      double lean;

      Line() {
      }

      Vec3 step(Vec3 hang, Vec3 moved, Vec3 target, Vec3 pump, double sway, double tongue) {
         if (this.anchor == null) {
            this.anchor = this.old = target;
         }

         this.older = this.old;
         this.old = this.anchor;
         this.anchor = target;
         Vec3 was = this.old.subtract(this.older).multiply(1.0, 0.0, 1.0);
         Vec3 now = target.subtract(this.old).multiply(1.0, 0.0, 1.0);
         double twist = was.lengthSqr() > 1.0E-8 && now.lengthSqr() > 1.0E-8 ? Math.atan2(was.x * now.z - was.z * now.x, was.x * now.x + was.z * now.z) : 0.0;
         twist = Math.clamp(twist, -1.0, 1.0);
         Vec3 swing = moved.subtract(this.carried).yRot((float)(-twist)).scale(0.95);
         Vec3 base = target.add(hang.subtract(this.old).yRot((float)(-twist)));
         this.carried = base.subtract(hang);
         Vec3 next = base.add(swing.scale(0.985)).add(pump.scale(0.012)).add(0.0, -0.08, 0.0);
         Vec3 turn = target.subtract(this.old.scale(2.0)).add(this.older).multiply(1.0, 0.0, 1.0);
         if (now.lengthSqr() > 1.0E-8) {
            turn = turn.subtract(now.scale(turn.dot(now) / now.lengthSqr()));
         }

         this.turning = this.turning.yRot((float)(-twist)).lerp(turn, 0.25);
         double speed = now.length();
         double bend = this.turning.length();
         double want = speed > 1.0E-4 ? Math.toRadians(72.0) * (1.0 - Math.exp(-bend / speed * sway / 0.045)) : 0.0;
         this.lean = this.lean + (want - this.lean) * 0.04;
         if (bend > 1.0E-6) {
            next = next.subtract(this.turning.scale(0.08 * Math.tan(this.lean) / bend));
         }

         Vec3 off = next.subtract(this.anchor);
         if (off.length() > tongue) {
            next = this.anchor.add(off.normalize().scale(Math.max(tongue, off.length() - 0.5)));
         }

         if (next.y > this.anchor.y + 0.8) {
            next = new Vec3(next.x, this.anchor.y + 0.8, next.z);
         }

         return next.subtract(hang);
      }
   }
}
