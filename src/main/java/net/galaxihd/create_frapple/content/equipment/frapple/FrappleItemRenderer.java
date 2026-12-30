package net.galaxihd.create_frapple.content.equipment.frapple;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import java.util.HashMap;
import java.util.Map;
import java.util.function.Consumer;
import net.galaxihd.create_frapple.infrastructure.config.AllConfigs;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.item.ItemStackRenderState;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.special.SpecialModelRenderer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.resources.model.geometry.ItemQuads;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;
import org.joml.Vector3fc;
import org.jspecify.annotations.Nullable;

public final class FrappleItemRenderer implements SpecialModelRenderer<FrappleItemRenderer.Arg> {
   public static final FrappleItemRenderer INSTANCE = new FrappleItemRenderer();
   private static final int[] NO_TINTS = new int[0];
   private static ItemQuads BODY;
   private static ItemQuads JAW;
   private static ItemQuads TIP;
   private static ItemQuads COG;
   private static ItemQuads SHAFT;
   private static final Map<Integer, Mouth> MOUTHS = new HashMap<>();

   private FrappleItemRenderer() {
   }

   static void setParts(ItemQuads body, ItemQuads jaw, ItemQuads tip, ItemQuads cog, ItemQuads shaft) {
      BODY = body;
      JAW = jaw;
      TIP = tip;
      COG = cog;
      SHAFT = shaft;
   }

   @Override
   public void submit(@Nullable Arg arg, PoseStack pose, SubmitNodeCollector collector, int light, int overlay, boolean hasFoil, int outline) {
      if (arg == null) {
         return;
      }

      ItemStackRenderState.FoilType foil = hasFoil ? ItemStackRenderState.FoilType.STANDARD : ItemStackRenderState.FoilType.NONE;
      ItemDisplayContext context = arg.context;
      submitPart(BODY, pose, collector, context, light, overlay, outline, foil);
      pose.pushPose();
      pose.translate(0.5F, 0.625F, 0.875F);
      pose.rotateDegrees(Axis.XP, arg.open);
      pose.translate(-0.5F, -0.625F, -0.875F);
      submitPart(JAW, pose, collector, context, light, overlay, outline, foil);
      pose.pushPose();
      pose.translate(0.0F, -0.03125F, 0.0F);
      submitPart(SHAFT, pose, collector, context, light, overlay, outline, foil);
      pose.popPose();
      pose.pushPose();
      pose.translate(0.5F, 0.875F, 0.625F);
      pose.rotateDegrees(Axis.ZP, arg.spin);
      pose.rotateDegrees(Axis.XP, 90.0F);
      pose.translate(-0.5625F, -0.46875F, -0.5F);
      submitPart(COG, pose, collector, context, light, overlay, outline, foil);
      pose.popPose();
      pose.popPose();
      if (arg.open > 0.5F && arg.out <= 0.0F && arg.charged) {
         pose.pushPose();
         pose.translate(0.0F, 0.28125F, 0.0625F);
         pose.translate(0.5F, 0.0F, 0.375F);
         pose.rotateDegrees(Axis.YP, 180.0F);
         pose.translate(-0.5F, 0.0F, -0.375F);
         submitPart(TIP, pose, collector, context, light, overlay, outline, foil);
         pose.popPose();
      }

      if (arg.held && arg.out > 0.0F) {
         inMouth(Minecraft.getInstance(), arg.holderId, arg.offhand, arg.first, pose, collector, light, arg.dye);
      }
   }

   private static void submitPart(
      ItemQuads quads,
      PoseStack pose,
      SubmitNodeCollector collector,
      ItemDisplayContext context,
      int light,
      int overlay,
      int outline,
      ItemStackRenderState.FoilType foil
   ) {
      if (quads != null) {
         collector.submitItem(pose, context, light, overlay, outline, NO_TINTS, quads, foil);
      }
   }

   static void drawTip(PoseStack pose, SubmitNodeCollector collector, int light, int overlay) {
      submitPart(TIP, pose, collector, ItemDisplayContext.NONE, light, overlay, 0, ItemStackRenderState.FoilType.NONE);
   }

   @Override
   public @Nullable Arg extractArgument(ItemStack stack) {
      return null;
   }

   @Override
   public void getExtents(Consumer<Vector3fc> output) {
   }

   public static void forget() {
      MOUTHS.clear();
   }

   static Vec3[] mouth(Player p, boolean offhand, boolean first, Camera camera, double fit) {
      Mouth m = MOUTHS.get(p.getId() * 2 + (offhand ? 1 : 0));
      if (m == null || m.first != first || m.when != FrappleRenderHandler.frame) {
         return null;
      } else {
         return !first ? new Vec3[]{m.throat, m.lip} : new Vec3[]{fromCamera(camera, m.throat, fit), fromCamera(camera, m.lip, fit)};
      }
   }

   private static Vec3 fromCamera(Camera camera, Vec3 at, double fit) {
      return camera.position()
         .add(new Vec3(camera.forwardVector()).scale(at.x))
         .add(new Vec3(camera.upVector()).scale(at.y * fit))
         .add(new Vec3(camera.leftVector()).scale(at.z * fit));
   }

   private static Vec3 inCameraAxes(Camera camera, Vec3 rel) {
      return new Vec3(
         rel.dot(new Vec3(camera.forwardVector())),
         rel.dot(new Vec3(camera.upVector())),
         rel.dot(new Vec3(camera.leftVector()))
      );
   }

   private static void inMouth(
      Minecraft mc, int id, boolean offhand, boolean first, PoseStack pose, SubmitNodeCollector collector, int light, int dye
   ) {
      float deep = 0.75F;
      float low = 0.634375F;
      float high = 0.66875F;
      float front = 0.125F;
      Vector3f throatVec = pose.last().pose().transformPosition(new Vector3f(0.5F, high, deep));
      Vector3f lipVec = pose.last().pose().transformPosition(new Vector3f(0.5F, low, front));
      Vec3 throat = new Vec3(throatVec);
      Vec3 lip = new Vec3(lipVec);
      Camera camera = mc.gameRenderer.mainCamera();
      if (first) {
         float scale = pose.last().pose().transformDirection(new Vector3f(1.0F, 0.0F, 0.0F)).length();
         float half = Math.min(0.375F, (float)(0.25 / (scale * FrappleRenderHandler.fit)));
         RenderType type = RenderTypes.entityCutout(FrappleTextures.tongue(dye));
         float[][] quad = new float[][]{
            {0.5F - half, high, deep, 0.0F, 0.35F},
            {0.5F + half, high, deep, 1.0F, 0.35F},
            {0.5F + half, low, front, 1.0F, 0.0F},
            {0.5F - half, low, front, 0.0F, 0.0F}
         };
         collector.submitCustomGeometry(pose, type, (p, v) -> {
            for (float[] c : quad) {
               addQuadVertex(v, p, c[0], c[1], c[2], c[3], c[4], light);
            }
         });
         MOUTHS.put(id * 2 + (offhand ? 1 : 0), new Mouth(inCameraAxes(camera, throat), inCameraAxes(camera, lip), true, FrappleRenderHandler.frame));
      } else {
         Vec3 back = camera.position().add(throat);
         Entity holder = mc.level.getEntity(id);
         if (holder != null && holder.position().distanceTo(back) < 3.0) {
            MOUTHS.put(id * 2 + (offhand ? 1 : 0), new Mouth(back, camera.position().add(lip), false, FrappleRenderHandler.frame));
         }
      }
   }

   private static void addQuadVertex(VertexConsumer v, PoseStack.Pose p, float x, float y, float z, float u, float w, int light) {
      v.addVertex(p, x, y, z).setColor(1.0F, 1.0F, 1.0F, 1.0F).setUv(u, w).setOverlay(OverlayTexture.NO_OVERLAY).setLight(light).setNormal(p, 0.0F, 1.0F, 0.0F);
   }

   static boolean charged(ItemStack stack, Entity owner) {
      if (!AllConfigs.server().usesSlime() || FrappleItem.charges(stack) > 0) {
         return true;
      }

      return owner instanceof Player p && p.isCreative();
   }

   public record Arg(
      ItemDisplayContext context,
      float open,
      float spin,
      float out,
      boolean held,
      boolean offhand,
      boolean first,
      int holderId,
      boolean charged,
      int dye
   ) {
   }

   private record Mouth(Vec3 throat, Vec3 lip, boolean first, long when) {
   }
}
