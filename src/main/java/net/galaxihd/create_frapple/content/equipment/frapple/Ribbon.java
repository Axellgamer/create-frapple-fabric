package net.galaxihd.create_frapple.content.equipment.frapple;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.world.phys.Vec3;

final class Ribbon {
   Ribbon() {
   }

   static List<Rib> of(List<Node> nodes, Vec3 hint) {
      int i;
      Vec3 flat;
      List<Node> line = new ArrayList<>();

      for (int j = 0; j < nodes.size(); j++) {
         Node last;
         Node n = nodes.get(j);
         Node node = last = line.isEmpty() ? null : line.get(line.size() - 1);
         if (last == null || last.at.distanceToSqr(n.at) > 1.0E-4) {
            line.add(n);
            continue;
         }

         if (j == nodes.size() - 1) {
            line.set(line.size() - 1, new Node(n.at, last.lie));
            continue;
         }

         if (n.lie == null) {
            continue;
         }

         line.set(line.size() - 1, n);
      }

      int count = line.size();
      if (count < 2) {
         return List.of();
      } else {
         Vec3 whole = line.get(count - 1).at.subtract(line.get(0).at);
         if (whole.lengthSqr() < 1.0E-4) {
            whole = line.get(1).at.subtract(line.get(0).at);
         }

         whole = whole.normalize();
         Vec3 vec3 = flat = hint == null ? null : square(hint, whole);
         if (flat == null) {
            flat = whole.cross(new Vec3(0.0, 1.0, 0.0));
            Vec3 vec32 = flat = flat.lengthSqr() < 1.0E-4 ? square(new Vec3(1.0, 0.0, 0.0), whole) : flat.normalize();
            if (flat == null) {
               flat = square(new Vec3(0.0, 0.0, 1.0), whole);
            }

            if (hint != null && flat.dot(hint) < 0.0) {
               flat = flat.scale(-1.0);
            }
         }

         Vec3[] dir = new Vec3[count];
         Vec3[] side = new Vec3[count];

         for (int i2 = 0; i2 < count; i2++) {
            Vec3 on;
            Vec3 in = i2 > 0 ? line.get(i2).at.subtract(line.get(i2 - 1).at).normalize() : Vec3.ZERO;
            Vec3 both = in.add(on = i2 + 1 < count ? line.get(i2 + 1).at.subtract(line.get(i2).at).normalize() : Vec3.ZERO);
            dir[i2] = both.lengthSqr() < 1.0E-4 ? (i2 > 0 ? in : on) : both.normalize();
         }

         Vec3 previous = flat;

         for (int i3 = 0; i3 < count; i3++) {
            Vec3 s;
            Vec3 lie;
            Vec3 vec33 = lie = line.get(i3).lie == null ? Vec3.ZERO : line.get(i3).lie.normalize();
            if (!(Math.abs(lie.dot(dir[i3])) > 0.85) && (s = square(lie, dir[i3])) != null) {
               Vec3 ref = square(previous, dir[i3]);
               side[i3] = s.dot(ref == null ? previous : ref) < 0.0 ? s.scale(-1.0) : s;
               previous = side[i3];
            }
         }

         int behind = -1;

         for (i = 0; i < count; i++) {
            Vec3 want;
            int ahead;
            if (side[i] != null) {
               behind = i;
               continue;
            }

            for (ahead = i + 1; ahead < count && side[ahead] == null; ahead++) {
            }

            if (behind < 0 && ahead >= count) {
               want = flat;
            } else if (behind < 0) {
               want = side[ahead];
            } else if (ahead >= count) {
               want = side[behind];
            } else {
               double a = line.get(i).at.distanceTo(line.get(behind).at);
               double b = line.get(i).at.distanceTo(line.get(ahead).at);
               want = side[behind].lerp(side[ahead], a / Math.max(1.0E-6, a + b));
            }

            Vec3 s = square(want, dir[i]);
            if (s == null) {
               s = square(i > 0 ? side[i - 1] : flat, dir[i]);
            }

            if (s == null) {
               s = square(new Vec3(0.0, 1.0, 0.0), dir[i]);
            }

            if (s == null) {
               s = new Vec3(1.0, 0.0, 0.0);
            }

            if (i > 0 && side[i - 1] != null && s.dot(side[i - 1]) < 0.0) {
               s = s.scale(-1.0);
            }

            side[i] = s;
         }

         for (i = 1; i < count; i++) {
            double limit;
            Vec3 s;
            double angle;
            Vec3 ref = square(side[i - 1], dir[i]);
            if (ref == null) {
               ref = side[i - 1];
            }

            if ((angle = Math.acos(Math.clamp((s = side[i].dot(ref) < 0.0 ? side[i].scale(-1.0) : side[i]).dot(ref), -1.0, 1.0))) > (limit = 3.0
               * line.get(i).at.distanceTo(line.get(i - 1).at))) {
               Vec3 eased = square(ref.lerp(s, limit / angle), dir[i]);
               s = eased == null ? ref : eased;
            }

            side[i] = s;
         }

         List<Rib> ribs = new ArrayList<>();

         for (int i4 = 0; i4 < count - 1; i4++) {
            Vec3 a = line.get(i4).at;
            Vec3 b = line.get(i4 + 1).at;
            int cuts = Math.max(1, (int)Math.ceil(a.distanceTo(b) * 2.0));

            for (int k = 0; k < cuts; k++) {
               double t = (double)k / cuts;
               Vec3 leg = b.subtract(a).normalize();
               Vec3 s = square(side[i4].lerp(side[i4 + 1], t), leg);
               if (s == null) {
                  s = square(side[i4], leg);
               }

               ribs.add(new Rib(a.lerp(b, t), s == null ? side[i4] : s));
            }
         }

         ribs.add(new Rib(line.get(count - 1).at, side[count - 1]));
         return ribs;
      }
   }

   private static Vec3 square(Vec3 want, Vec3 dir) {
      Vec3 s = want.subtract(dir.scale(want.dot(dir)));
      return s.lengthSqr() < 0.02 ? null : s.normalize();
   }

   record Node(Vec3 at, Vec3 lie) {
   }

   record Rib(Vec3 at, Vec3 side) {
   }
}
