package net.galaxihd.create_frapple.content.equipment.frapple;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.Mth;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.VoxelShape;

final class Drape {
   private static final double CLEAR = 0.0625;
   private static final double STEP = 0.2;
   private static final double TALLEST = 1.2;
   private static final double ENDS = 0.4;
   private static final double GRID = 0.25;

   Drape() {
   }

   static List<Ribbon.Node> lay(Level level, List<Ribbon.Node> line, Drape.Ease ease) {
      if (line.size() < 2) {
         return line;
      } else {
         double tail = 0.0;

         for (int i = 1; i < line.size(); i++) {
            tail += line.get(i).at().distanceTo(line.get(i - 1).at());
         }

         List<Ribbon.Node> out = new ArrayList<>(List.of(line.get(0)));
         int from = 0;

         for (int i = 1; i < line.size(); i++) {
            if (line.get(i).lie() != null || i == line.size() - 1) {
               List<Ribbon.Node> run = line.subList(from, i + 1);

               for (int k = 1; k < run.size(); k++) {
                  tail -= run.get(k).at().distanceTo(run.get(k - 1).at());
               }

               run(level, run, Math.max(0.0, tail), ease, out);
               from = i;
            }
         }

         return out;
      }
   }

   private static void run(Level level, List<Ribbon.Node> run, double tail, Drape.Ease ease, List<Ribbon.Node> out) {
      int count = run.size();
      Vec3 first = run.get(0).at();
      Vec3 last = run.get(count - 1).at();
      Vec3 chord = last.subtract(first);
      double[] along = new double[count];
      boolean taut = true;

      for (int i = 1; i < count; i++) {
         Vec3 at = run.get(i).at();
         along[i] = along[i - 1] + at.distanceTo(run.get(i - 1).at());
         double part = Math.clamp(at.subtract(first).dot(chord) / Math.max(1.0E-6, chord.lengthSqr()), 0.0, 1.0);
         taut &= at.distanceTo(first.add(chord.scale(part))) < 0.05;
      }

      double total = along[count - 1];
      List<double[]> tops = new ArrayList<>();

      for (int i = 1; i < count; i++) {
         cubes(level, run.get(i - 1).at(), run.get(i).at(), along[i - 1], total, tops);
      }

      List<Drape.Point> points = new ArrayList<>();

      for (int i = 0; i < count; i++) {
         points.add(new Drape.Point(along[i], run.get(i).at().y));
      }

      for (double[] top : tops) {
         points.add(new Drape.Point(top[0], top[2]));
         points.add(new Drape.Point(top[1], top[2]));
      }

      for (int i = 0; i < points.size(); i++) {
         Drape.Point point = points.get(i);
         if (!(point.s < 0.4) && !(point.s > total - 0.4)) {
            double y = point.y;

            for (double[] top : tops) {
               if (point.s >= top[0] - 1.0E-6 && point.s <= top[1] + 1.0E-6) {
                  y = Math.max(y, top[2]);
               }
            }

            points.set(i, new Drape.Point(point.s, y));
         }
      }

      points.sort(Comparator.comparingDouble(Drape.Point::s).thenComparingDouble(Drape.Point::y));
      if (taut) {
         List<Drape.Point> hull = new ArrayList<>();

         for (Drape.Point point : points) {
            while (hull.size() > 1) {
               Drape.Point a = hull.get(hull.size() - 2);
               Drape.Point b = hull.get(hull.size() - 1);
               if ((b.s - a.s) * (point.y - a.y) - (b.y - a.y) * (point.s - a.s) < -1.0E-9) {
                  break;
               }

               hull.remove(hull.size() - 1);
            }

            hull.add(point);
         }

         points = hull;
      }

      int leg = 1;
      int next = 0;

      for (int ix = (int)Math.floor((tail + total) / 0.25); ix >= 0 && ix * 0.25 >= tail; ix--) {
         double s = total - (ix * 0.25 - tail);
         if (!(s < 0.05) && !(s > total - 0.05)) {
            while (leg < count - 1 && along[leg] < s) {
               leg++;
            }

            while (next < points.size() - 2 && points.get(next + 1).s < s) {
               next++;
            }

            Vec3 a = run.get(leg - 1).at();
            Vec3 at = a.lerp(run.get(leg).at(), Math.clamp((s - along[leg - 1]) / Math.max(1.0E-6, along[leg] - along[leg - 1]), 0.0, 1.0));
            Drape.Point from = points.get(next);
            Drape.Point to = points.get(next + 1);
            double y = Mth.lerp(Math.clamp((s - from.s) / Math.max(1.0E-6, to.s - from.s), 0.0, 1.0), from.y, to.y);
            out.add(new Ribbon.Node(at.add(0.0, ease.toward(ix, y - at.y), 0.0), null));
         }
      }

      out.add(run.get(count - 1));
   }

   private static void cubes(Level level, Vec3 a, Vec3 b, double base, double total, List<double[]> tops) {
      double length = a.distanceTo(b);
      Set<BlockPos> seen = new LinkedHashSet<>();
      int k = 0;

      for (int steps = (int)Math.ceil(length / 0.2); k <= steps; k++) {
         seen.add(BlockPos.containing(a.lerp(b, steps == 0 ? 0.0 : (double)k / steps)));
      }

      for (BlockPos pos : seen) {
         VoxelShape shape = Rope.shape(level, pos);
         if (!shape.isEmpty()) {
            for (AABB part : shape.toAabbs()) {
               AABB box = part.move(pos).inflate(0.0625);
               double[] x = slab(a.x, b.x, box.maxX * 0 + box.minX, box.maxX);
               double[] z = slab(a.z, b.z, box.minZ, box.maxZ);
               double in = Math.max(0.0, Math.max(x[0], z[0]));
               double exit = Math.min(1.0, Math.min(x[1], z[1]));
               if (!(in > exit)) {
                  double low = Math.min(Mth.lerp(in, a.y, b.y), Mth.lerp(exit, a.y, b.y));
                  double high = Math.max(Mth.lerp(in, a.y, b.y), Mth.lerp(exit, a.y, b.y));
                  if (!(high <= box.minY) && !(low >= box.maxY) && !(box.maxY - low > 1.2)) {
                     Vec3 middle = a.lerp(b, (in + exit) / 2.0);
                     if (!solid(level, new Vec3(middle.x, box.maxY + 0.01, middle.z))) {
                        double s0 = base + in * length;
                        double s1 = base + exit * length;
                        if (!(s1 < 0.4) && !(s0 > total - 0.4)) {
                           double from = Math.max(0.4, s0);
                           double to = Math.min(total - 0.4, s1);
                           if (from < to) {
                              tops.add(new double[]{from, to, box.maxY});
                           }
                        }
                     }
                  }
               }
            }
         }
      }
   }

   private static double[] slab(double from, double to, double min, double max) {
      if (!(Math.abs(to - from) < 1.0E-9)) {
         double a = (min - from) / (to - from);
         double b = (max - from) / (to - from);
         return new double[]{Math.min(a, b), Math.max(a, b)};
      } else {
         return !(from < min) && !(from > max) ? new double[]{0.0, 1.0} : new double[]{1.0, 0.0};
      }
   }

   static Vec3 face(Level level, Vec3 at, Vec3 along) {
      Vec3 best = null;
      double score = 0.0;

      for (Direction d : Direction.values()) {
         Vec3 n = Vec3.atLowerCornerOf(d.getStep());
         double toward = -n.dot(along);
         if (toward > score && solid(level, at.subtract(n.scale(0.03))) && !solid(level, at.add(n.scale(0.03)))) {
            score = toward;
            best = n;
         }
      }

      return best != null ? best : Vec3.atLowerCornerOf(Direction.getNearest(new net.minecraft.core.Vec3i((int)Math.round(-along.x), (int)Math.round(-along.y), (int)Math.round(-along.z)), null).getStep());
   }

   private static boolean solid(Level level, Vec3 at) {
      return Rope.inside(level, new AABB(at, at).inflate(0.005));
   }

   static final class Ease {
      private final float[] lift = new float[1024];
      private final long[] seen = new long[1024];

      Ease() {
      }

      void reset() {
         Arrays.fill(this.seen, 0L);
      }

      private double toward(int i, double target) {
         long now = System.nanoTime();
         if (i < this.lift.length && now - this.seen[Math.min(i, this.lift.length - 1)] <= 100000000L) {
            double rate = target > this.lift[i] ? 22.0 : 10.0;
            this.lift[i] = this.lift[i] + (float)((target - this.lift[i]) * (1.0 - Math.exp(-rate * (now - this.seen[i]) * 1.0E-9)));
         } else {
            if (i >= this.lift.length) {
               return target;
            }

            this.lift[i] = (float)target;
         }

         this.seen[i] = now;
         return this.lift[i];
      }
   }

   private record Point(double s, double y) {
   }
}
