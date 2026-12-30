package net.galaxihd.create_frapple.content.equipment.frapple;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import java.util.ArrayList;
import java.util.List;
import net.fabricmc.fabric.api.client.rendering.v1.level.LevelRenderContext;
import net.galaxihd.create_frapple.CreateFrapple;
import net.galaxihd.create_frapple.infrastructure.config.AllConfigs;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.item.ItemStackRenderState;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Vec3i;
import net.minecraft.resources.Identifier;
import net.minecraft.util.LightCoordsUtil;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix3f;
import org.joml.Matrix3fc;
import org.joml.Matrix4f;
import org.joml.Quaternionf;
import org.joml.Vector3f;

public final class FrappleRenderHandler {
   static double fit = 1.0;
   static long frame;
   private static final double MEET = 0.75;
   private static final float MERGED = 1.5F;
   private static final float STRETCH = 0.3F;
   private static final float SQUISH = 0.4F;
   static final Identifier SKIN = CreateFrapple.asResource("textures/misc/tongue.png");

   private FrappleRenderHandler() {
   }

   public static void render(LevelRenderContext context) {
      Minecraft mc = Minecraft.getInstance();
      if (mc.level != null && mc.player != null) {
         CameraRenderState cameraState = context.levelState().cameraRenderState;
         float partial = context.levelState().worldPartialTicks;
         fit = (double)(1.0F / cameraState.projectionMatrix.m11()) / Math.tan(Math.toRadians(35.0));

         for (Player p : mc.level.players()) {
            Vec3 meet = meet(mc, p, partial);

            for (boolean offhand : new boolean[]{false, true}) {
               FrappleClientHandler.State s = FrappleClientHandler.of(p.getId(), offhand);
               if (s != null && s.out(partial) > 0.0F) {
                  draw(context.poseStack(), context.submitNodeCollector(), p, s, partial, meet);
               }
            }
         }

         frame++;
      }
   }

   private static Vec3 meet(Minecraft mc, Player p, float partial) {
      FrappleClientHandler.State a = FrappleClientHandler.of(p.getId(), false);
      FrappleClientHandler.State b = FrappleClientHandler.of(p.getId(), true);
      if (a != null && b != null && a.active && b.active && !(a.out < 1.0F) && !(b.out < 1.0F)) {
         if (a.riding && b.riding) {
            return FrappleChainHandler.hook(p, partial);
         } else {
            Vec3 x = end(mc, a, partial);
            Vec3 y = end(mc, b, partial);
            return x != null && y != null && a.face == b.face && x.distanceTo(y) < 0.75 ? x.lerp(y, 0.5) : null;
         }
      } else {
         return null;
      }
   }

   private static Vec3 end(Minecraft mc, FrappleClientHandler.State s, float partial) {
      if (s.fetching && s.hit) {
         return s.anchor(partial);
      } else if (s.hooked && s.rope.points.size() <= 1) {
         Vec3 live = s.riding(mc.level, partial);
         return live != null ? live : s.anchor(partial);
      } else {
         return null;
      }
   }

   private static List<Ribbon.Node> thrown(Minecraft mc, Player p, FrappleClientHandler.State s, Vec3 from, float partial, Vec3 meet) {
      float out = s.out(partial);
      if (s.riding) {
         Vec3 hook = meet != null ? meet : FrappleChainHandler.hook(p, partial, s.offhand);
         return new ArrayList<>(List.of(new Ribbon.Node(from, null), new Ribbon.Node(from.lerp(hook, out), null)));
      } else {
         boolean cornered = s.hooked && s.rope.points.size() > 1;
         Vec3 first = !s.hooked ? s.tip(out) : (cornered ? s.rope.pivot() : s.anchor(partial));
         Vec3 live = s.riding(mc.level, partial);
         if (live != null && !cornered) {
            first = live;
         }

         if (meet != null && !cornered) {
            first = meet;
         }

         double spare = s.hooked
               && !cornered
               && p == mc.player
               && s.taut == 0.0F
            ? s.length - p.getPosition(partial).add(0.0, p.getBbHeight() / 2.0F, 0.0).distanceTo(s.anchor(partial))
            : 0.0;
         List<Ribbon.Node> path = new ArrayList<>();
         Vec3 moving = p.position().subtract(p.xo, p.yo, p.zo);

         for (Vec3 at : s.cord.draw(from, first, spare, moving, mc.level.getGameTime(), partial)) {
            path.add(new Ribbon.Node(at, null));
         }

         if (cornered) {
            int end = s.rope.points.size() - 1;
            path.set(path.size() - 1, new Ribbon.Node(first, s.rope.lie(end)));

            for (int i = end - 1; i >= 0; i--) {
               path.add(new Ribbon.Node(s.rope.points.get(i), s.rope.lie(i)));
            }
         }

         if (live != null && cornered) {
            path.set(path.size() - 1, new Ribbon.Node(live, null));
         }

         return path;
      }
   }

   private static boolean held(FrappleClientHandler.State s) {
      return s.active && s.moving() && s.out >= 1.0F;
   }

   private static List<Ribbon.Node> reeled(FrappleClientHandler.State s, Vec3 from, float left) {
      List<Ribbon.Node> line = new ArrayList<>(List.of(new Ribbon.Node(from, null)));

      for (int i = s.back.size() - 1; i >= 0; i--) {
         line.add(new Ribbon.Node(s.back.get(i), s.rope.lie(i)));
      }

      double keep = 0.0;

      for (int i = 1; i < line.size(); i++) {
         keep += line.get(i).at().distanceTo(line.get(i - 1).at());
      }

      keep *= left;
      List<Ribbon.Node> path = new ArrayList<>(List.of(line.get(0)));

      for (int i = 1; i < line.size() && keep > 0.0; i++) {
         double leg = line.get(i).at().distanceTo(line.get(i - 1).at());
         path.add(leg <= keep ? line.get(i) : new Ribbon.Node(line.get(i - 1).at().lerp(line.get(i).at(), keep / leg), null));
         keep -= leg;
      }

      return path;
   }

   private static void draw(
      PoseStack pose, SubmitNodeCollector collector, Player p, FrappleClientHandler.State s, float partial, Vec3 meet
   ) {
      Minecraft mc = Minecraft.getInstance();
      Camera camera = mc.gameRenderer.mainCamera();
      Vec3 cam = camera.position();
      boolean right = p.getMainArm() == HumanoidArm.RIGHT != s.offhand;
      Vec3 from;
      boolean first = p == mc.player && mc.options.getCameraType().isFirstPerson();
      if (first) {
         Vec3 f = new Vec3(camera.forwardVector());
         Vec3 up = new Vec3(camera.upVector());
         Vec3 side = new Vec3(camera.leftVector()).scale(right ? -1.0 : 1.0);
         from = cam.add(f.scale(0.7)).add(side.scale(0.38)).add(up.scale(-0.22));
      } else {
         float yaw = (float)Math.toRadians(p.yBodyRotO + (p.yBodyRot - p.yBodyRotO) * partial);
         Vec3 f = new Vec3(-Math.sin(yaw), 0.0, Math.cos(yaw));
         Vec3 side = new Vec3(-f.z, 0.0, f.x).scale(right ? 1.0 : -1.0);
         from = p.getPosition(partial).add(0.0, p.isCrouching() ? 0.75 : 0.95, 0.0).add(side.scale(0.38)).add(f.scale(0.45));
      }

      Vec3[] mouth = FrappleItemRenderer.mouth(p, s.offhand, first, camera, fit);
      if (mouth != null) {
         from = mouth[1];
      }

      if (!s.active) {
         meet = null;
      }

      List<Ribbon.Node> line = s.active ? thrown(mc, p, s, from, partial, meet) : reeled(s, from, s.out(partial));
      float ball = meet != null ? 1.5F : 1.0F;
      boolean onLine = s.active && (s.riding || s.chain != null || s.parcel != null);
      boolean held = held(s);
      if (!onLine && !held && s.active && s.hooked && line.size() > 1) {
         Ribbon.Node end = line.get(line.size() - 1);
         Vec3 came = end.at().subtract(line.get(line.size() - 2).at()).normalize();
         line.set(line.size() - 1, new Ribbon.Node(end.at().add(stuckFace(mc, s, end.at(), came).scale(0.09375 * ball)), end.lie()));
      }

      if (!s.active || s.out < 1.0F) {
         s.ease.reset();
      }

      if (!onLine && !held && AllConfigs.client().tongueDrape.get()) {
         line = Drape.lay(mc.level, line, s.ease);
      }

      if (mouth != null) {
         line.add(0, new Ribbon.Node(mouth[0], null));
      }

      List<Ribbon.Rib> path = Ribbon.of(line, s.frame);
      if (!path.isEmpty()) {
         s.frame = path.get(0).side();
      }

      double total = 0.0;

      for (int i = 1; i < path.size(); i++) {
         total += path.get(i).at().distanceTo(path.get(i - 1).at());
      }

      if (total >= 0.05) {
         int dye = FrappleItem.dye(s.offhand ? p.getOffhandItem() : p.getMainHandItem());
         Identifier skin = FrappleTextures.tongue(dye);
         RenderType type = RenderTypes.entityCutout(skin);
         double over = s.overOld + (s.over - s.overOld) * partial;
         double strain = over > 0.0 && Swing.give > 0.0 ? Math.min(1.0, over / (s.reach * Swing.give)) : 0.0;
         double thin = 1.0 - 0.65 * Math.sqrt(strain);
         int[] lights = new int[path.size()];

         for (int i = 0; i < lights.length; i++) {
            lights[i] = light(path.get(i).at());
         }

         Vec3[] facing = new Vec3[path.size()];

         for (int i = 0; i < path.size(); i++) {
            Vec3 at = path.get(i).at();
            Vec3 tangent = path.get(Math.min(i + 1, path.size() - 1)).at().subtract(path.get(Math.max(i - 1, 0)).at());
            Vec3 own = path.get(i).side();
            Vec3 side = tangent.cross(cam.subtract(at));
            if (side.lengthSqr() < 1.0E-8 || tangent.lengthSqr() < 1.0E-10) {
               facing[i] = own;
               continue;
            }

            double sure = Math.sqrt(side.lengthSqr() / (tangent.lengthSqr() * cam.subtract(at).lengthSqr()));
            side = side.normalize();
            Vec3 before = i > 0 ? facing[i - 1] : own;
            if (before.dot(side) < 0.0) {
               side = side.scale(-1.0);
            }

            Vec3 blend = before.lerp(side, Math.clamp(sure / 0.3, 0.0, 1.0));
            blend = blend.subtract(tangent.scale(blend.dot(tangent) / tangent.lengthSqr()));
            facing[i] = blend.lengthSqr() < 1.0E-8 ? side : blend.normalize();
         }

         final double totalLength = total;
         final double thinWidth = thin;
         final Vec3 cameraPos = cam;
         final boolean offhand = s.offhand;
         double[] done = new double[]{0.0};
         collector.submitCustomGeometry(pose, type, (pEntry, v) -> {
            double walked = 0.0;

            for (int leg = 1; leg < path.size(); leg++) {
               Ribbon.Rib start = path.get(leg - 1);
               Ribbon.Rib end = path.get(leg);
               double length = start.at().distanceTo(end.at());
               if (length < 1.0E-6) {
                  continue;
               }

               Vec3 along = end.at().subtract(start.at()).scale(1.0 / length);
               float a0 = (float)((totalLength - walked) * 16.0);
               float a1 = (float)((totalLength - walked - length) * 16.0);
               float s0 = shade(totalLength - walked);
               float s1 = shade(totalLength - walked - length);
               double w = 0.25 * thinWidth;
               int l0 = lights[leg - 1];
               int l1 = lights[leg];
               Vec3 near0 = Vec3.ZERO;
               Vec3 near1 = Vec3.ZERO;
               if (offhand) {
                  w *= 0.85;
                  near0 = cameraPos.subtract(start.at()).normalize().scale(0.01);
                  near1 = cameraPos.subtract(end.at()).normalize().scale(0.01);
               }

               Vec3 sa = facing[leg - 1];
               Vec3 sb = facing[leg];
               Vec3 face = along.cross(sa);
               face = face.lengthSqr() < 1.0E-6 ? new Vec3(0.0, 1.0, 0.0) : face.normalize();
               corner(v, pEntry, start.at().add(near0), sa, -w, cameraPos, 0.0F, a0, s0, l0, face);
               corner(v, pEntry, start.at().add(near0), sa, w, cameraPos, 1.0F, a0, s0, l0, face);
               corner(v, pEntry, end.at().add(near1), sb, w, cameraPos, 1.0F, a1, s1, l1, face);
               corner(v, pEntry, end.at().add(near1), sb, -w, cameraPos, 0.0F, a1, s1, l1, face);
               walked += length;
            }
         });
         Vec3 to = path.get(path.size() - 1).at();
         if (!s.cargo.isEmpty()) {
            pose.pushPose();
            pose.translate(to.x - cam.x, to.y - cam.y, to.z - cam.z);
            ItemStackRenderState cargo = new ItemStackRenderState();
            mc.getItemModelResolver().updateForTopItem(cargo, s.cargo, ItemDisplayContext.NONE, mc.level, null, 0);
            cargo.submit(pose, collector, light(to), OverlayTexture.NO_OVERLAY, 0);
            pose.popPose();
         }

         Vec3 back = to.subtract(held ? from : path.get(path.size() - 2).at());
         if (back.lengthSqr() < 1.0E-8) {
            back = to.subtract(from);
         }

         Vec3 along = back.lengthSqr() < 1.0E-8 ? new Vec3(0.0, 0.0, 1.0) : back.normalize();
         Vec3 side = path.get(path.size() - 1).side();
         side = side.subtract(along.scale(side.dot(along)));
         if (side.lengthSqr() < 1.0E-6) {
            side = Math.abs(along.y) < 0.9 ? along.cross(new Vec3(0.0, 1.0, 0.0)) : along.cross(new Vec3(1.0, 0.0, 0.0));
         }

         side = side.normalize();
         Vec3 up = along.scale(-1.0).cross(side);
         boolean stuck = s.active && s.hooked || held;
         boolean threaded = onLine && s.out >= 1.0F;
         stuck |= threaded;
         if (threaded || held) {
            Vec3 front = threaded ? FrappleChainHandler.run() : null;
            if (front == null) {
               front = new Vec3(-along.x, 0.0, -along.z);
            }

            front = front.lengthSqr() < 1.0E-4 ? new Vec3(0.0, 0.0, 1.0) : front.normalize();
            Vec3 top = new Vec3(0.0, 1.0, 0.0);
            s.rest = facing(top.cross(front), top, front.scale(-1.0));
         } else if (stuck && s.rest == null) {
            Vec3 front = stuckFace(mc, s, s.anchor, along);
            if (Math.abs(front.y) > 0.5) {
               front = Vec3.atLowerCornerOf(Direction.getNearest((int)Math.round(-along.x), 0, (int)Math.round(-along.z), null).getStep());
            }

            Vec3 top = new Vec3(0.0, 1.0, 0.0);
            s.rest = facing(top.cross(front), top, front.scale(-1.0));
         }

         pose.pushPose();
         Vec3 r = to.subtract(cam);
         if (stuck && s.face != null) {
            r = r.add(Vec3.atLowerCornerOf(s.face.getStep()).scale(0.003));
         }

         pose.translate(r.x, r.y, r.z);
         if (stuck && !threaded && meet == null) {
            Vector3f toward = along.scale(-1.0).toVector3f();
            Vector3f into = (s.face != null ? Vec3.atLowerCornerOf(s.face.getStep()) : along.scale(-1.0)).toVector3f();
            squash(pose, toward, 0.3F * s.stretch(partial));
            squash(pose, into, -0.4F * s.squish(partial));
         }

         pose.rotate(stuck ? s.rest : facing(side, up, along));
         if (meet == null || !s.offhand) {
            pose.scale(ball, ball, ball);
            pose.translate(-0.5, -0.40625, -0.375);
            FrappleItemRenderer.drawTip(pose, collector, light(to.subtract(along.scale(0.3))), OverlayTexture.NO_OVERLAY);
         }

         pose.popPose();
      }
   }

   private static Vec3 stuckFace(Minecraft mc, FrappleClientHandler.State s, Vec3 at, Vec3 along) {
      return s.face != null ? Vec3.atLowerCornerOf(s.face.getStep()) : Drape.face(mc.level, at, along);
   }

   private static void squash(PoseStack pose, Vector3f d, float k) {
      k = Math.clamp(k, -0.6F, 1.0F);
      float length = 1.0F + k;
      float thin = (float)(1.0 / Math.sqrt(length));
      float more = length - thin;
      pose.translate(d.x * k * 3.0F / 16.0F, d.y * k * 3.0F / 16.0F, d.z * k * 3.0F / 16.0F);
      pose.mulPose(
         new Matrix4f(
            thin + more * d.x * d.x,
            more * d.x * d.y,
            more * d.x * d.z,
            0.0F,
            more * d.y * d.x,
            thin + more * d.y * d.y,
            more * d.y * d.z,
            0.0F,
            more * d.z * d.x,
            more * d.z * d.y,
            thin + more * d.z * d.z,
            0.0F,
            0.0F,
            0.0F,
            0.0F,
            1.0F
         )
      );
   }

   private static Quaternionf facing(Vec3 side, Vec3 up, Vec3 along) {
      return new Quaternionf()
         .setFromNormalized(
            new Matrix3f(
               (float)side.x,
               (float)side.y,
               (float)side.z,
               (float)up.x,
               (float)up.y,
               (float)up.z,
               (float)(-along.x),
               (float)(-along.y),
               (float)(-along.z)
            )
         );
   }

   private static int light(Vec3 at) {
      ClientLevel level = Minecraft.getInstance().level;
      BlockPos pos = BlockPos.containing(at);
      if (!level.isLoaded(pos)) {
         return LightCoordsUtil.pack(0, 15);
      }

      int here = LightCoordsUtil.getLightCoords(level, pos);
      if (level.getBlockState(pos).getCollisionShape(level, pos).isEmpty()) {
         return here;
      }

      int sky = LightCoordsUtil.sky(here);
      int block = LightCoordsUtil.block(here);

      for (Direction side : Direction.values()) {
         int next = LightCoordsUtil.getLightCoords(level, pos.relative(side));
         sky = Math.max(sky, LightCoordsUtil.sky(next));
         block = Math.max(block, LightCoordsUtil.block(next));
      }

      return LightCoordsUtil.pack(block, sky);
   }

   private static float shade(double fromTip) {
      return (float)(0.93 + 0.07 * Math.clamp(fromTip / 0.8, 0.0, 1.0));
   }

   private static void corner(
      VertexConsumer v,
      PoseStack.Pose pose,
      Vec3 middle,
      Vec3 dir,
      double k,
      Vec3 cam,
      float across,
      float along,
      float shade,
      int light,
      Vec3 face
   ) {
      v.addVertex(pose, (float)(middle.x + dir.x * k - cam.x), (float)(middle.y + dir.y * k - cam.y), (float)(middle.z + dir.z * k - cam.z))
         .setColor(shade, shade, shade, 1.0F);
      v.setUv(across, along / 32.0F).setOverlay(OverlayTexture.NO_OVERLAY).setLight(light).setNormal(pose, (float)face.x, (float)face.y, (float)face.z);
   }
}
