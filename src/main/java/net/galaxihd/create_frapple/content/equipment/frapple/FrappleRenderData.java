package net.galaxihd.create_frapple.content.equipment.frapple;

import net.fabricmc.fabric.api.client.rendering.v1.RenderStateDataKey;
import net.minecraft.world.entity.player.Player;
import org.joml.Matrix4f;

public final class FrappleRenderData {
   public static final RenderStateDataKey<FrappleRenderData> KEY = RenderStateDataKey.create(() -> "create_frapple");
   public final Player player;
   public final float partial;
   public Matrix4f modelMatrix;

   public FrappleRenderData(Player player, float partial) {
      this.player = player;
      this.partial = partial;
   }
}
