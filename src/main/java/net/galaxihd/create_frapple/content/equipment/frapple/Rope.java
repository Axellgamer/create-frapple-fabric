package net.galaxihd.create_frapple.content.equipment.frapple;

import java.util.ArrayList;
import java.util.List;
import net.galaxihd.create_frapple.compat.sable.Ships;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.HitResult.Type;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

final class Rope {
   private static final double OFF = 0.05;
   static boolean wraps = true;
   final List<Vec3> points = new ArrayList<>();
   private final List<Rope.Edge> edges = new ArrayList<>();
   private Vec3 last = Vec3.ZERO;

   Rope() {
   }

   void start(Vec3 hook, Vec3 holder) {
      this.points.clear();
      this.edges.clear();
      this.points.add(hook);
      this.edges.add(null);
      this.last = holder;
   }

   Vec3 pivot() {
      return this.points.get(this.points.size() - 1);
   }

   Vec3 lie(int i) {
      return i < this.edges.size() && this.edges.get(i) != null ? this.edges.get(i).along() : null;
   }

   double wrapped() {
      double d = 0.0;

      for (int i = 1; i < this.points.size(); i++) {
         d += this.points.get(i - 1).distanceTo(this.points.get(i));
      }

      return d;
   }

   void bend(Vec3 at) {
      this.points.add(at);
      this.edges.add(null);
   }

   void pop() {
      if (this.points.size() > 1) {
         this.cut(this.points.size() - 1);
      }
   }

   private void cut(int from) {
      while (this.points.size() > from) {
         this.points.remove(this.points.size() - 1);
         this.edges.remove(this.edges.size() - 1);
      }
   }

   void update(Player player, Vec3 holder) {
      Level level = player.level();

      for (int i = 1; i < this.points.size(); i++) {
         if (!inside(level, new AABB(this.points.get(i), this.points.get(i)).inflate(0.12))) {
            this.cut(i);
            break;
         }
      }

      this.slide(holder);

      while (this.points.size() > 1) {
         Vec3 before = this.points.get(this.points.size() - 2);
         Vec3 corner = this.pivot();
         Rope.Edge edge = this.edges.get(this.edges.size() - 1);
         Vec3 turn = turn(before, corner, holder);
         if (turn.dot(edge.turn) > 0.0 || blocked(player, holder, before) != null) {
            break;
         }

         this.pop();
      }

      for (int ix = 0; wraps && ix < 3 && this.points.size() < 24; ix++) {
         Vec3 pivot = this.pivot();
         BlockHitResult hit = blocked(player, holder, pivot);
         if (hit == null || !this.wrap(level, hit.getBlockPos(), pivot, holder)) {
            break;
         }
      }

      this.last = holder;
   }

   private void slide(Vec3 holder) {
      for (int pass = 0; pass < 3; pass++) {
         for (int i = 1; i < this.points.size(); i++) {
            Rope.Edge edge = this.edges.get(i);
            Vec3 next = i + 1 < this.points.size() ? this.points.get(i + 1) : holder;
            this.points.set(i, tightest(edge.a, edge.b, this.points.get(i - 1), next, this.points.get(i)));
         }
      }
   }

   static Vec3 tightest(Vec3 a, Vec3 b, Vec3 p, Vec3 n, Vec3 otherwise) {
      Vec3 line = b.subtract(a);
      double size = line.length();
      Vec3 along = line.scale(1.0 / size);
      double s1 = p.subtract(a).dot(along);
      double s2 = n.subtract(a).dot(along);
      double h1 = p.subtract(a.add(along.scale(s1))).length();
      double h2 = n.subtract(a.add(along.scale(s2))).length();
      return h1 + h2 < 1.0E-5 ? otherwise : a.add(along.scale(Math.clamp((s1 * h2 + s2 * h1) / (h1 + h2), 0.0, size)));
   }

   private static Vec3 turn(Vec3 before, Vec3 corner, Vec3 after) {
      return corner.subtract(before).cross(after.subtract(corner));
   }

   static VoxelShape shape(BlockGetter level, BlockPos pos) {
      BlockState state = level.getBlockState(pos);
      return state.getCollisionShape(level, pos).isEmpty() ? Shapes.empty() : state.getShape(level, pos);
   }

   static boolean inside(Level level, AABB box) {
      for (BlockPos pos : BlockPos.betweenClosed(BlockPos.containing(box.minX, box.minY, box.minZ), BlockPos.containing(box.maxX, box.maxY, box.maxZ))) {
         for (AABB part : shape(level, pos).toAabbs()) {
            if (part.move(pos).intersects(box)) {
               return true;
            }
         }
      }

      return false;
   }

   static BlockHitResult clip(Level level, Vec3 from, Vec3 to) {
      return (BlockHitResult)BlockGetter.traverseBlocks(from, to, level, (getter, pos) -> shape(getter, pos).clip(from, to, pos), getter -> null);
   }

   private static BlockHitResult blocked(Player player, Vec3 from, Vec3 to) {
      BlockHitResult hit = clip(player.level(), from, to);
      return hit != null && hit.getType() == Type.BLOCK && !Ships.on(player.level(), hit.getLocation()) && hit.getLocation().distanceTo(to) > 0.1 ? hit : null;
   }

   private boolean wrap(Level level, BlockPos pos, Vec3 pivot, Vec3 holder) {
      Rope.Edge found = null;
      Vec3 best = null;
      double bestScore = Double.MAX_VALUE;

      for (AABB part : shape(level, pos).toAabbs()) {
         AABB box = part.move(pos).inflate(0.05);
         double[] x = new double[]{box.minX, box.maxX};
         double[] y = new double[]{box.minY, box.maxY};
         double[] z = new double[]{box.minZ, box.maxZ};

         for (int axis = 0; axis < 3; axis++) {
            for (int i = 0; i < 4; i++) {
               int u = i & 1;
               int v = i >> 1;
               Vec3 a = axis == 0 ? new Vec3(x[0], y[u], z[v]) : (axis == 1 ? new Vec3(x[u], y[0], z[v]) : new Vec3(x[u], y[v], z[0]));
               Vec3 b = axis == 0 ? new Vec3(x[1], y[u], z[v]) : (axis == 1 ? new Vec3(x[u], y[1], z[v]) : new Vec3(x[u], y[v], z[1]));
               Vec3 c = tightest(a, b, pivot, holder, a.add(b).scale(0.5));
               if (!(c.distanceTo(pivot) < 0.15) && !inside(level, new AABB(c, c).inflate(0.01))) {
                  double score = distance(c, pivot, this.last) * 4.0 + c.distanceTo(pivot) + c.distanceTo(holder);
                  BlockHitResult seen = score < bestScore ? clip(level, pivot, c) : null;
                  if (!(score >= bestScore) && (seen == null || !(seen.getLocation().distanceTo(c) > 0.1))) {
                     bestScore = score;
                     best = c;
                     found = new Rope.Edge(a, b, turn(pivot, c, holder));
                  }
               }
            }
         }
      }

      if (best == null) {
         return false;
      } else {
         this.points.add(best);
         this.edges.add(found);
         return true;
      }
   }

   private static double distance(Vec3 p, Vec3 a, Vec3 b) {
      Vec3 ab = b.subtract(a);
      double t = ab.lengthSqr() < 1.0E-6 ? 0.0 : Math.clamp(p.subtract(a).dot(ab) / ab.lengthSqr(), 0.0, 1.0);
      return p.distanceTo(a.add(ab.scale(t)));
   }

   private record Edge(Vec3 a, Vec3 b, Vec3 turn) {
      Vec3 along() {
         return this.b.subtract(this.a).normalize();
      }
   }
}
