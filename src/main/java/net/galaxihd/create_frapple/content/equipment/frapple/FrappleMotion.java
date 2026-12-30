package net.galaxihd.create_frapple.content.equipment.frapple;

import java.util.HashMap;
import java.util.Map;
import net.galaxihd.create_frapple.AllItems;
import net.minecraft.client.Minecraft;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.phys.Vec3;
import org.joml.Quaternionf;

public final class FrappleMotion {
   final FrappleMotion.Value x = new FrappleMotion.Value();
   final FrappleMotion.Value y = new FrappleMotion.Value();
   final FrappleMotion.Value z = new FrappleMotion.Value();
   final FrappleMotion.Value air = new FrappleMotion.Value();
   final FrappleMotion.Value dual = new FrappleMotion.Value();
   final FrappleMotion.Arm[] arms = new FrappleMotion.Arm[]{new FrappleMotion.Arm(), new FrappleMotion.Arm()};
   final FrappleMotion.Spring legs = new FrappleMotion.Spring();
   final FrappleMotion.Spring armBack = new FrappleMotion.Spring();
   final FrappleMotion.Spring armOut = new FrappleMotion.Spring();
   final FrappleMotion.Spring leanX = new FrappleMotion.Spring();
   final FrappleMotion.Spring leanZ = new FrappleMotion.Spring();
   private Vec3 before = Vec3.ZERO;
   private static final Map<Integer, FrappleMotion> ALL = new HashMap<>();

   FrappleMotion() {
   }

   Vec3 speed(float partial) {
      return new Vec3(this.x.at(partial), this.y.at(partial), this.z.at(partial));
   }

   static FrappleMotion of(Player p) {
      return ALL.computeIfAbsent(p.getId(), id -> new FrappleMotion());
   }

   public static void tick() {
      Minecraft mc = Minecraft.getInstance();
      if (mc.level == null) {
         ALL.clear();
      } else if (!mc.isPaused()) {
         ALL.keySet().removeIf(id -> mc.level.getEntity(id) == null);
         mc.level.players().forEach(p -> of(p).step(p));
      }
   }

   private void step(Player p) {
      Vec3 moved = new Vec3(p.getX() - p.xo, p.getY() - p.yo, p.getZ() - p.zo);
      this.x.toward((float)moved.x, 0.4F);
      this.y.toward((float)moved.y, 0.4F);
      this.z.toward((float)moved.z, 0.4F);
      boolean tongues = false;

      for (int hand = 0; hand < 2; hand++) {
         FrappleClientHandler.State s = FrappleClientHandler.of(p.getId(), hand == 1);
         FrappleMotion.Arm arm = this.arms[hand];
         boolean out = s != null && (s.active || s.out > 0.0F);
         tongues |= out;
         arm.aimOld = arm.aim;
         boolean worn = p.getItemInHand(hand == 1 ? InteractionHand.OFF_HAND : InteractionHand.MAIN_HAND).is(AllItems.FRAPPLE) && !p.isSleeping();
         arm.worn.toward(worn ? 1.0F : 0.0F, 0.3F);
         arm.weight.toward(out ? 1.0F : 0.0F, out ? 0.45F : 0.25F);
         arm.hum.toward(s != null && s.hooked && !p.isShiftKeyDown() ? 1.0F : 0.0F, 0.3F);
         arm.reach.toward(s != null && s.active ? (1.0F - s.out) * 0.045F - s.out * 0.015F : 0.0F, 0.3F);
         if (!out) {
            arm.pitch.rest();
            arm.yaw.rest();
         } else {
            Vec3 d = s.anchor.subtract(p.getEyePosition().add(0.0, -0.25, 0.0)).normalize();
            boolean fresh = arm.weight.old < 0.05F;
            arm.aim = fresh ? d : arm.aim.lerp(d, 0.45).normalize();
            if (fresh) {
               arm.aimOld = arm.aim;
            }

            float relative = Mth.wrapDegrees((float)(Math.atan2(-arm.aim.x, arm.aim.z) * 180.0F / (float)Math.PI) - p.yBodyRot) * (float) (Math.PI / 180.0);
            if (Math.abs(relative) > 2.2F && relative * arm.yaw.now < 0.0F) {
               relative = -relative;
            }

            arm.yaw.toward(Mth.clamp(relative, -1.6F, 1.6F), fresh ? 1.0F : 0.5F);
            arm.pitch.toward((float)(-Math.asin(Mth.clamp(arm.aim.y, -1.0, 1.0))), fresh ? 1.0F : 0.5F);
         }
      }

      boolean flying = (tongues || p.isLocalPlayer() && FrappleClientHandler.busy())
         && !p.onGround()
         && !p.isPassenger()
         && !p.isFallFlying()
         && !p.isSwimming()
         && !p.getAbilities().flying;
      this.air.toward(flying ? (float)Math.clamp((moved.length() - 0.1) * 1.6, 0.0, 1.0) : 0.0F, flying ? 0.25F : 0.18F);
      this.dual.toward(flying && this.arms[0].weight.now > 0.5F && this.arms[1].weight.now > 0.5F ? 1.0F : 0.0F, 0.2F);
      this.flow(p, flying);
   }

   private void flow(Player p, boolean flying) {
      Vec3 v = new Vec3(this.x.now, this.y.now, this.z.now);
      Vec3 push = flying ? v.subtract(this.before) : Vec3.ZERO;
      this.before = v;
      double yaw = p.yBodyRot * (float) (Math.PI / 180.0);
      float forward = (float)(-Math.sin(yaw) * v.x + Math.cos(yaw) * v.z);
      float rise = (float)Math.max(0.0, v.y);
      float drop = (float)Math.max(0.0, -v.y);
      float on = flying ? 1.0F : 0.0F;
      this.legs.toward(on * Mth.clamp(forward * 0.8F - rise * 0.8F, -1.0F, 1.0F));
      this.armBack.toward(on * Mth.clamp(forward * 0.75F - drop * 0.9F, -1.3F, 1.1F));
      this.armOut.toward(on * Mth.clamp(0.2F + (float)v.length() * 0.2F + drop * 0.35F, 0.0F, 0.95F));
      double tipX = v.x * 0.32 + push.x * 1.4;
      double tipZ = v.z * 0.32 + push.z * 1.4;
      double dive = 1.0 + Math.min(0.6, drop * 0.5);
      double tip = Math.sqrt(tipX * tipX + tipZ * tipZ) * dive;
      double cap = tip > 0.65 ? 0.65 / tip : 1.0;
      this.leanX.toward(on * (float)(tipX * dive * cap));
      this.leanZ.toward(on * (float)(tipZ * dive * cap));
   }

   static final class Arm {
      final FrappleMotion.Value weight = new FrappleMotion.Value();
      final FrappleMotion.Value pitch = new FrappleMotion.Value();
      final FrappleMotion.Value yaw = new FrappleMotion.Value();
      final FrappleMotion.Value reach = new FrappleMotion.Value();
      final FrappleMotion.Value hum = new FrappleMotion.Value();
      final FrappleMotion.Value worn = new FrappleMotion.Value();
      Vec3 aim = Vec3.ZERO;
      Vec3 aimOld = Vec3.ZERO;
      private final Quaternionf shown = new Quaternionf();
      private long shownAt;

      Arm() {
      }

      Quaternionf glide(Quaternionf want) {
         long now = System.nanoTime();
         long gap = now - this.shownAt;
         this.shownAt = now;
         return gap > 100000000L ? this.shown.set(want) : this.shown.slerp(want, (float)(1.0 - Math.exp(-1.8E-8 * gap)));
      }

      Vec3 aim(float partial) {
         return this.aimOld.lerp(this.aim, partial);
      }
   }

   static final class Spring {
      private float old;
      private float now;
      private float push;

      Spring() {
      }

      void toward(float target) {
         this.old = this.now;
         this.push = this.push * 0.68F + (target - this.now) * 0.16F;
         this.now = this.now + this.push;
      }

      float at(float partial) {
         return Mth.lerp(partial, this.old, this.now);
      }
   }

   static final class Value {
      private float old;
      private float now;

      Value() {
      }

      void toward(float target, float rate) {
         this.old = this.now;
         this.now = this.now + (target - this.now) * rate;
      }

      void rest() {
         this.old = this.now;
      }

      float at(float partial) {
         return Mth.lerp(partial, this.old, this.now);
      }
   }
}
