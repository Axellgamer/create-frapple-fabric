package net.galaxihd.create_frapple.compat.simulated;

import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.ConcurrentModificationException;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import net.fabricmc.loader.api.FabricLoader;
import org.joml.Vector3d;

public final class Ziplines {
   private static final boolean LOADED = FabricLoader.getInstance().isModLoaded("simulated");
   private static final String ROPE = "dev.simulated_team.simulated.content.blocks.rope.strand.client.";
   private static boolean broken;
   private static final Map<String, Method> METHODS = new HashMap<>();

   public Ziplines() {
   }

   public static List<Ziplines.Strand> strands(Level level, float partial) {
      List<Ziplines.Strand> out = new ArrayList<>();
      if (LOADED && !broken) {
         try {
            Class<?> manager = Class.forName("dev.simulated_team.simulated.content.blocks.rope.strand.client.ClientLevelRopeManager");
            Object ropes = manager.getMethod("getOrCreate", Level.class).invoke(null, level);

            for (Object strand : (Iterable)manager.getMethod("getAllStrands").invoke(ropes)) {
               add(out, strand, partial);
            }

            return out;
         } catch (Throwable var7) {
            broken = !(var7 instanceof InvocationTargetException) && !(var7 instanceof ConcurrentModificationException);
            return out;
         }
      } else {
         return out;
      }
   }

   private static Method method(Object on, String name, Class<?>... takes) throws ReflectiveOperationException {
      String key = on.getClass().getName() + name;
      Method found = METHODS.get(key);
      if (found == null) {
         METHODS.put(key, found = on.getClass().getMethod(name, takes));
      }

      return found;
   }

   private static void add(List<Ziplines.Strand> out, Object strand, float partial) throws ReflectiveOperationException {
      List<Vec3> points = new ArrayList<>();

      for (Object point : (List)method(strand, "getPoints").invoke(strand)) {
         Vector3d at = (Vector3d)method(point, "renderPos", float.class, Vector3d.class).invoke(point, partial, new Vector3d());
         if (!Double.isFinite(at.x + at.y + at.z)) {
            return;
         }

         points.add(new Vec3(at.x, at.y, at.z));
      }

      if (points.size() > 1) {
         out.add(new Ziplines.Strand((UUID)method(strand, "getUuid").invoke(strand), points));
      }
   }

   private static Object manager(String field) {
      if (LOADED && !broken) {
         try {
            return Class.forName("dev.simulated_team.simulated.content.blocks.rope.strand.client.ZiplineClientManager").getField(field).get(null);
         } catch (Throwable var2) {
            return null;
         }
      } else {
         return null;
      }
   }

   public static UUID riding() {
      return (UUID)manager("ridingRope");
   }

   public static UUID hovering() {
      return (UUID)manager("hoveringRope");
   }

   public static void disembark() {
      if (riding() != null) {
         try {
            Class.forName("dev.simulated_team.simulated.content.blocks.rope.strand.client.ZiplineClientManager").getMethod("disembark").invoke(null);
         } catch (Throwable var1) {
         }
      }
   }

   public static boolean embark(Player player, UUID rope) {
      if (LOADED && !broken) {
         try {
            Class<?> zipline = Class.forName("dev.simulated_team.simulated.content.blocks.rope.strand.client.ZiplineClientManager");
            Class<?> manager = Class.forName("dev.simulated_team.simulated.content.blocks.rope.strand.client.ClientLevelRopeManager");
            Object ropes = manager.getMethod("getOrCreate", Level.class).invoke(null, player.level());
            Object strand = manager.getMethod("getStrand", UUID.class).invoke(ropes, rope);
            if (strand == null) {
               return false;
            } else {
               Object query = zipline.getMethod("getClosestPointOnStrand", strand.getClass(), Player.class).invoke(null, strand, player);

               for (Method method : zipline.getMethods()) {
                  if (method.getName().equals("canStartRidingSteepness") && !(Boolean)method.invoke(null, query, player)) {
                     return false;
                  }
               }

               zipline.getMethod("embark", UUID.class).invoke(null, rope);
               return true;
            }
         } catch (Throwable var11) {
            return false;
         }
      } else {
         return false;
      }
   }

   public record Strand(UUID id, List<Vec3> points) {
      public Vec3 nearest(Vec3 to) {
         Vec3 best = this.points.get(0);

         for (int i = 1; i < this.points.size(); i++) {
            Vec3 a = this.points.get(i - 1);
            Vec3 along = this.points.get(i).subtract(a);
            double part = Math.clamp(to.subtract(a).dot(along) / Math.max(1.0E-6, along.lengthSqr()), 0.0, 1.0);
            Vec3 at = a.add(along.scale(part));
            if (at.distanceToSqr(to) < best.distanceToSqr(to)) {
               best = at;
            }
         }

         return best;
      }

      public double length() {
         double total = 0.0;

         for (int i = 1; i < this.points.size(); i++) {
            total += this.points.get(i).distanceTo(this.points.get(i - 1));
         }

         return total;
      }

      public double along(Vec3 to) {
         double best = Double.MAX_VALUE;
         double at = 0.0;
         double gone = 0.0;

         for (int i = 1; i < this.points.size(); i++) {
            Vec3 a = this.points.get(i - 1);
            Vec3 step = this.points.get(i).subtract(a);
            double part = Math.clamp(to.subtract(a).dot(step) / Math.max(1.0E-6, step.lengthSqr()), 0.0, 1.0);
            double off = a.add(step.scale(part)).distanceToSqr(to);
            if (off < best) {
               best = off;
               at = gone + part * step.length();
            }

            gone += step.length();
         }

         return at;
      }

      public Vec3 at(double along) {
         for (int i = 1; i < this.points.size(); i++) {
            Vec3 a = this.points.get(i - 1);
            Vec3 step = this.points.get(i).subtract(a);
            if (along <= step.length()) {
               return a.add(step.scale(along / Math.max(1.0E-6, step.length())));
            }

            along -= step.length();
         }

         return this.points.getLast();
      }

      public Vec3 slope(double along) {
         for (int i = 1; i < this.points.size(); i++) {
            Vec3 step = this.points.get(i).subtract(this.points.get(i - 1));
            if (along <= step.length() || i == this.points.size() - 1) {
               return step.normalize();
            }

            along -= step.length();
         }

         return Vec3.ZERO;
      }
   }
}
