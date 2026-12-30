package net.galaxihd.create_frapple.foundation.mixin.client;

import net.fabricmc.fabric.api.client.rendering.v1.FabricRenderState;
import net.galaxihd.create_frapple.content.equipment.frapple.FrappleArmPoses;
import net.galaxihd.create_frapple.content.equipment.frapple.FrappleRenderData;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.client.renderer.entity.state.HumanoidRenderState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(HumanoidModel.class)
public abstract class HumanoidModelMixin {
   @Inject(method = "setupAnim(Lnet/minecraft/client/renderer/entity/state/HumanoidRenderState;)V", at = @At("TAIL"))
   private void create_frapple$pose(HumanoidRenderState state, CallbackInfo ci) {
      if (state instanceof AvatarRenderState) {
         FrappleRenderData data = ((FabricRenderState)state).getData(FrappleRenderData.KEY);
         if (data != null) {
            HumanoidModel<?> model = (HumanoidModel<?>)(Object)this;

            try {
               FrappleArmPoses.body(model, data.player, state.ageInTicks);
            } catch (RuntimeException ignored) {
            }

            if (data.modelMatrix != null) {
               try {
                  FrappleArmPoses.point(model, data.player, data.modelMatrix, data.partial);
               } catch (RuntimeException ignored) {
               }
            }
         }
      }
   }
}
