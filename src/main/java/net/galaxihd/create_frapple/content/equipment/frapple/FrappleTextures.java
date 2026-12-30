package net.galaxihd.create_frapple.content.equipment.frapple;

import com.mojang.blaze3d.platform.NativeImage;
import java.io.IOException;
import java.io.InputStream;
import java.util.HashMap;
import java.util.Map;
import net.galaxihd.create_frapple.CreateFrapple;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.resources.Identifier;

final class FrappleTextures {
   private static final Identifier GLOVE = CreateFrapple.asResource("textures/item/frapple.png");
   private static final Map<Integer, Identifier> TONGUES = new HashMap<>();
   private static final Map<Integer, Identifier> GLOVES = new HashMap<>();
   private static final int[][] TIP = new int[][]{{0, 19}, {5, 19}, {10, 19}, {15, 19}, {20, 19}, {121, 13}};

   FrappleTextures() {
   }

   private static int quant(int dye) {
      return dye < 0 ? dye : dye & 0xF0F0F0 | 0x80808;
   }

   static Identifier tongue(int dye) {
      return dye < 0
         ? FrappleRenderHandler.SKIN
         : TONGUES.computeIfAbsent(quant(dye), c -> paint(FrappleRenderHandler.SKIN, "tongue", c, null));
   }

   static Identifier glove(int dye) {
      return GLOVES.computeIfAbsent(quant(dye), c -> paint(GLOVE, "glove", c, TIP));
   }

   private static Identifier paint(Identifier from, String name, int dye, int[][] squares) {
      Identifier to = CreateFrapple.asResource("dyed/" + name + "_" + Integer.toHexString(dye));

      try (InputStream in = Minecraft.getInstance().getResourceManager().open(from)) {
         NativeImage image = NativeImage.read(in);
         if (squares == null) {
            for (int x = 0; x < image.getWidth(); x++) {
               for (int y = 0; y < image.getHeight(); y++) {
                  texel(image, x, y, dye);
               }
            }
         } else {
            int scale = image.getWidth() / 128;

            for (int[] at : squares) {
               for (int x = at[0] * scale; x < Math.min(image.getWidth(), (at[0] + 4) * scale); x++) {
                  for (int y = at[1] * scale; y < Math.min(image.getHeight(), (at[1] + 4) * scale); y++) {
                     texel(image, x, y, dye);
                  }
               }
            }
         }

         Minecraft.getInstance().getTextureManager().register(to, new DynamicTexture(() -> "create_frapple dyed " + name, image));
      } catch (IOException e) {
         return from;
      }

      return to;
   }

   private static void texel(NativeImage image, int x, int y, int dye) {
      int argb = image.getPixel(x, y);
      int alpha = argb >>> 24;
      if (alpha != 0) {
         int rgb = argb & 16777215;
         int out = FrappleItem.slime(rgb, dye);
         image.setPixel(x, y, alpha << 24 | out & 16777215);
      }
   }
}
