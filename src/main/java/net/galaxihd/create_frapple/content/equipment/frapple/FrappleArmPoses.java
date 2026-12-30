package net.galaxihd.create_frapple.content.equipment.frapple;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.galaxihd.create_frapple.infrastructure.config.AllConfigs;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.player.PlayerModel;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix3f;
import org.joml.Matrix4f;
import org.joml.Quaternionf;
import org.joml.Quaternionfc;
import org.joml.Vector3f;

public final class FrappleArmPoses {
   private static final float REACH = 2.0F;

   private FrappleArmPoses() {
   }

   public static boolean airborneOnTongue(Player p) {
      if (p.onGround()) {
         return false;
      }

      for (boolean offhand : new boolean[]{false, true}) {
         FrappleClientHandler.State s = FrappleClientHandler.of(p.getId(), offhand);
         if (s != null && s.active && (s.hooked || s.riding)) {
            return true;
         }
      }

      return false;
   }

   private static float swingScale(Player p, InteractionHand which, float partial) {
      if (p.isSwinging()) {
         LivingEntity.SwingDescription swing = p.getCurrentSwing();
         if (swing != null && swing.hand() == which) {
            return 1.0F - Mth.sin(p.getSwingAnimation(partial) * (float)Math.PI);
         }
      }

      return 1.0F;
   }

   public static void body(HumanoidModel<?> model, Player p, float age) {
      if (AllConfigs.client().armAnimation.get() && age != 0.0F) {
         float partial = Mth.clamp(age - p.tickCount, 0.0F, 1.0F);
         FrappleMotion m = FrappleMotion.of(p);
         float air = m.air.at(partial);
         if (air > 0.01F) {
            float speed = (float)m.speed(partial).length();
            float flutter = Mth.sin(age * 0.5F) * (0.03F + Math.min(0.12F, speed * 0.08F)) * air;
            float back = m.armBack.at(partial) * air;
            float out = m.armOut.at(partial) * air;
            float two = m.dual.at(partial);
            float swing = Mth.cos(age * 0.45F) * Mth.clamp(speed * 0.45F, 0.08F, 0.45F) * (1.0F - 0.85F * two);
            float tilt = m.legs.at(partial) * air * (0.35F + 0.2F * two);
            model.rightLeg.xRot = Mth.lerp(air, model.rightLeg.xRot, swing) + tilt;
            model.leftLeg.xRot = Mth.lerp(air, model.leftLeg.xRot, -swing) + tilt;
            float apart = 1.0F - two * air;
            model.rightLeg.yRot *= apart;
            model.leftLeg.yRot *= apart;
            model.rightLeg.zRot *= apart;
            model.leftLeg.zRot *= apart;

            for (ModelPart arm : new ModelPart[]{model.rightArm, model.leftArm}) {
               arm.xRot *= 1.0F - 0.75F * air;
            }

            add(model.rightArm, back - flutter, 0.0F, out);
            add(model.leftArm, back + flutter, 0.0F, -out);
         }

         float pair = Math.min(m.arms[0].worn.at(partial), m.arms[1].worn.at(partial));

         for (int hand = 0; hand < 2; hand++) {
            float weight = m.arms[hand].worn.at(partial);
            InteractionHand which = hand == 0 ? InteractionHand.MAIN_HAND : InteractionHand.OFF_HAND;
            weight *= swingScale(p, which, partial);
            if (weight >= 0.01F) {
               boolean right = p.getMainArm() == HumanoidArm.RIGHT == (hand == 0);
               float inward = 0.06F + 0.05F * pair;
               float breathe = Mth.sin(age * 0.09F) * 0.04F;
               ModelPart part = right ? model.rightArm : model.leftArm;
               part.xRot = Mth.lerp(weight, part.xRot, -1.5707964F + model.head.xRot + 0.08F * pair + breathe);
               part.yRot = Mth.lerp(weight, part.yRot, model.head.yRot + (right ? -inward : inward));
               part.zRot = Mth.lerp(weight, part.zRot, right ? breathe : -breathe);
            }
         }

         for (int hand = 0; hand < 2; hand++) {
            FrappleMotion.Arm arm = m.arms[hand];
            float weight = arm.weight.at(partial);
            if (weight >= 0.01F) {
               boolean right = p.getMainArm() == HumanoidArm.RIGHT == (hand == 0);
               ModelPart part = right ? model.rightArm : model.leftArm;
               float breathe = Mth.sin(age * 0.09F) * 0.04F;
               part.xRot = Mth.lerp(weight, part.xRot, -1.5707964F + arm.pitch.at(partial) + breathe);
               float yaw = arm.yaw.at(partial);
               if (m.arms[1 - hand].weight.at(partial) > 0.5F) {
                  float least = model.head.yRot - 0.11F;
                  float most = model.head.yRot + 0.11F;
                  yaw = right ? Math.max(yaw, least) : Math.min(yaw, most);
               }

               part.yRot = Mth.lerp(weight, part.yRot, yaw);
               part.zRot = Mth.lerp(weight, part.zRot, right ? breathe : -breathe);
            }
         }
      }
   }

   public static void point(HumanoidModel<?> model, Player p, Matrix4f modelMatrix, float partial) {
      if (AllConfigs.client().armAnimation.get()
         && p.isAlive()
         && !p.isSleeping()
         && !p.isSpectator()
         && !p.isAutoSpinAttack()) {
         FrappleMotion m = FrappleMotion.of(p);
         Matrix3f turned = modelMatrix.get3x3(new Matrix3f());
         Vector3f vector3f = new Vector3f();
         if (!(turned.getColumn(0, vector3f).length() > 8.0F * Math.max(1.0F, p.getScale()))) {
            turned.invert();
            float body = Mth.rotLerp(partial, p.yBodyRotO, p.yBodyRot);
            float neck = Mth.clamp(Mth.wrapDegrees(p.getViewYRot(partial) - body), -75.0F, 75.0F);
            Vec3 look = Vec3.directionFromRotation(p.getViewXRot(partial), body + neck);

            for (int hand = 0; hand < 2; hand++) {
               FrappleMotion.Arm arm = m.arms[hand];
               InteractionHand which = hand == 0 ? InteractionHand.MAIN_HAND : InteractionHand.OFF_HAND;
               float fired = arm.weight.at(partial);
               float worn = arm.worn.at(partial);
               worn *= swingScale(p, which, partial);
               if (p.isUsingItem() && p.getUsedItemHand() == which) {
                  worn = 0.0F;
               }

               float weight = Math.min(1.0F, Math.max(worn, fired));
               if (!(weight < 0.01F)) {
                  boolean right = p.getMainArm() == HumanoidArm.RIGHT == (hand == 0);
                  ModelPart part = right ? model.rightArm : model.leftArm;
                  Quaternionf posed = new Quaternionf().rotationZYX(part.zRot, part.yRot, part.xRot);
                  if (worn > 0.01F) {
                     turn(posed, turned, look, right, Math.min(1.0F, worn));
                  }

                  if (fired > 0.01F) {
                     turn(posed, turned, arm.aim(partial), right, Math.min(1.0F, fired));
                  }

                  if (posed.isFinite()) {
                     Matrix3f m3 = new Matrix3f().set(AllConfigs.client().smoothArm.get() ? arm.glide(posed) : posed);
                     boolean locked = Math.abs(m3.m02) > 0.9999F;
                     part.setRotation(
                        (float)(locked ? Math.atan2(-m3.m21, m3.m11) : Math.atan2(m3.m12, m3.m22)),
                        (float)Math.asin(Mth.clamp(-m3.m02, -1.0F, 1.0F)),
                        locked ? 0.0F : (float)Math.atan2(m3.m01, m3.m00)
                     );
                     if (model instanceof PlayerModel player) {
                        ModelPart sleeve = right ? player.rightSleeve : player.leftSleeve;
                        sleeve.x = part.x;
                        sleeve.y = part.y;
                        sleeve.z = part.z;
                        sleeve.xRot = part.xRot;
                        sleeve.yRot = part.yRot;
                        sleeve.zRot = part.zRot;
                     }
                  }
               }
            }
         }
      }
   }

   private static void add(ModelPart part, float x, float y, float z) {
      part.xRot += x;
      part.yRot += y;
      part.zRot += z;
   }

   private static void turn(Quaternionf posed, Matrix3f unturn, Vec3 world, boolean right, float weight) {
      Vector3f to = unturn.transform(world.toVector3f());
      if (to.isFinite() && !(to.lengthSquared() < 1.0E-6F)) {
         to.normalize();
         float angle = (float)Math.acos(Mth.clamp(-to.z, -1.0F, 1.0F));
         if (angle > 2.0F) {
            float side = Mth.sqrt(to.x * to.x + to.y * to.y);
            float x = side > 1.0E-5F ? to.x / side : 0.0F;
            float y = side > 1.0E-5F ? to.y / side : -1.0F;
            float ease = (angle - 2.0F) / 1.1415927F;
            x = Mth.lerp(ease, x * 2.0F, right ? -0.35F : 0.35F);
            y = Mth.lerp(ease, y * 2.0F, -1.55F);
            float turn = Mth.sqrt(x * x + y * y);
            float flat = Mth.sin(turn) / turn;
            to.set(x * flat, y * flat, -Mth.cos(turn));
         }

         posed.slerp(new Quaternionf().rotationTo(0.0F, 0.0F, -1.0F, to.x, to.y, to.z).rotateX(-1.5707964F), weight);
      }
   }

   public static void lean(Player p, PoseStack pose, float partial) {
      if (AllConfigs.client().bodyLean.get() && Minecraft.getInstance().gui.screen() == null) {
         FrappleMotion m = FrappleMotion.of(p);
         float air = m.air.at(partial);
         float x = m.leanX.at(partial);
         float z = m.leanZ.at(partial);
         float angle = Mth.sqrt(x * x + z * z);
         float strength = AllConfigs.client().leanStrength.getF();
         if (!(air < 0.01F) && !(angle < 0.01F)) {
            pose.translate(0.0, 0.9, 0.0);
            pose.rotate(new Quaternionf().rotationAxis(angle * air * strength * (1.0F + 0.25F * m.dual.at(partial)), z / angle, 0.0F, -x / angle));
            pose.translate(0.0, -0.9, 0.0);
         }
      }
   }

   static void hand(PoseStack pose, LocalPlayer p, HumanoidArm arm, float partial) {
      if (AllConfigs.client().handAnimation.get()) {
         FrappleMotion m = FrappleMotion.of(p);
         FrappleMotion.Arm a = m.arms[arm == p.getMainArm() ? 0 : 1];
         Camera camera = Minecraft.getInstance().gameRenderer.mainCamera();
         Vec3 look = new Vec3(camera.forwardVector());
         Vec3 up = new Vec3(camera.upVector());
         Vec3 left = new Vec3(camera.leftVector());
         float air = m.air.at(partial);
         Vec3 v = m.speed(partial);
         pose.translate(
            air * Mth.clamp((float)v.dot(left) * 0.015F, -0.02F, 0.02F),
            air * Mth.clamp((float)(-v.dot(up)) * 0.015F, -0.022F, 0.022F),
            air * Mth.clamp((float)v.dot(look) * 0.012F, -0.018F, 0.018F)
         );
         float weight = a.weight.at(partial);
         if (!(weight < 0.01F)) {
            Vec3 d = a.aim(partial).normalize();
            float x = (float)(-d.dot(left));
            float y = (float)d.dot(up);
            float z = (float)d.dot(look);
            pose.rotate(Axis.YP.rotation(-Mth.clamp((float)Math.atan2(x, Math.max(0.2, z)), -0.6F, 0.6F) * 0.15F * weight));
            pose.rotate(Axis.XP.rotation(Mth.clamp((float)Math.asin(Mth.clamp(y, -1.0F, 1.0F)), -0.6F, 0.6F) * 0.15F * weight));
            float hum = Mth.sin((p.tickCount + partial) * 0.9F) * 0.0025F * a.hum.at(partial);
            pose.translate(0.0F, hum, a.reach.at(partial));
         }
      }
   }
}
