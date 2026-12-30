package net.galaxihd.create_frapple.foundation.mixin.client;

import com.mojang.blaze3d.vertex.PoseStack;
import net.fabricmc.fabric.api.client.rendering.v1.FabricRenderState;
import net.galaxihd.create_frapple.content.equipment.frapple.FrappleArmPoses;
import net.galaxihd.create_frapple.content.equipment.frapple.FrappleRenderData;
import net.minecraft.client.renderer.entity.player.AvatarRenderer;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.world.entity.Avatar;
import net.minecraft.world.entity.player.Player;
import org.joml.Matrix4f;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(AvatarRenderer.class)
public abstract class AvatarRendererMixin {
   @Inject(
      method = "extractRenderState(Lnet/minecraft/world/entity/Avatar;Lnet/minecraft/client/renderer/entity/state/AvatarRenderState;F)V",
      at = @At("TAIL")
   )
   private void create_frapple$extract(Avatar entity, AvatarRenderState state, float partial, CallbackInfo ci) {
      if (entity instanceof Player player) {
         if (FrappleArmPoses.airborneOnTongue(player)) {
            state.isCrouching = false;
         }

         ((FabricRenderState)state).setData(FrappleRenderData.KEY, new FrappleRenderData(player, partial));
      }
   }

   @Inject(
      method = "setupRotations(Lnet/minecraft/client/renderer/entity/state/AvatarRenderState;Lcom/mojang/blaze3d/vertex/PoseStack;FF)V",
      at = @At("HEAD")
   )
   private void create_frapple$lean(AvatarRenderState state, PoseStack pose, float bodyRot, float entityScale, CallbackInfo ci) {
      FrappleRenderData data = ((FabricRenderState)state).getData(FrappleRenderData.KEY);
      if (data != null) {
         try {
            FrappleArmPoses.lean(data.player, pose, data.partial);
         } catch (RuntimeException ignored) {
         }
      }
   }

   @Inject(
      method = "setupRotations(Lnet/minecraft/client/renderer/entity/state/AvatarRenderState;Lcom/mojang/blaze3d/vertex/PoseStack;FF)V",
      at = @At("TAIL")
   )
   private void create_frapple$matrix(AvatarRenderState state, PoseStack pose, float bodyRot, float entityScale, CallbackInfo ci) {
      FrappleRenderData data = ((FabricRenderState)state).getData(FrappleRenderData.KEY);
      if (data != null) {
         Matrix4f matrix = new Matrix4f(pose.last().pose());
         matrix.scale(-1.0F, -1.0F, 1.0F);
         matrix.scale(0.9375F, 0.9375F, 0.9375F);
         matrix.translate(0.0F, -1.501F, 0.0F);
         data.modelMatrix = matrix;
      }
   }
}
