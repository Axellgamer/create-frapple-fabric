package net.galaxihd.create_frapple.compat.bnb;

import java.lang.reflect.Constructor;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import net.fabricmc.loader.api.FabricLoader;

public final class CogChains {
   private static final boolean LOADED = FabricLoader.getInstance().isModLoaded("bits_n_bobs");
   private static final String CHAIN = "com.kipti.bnb.content.kinetics.cogwheel_chain.";
   private static Method find;
   private static Method embark;
   private static Method disembark;
   private static Method isRiding;
   private static Method position;
   private static Constructor<?> attachment;
   private static Field current;
   private static boolean broken;

   public CogChains() {
   }

   private static boolean ready() {
      if (!LOADED || broken) {
         return false;
      } else if (find != null) {
         return true;
      } else {
         try {
            Class<?> helper = Class.forName("com.kipti.bnb.content.kinetics.cogwheel_chain.attachment.CogwheelChainAttachmentHelper");
            Class<?> spot = Class.forName("com.kipti.bnb.content.kinetics.cogwheel_chain.attachment.CogwheelChainAttachment");
            Class<?> riding = Class.forName("com.kipti.bnb.content.kinetics.cogwheel_chain.riding.CogwheelChainRidingHelper");
            find = helper.getMethod("findNearestAttachment", Level.class, Vec3.class, Vec3.class, double.class);
            attachment = spot.getConstructor(BlockPos.class, float.class);
            position = spot.getMethod("getCurrentPosition", Level.class);
            embark = riding.getMethod("embark", spot);
            disembark = riding.getMethod("disembark");
            isRiding = riding.getMethod("isRiding");
            current = riding.getDeclaredField("currentAttachment");
            current.setAccessible(true);
            return true;
         } catch (Throwable var3) {
            broken = true;
            return false;
         }
      }
   }

   public static CogChains.Spot find(Level level, Vec3 eye, Vec3 dir, double reach) {
      if (!ready()) {
         return null;
      } else {
         try {
            Object hit = find.invoke(null, level, eye, dir, reach);
            if (hit == null) {
               return null;
            } else {
               Vec3 at = (Vec3)position.invoke(hit, level);
               if (at != null && !at.equals(Vec3.ZERO) && Double.isFinite(at.lengthSqr())) {
                  Class<?> get = hit.getClass();
                  return new CogChains.Spot((BlockPos)get.getMethod("getControllerPos").invoke(hit), (Float)get.getMethod("getDist").invoke(hit), at);
               } else {
                  return null;
               }
            }
         } catch (Throwable var8) {
            return null;
         }
      }
   }

   public static boolean embark(CogChains.Spot spot) {
      if (!ready()) {
         return false;
      } else {
         try {
            embark.invoke(null, attachment.newInstance(spot.controller(), spot.dist()));
            return true;
         } catch (Throwable var2) {
            return false;
         }
      }
   }

   public static boolean riding() {
      if (!ready()) {
         return false;
      } else {
         try {
            return (Boolean)isRiding.invoke(null);
         } catch (Throwable var1) {
            return false;
         }
      }
   }

   public static Vec3 hook(Level level) {
      if (!riding()) {
         return null;
      } else {
         try {
            Object on = current.get(null);
            Vec3 at = on == null ? null : (Vec3)position.invoke(on, level);
            return at != null && !at.equals(Vec3.ZERO) && Double.isFinite(at.lengthSqr()) ? at : null;
         } catch (Throwable var3) {
            return null;
         }
      }
   }

   public static void disembark() {
      if (riding()) {
         try {
            disembark.invoke(null);
         } catch (Throwable var1) {
         }
      }
   }

   public record Spot(BlockPos controller, float dist, Vec3 at) {
   }
}
