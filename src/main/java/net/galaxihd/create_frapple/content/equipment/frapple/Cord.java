package net.galaxihd.create_frapple.content.equipment.frapple;

import net.minecraft.world.phys.Vec3;

final class Cord {
   private static final int N = 14;
   private static final double DEEPEST = 0.8;
   private float depth;
   private float before;
   private float push;
   private Vec3 lean = Vec3.ZERO;
   private Vec3 leanBefore = Vec3.ZERO;
   private long stepped = -100L;

   Cord() {
   }

   void reset() {
      this.depth = this.before = this.push = 0.0F;
      this.lean = this.leanBefore = Vec3.ZERO;
   }

   void flick(double strength) {
      this.push += (float)strength;
   }

   Vec3[] draw(Vec3 from, Vec3 to, double spare, Vec3 moving, long tick, float partial) {
      double span = from.distanceTo(to);
      if (!Double.isFinite(span) || !Double.isFinite(moving.lengthSqr())) {
         span = 0.0;
         moving = Vec3.ZERO;
      }

      float want = spare > 0.3 ? (float)Math.min(0.8, Math.sqrt(0.375 * span * (spare - 0.3))) : 0.0F;
      if (tick - this.stepped > 3L || this.stepped > tick) {
         this.reset();
         this.stepped = tick;
      }

      while (this.stepped < tick) {
         this.before = this.depth;
         this.push = this.push * 0.55F + (want - this.depth) * 0.2F;
         this.depth = this.depth + this.push;
         this.leanBefore = this.lean;
         Vec3 trail = moving.scale(-2.0);
         if (trail.lengthSqr() > 1.0) {
            trail = trail.normalize();
         }

         this.lean = this.lean.lerp(trail, 0.2);
         this.stepped++;
      }

      double sag = Math.max(0.0F, this.before + (this.depth - this.before) * partial);
      Vec3 aside = this.leanBefore.lerp(this.lean, partial).scale(Math.clamp(sag / 0.8, 0.0, 1.0));
      Vec3[] out = new Vec3[14];

      for (int i = 0; i < 14; i++) {
         double t = i / 13.0;
         out[i] = from.lerp(to, t).add(aside.scale(4.0 * t * (1.0 - t))).add(0.0, -sag * 4.0 * t * (1.0 - t), 0.0);
      }

      return out;
   }
}
