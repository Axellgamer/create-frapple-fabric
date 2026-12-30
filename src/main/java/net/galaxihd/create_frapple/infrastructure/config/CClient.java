package net.galaxihd.create_frapple.infrastructure.config;

import com.zurrtum.create.catnip.config.ConfigBase;
import com.zurrtum.create.catnip.config.ConfigBase.ConfigBool;
import com.zurrtum.create.catnip.config.ConfigBase.ConfigEnum;
import com.zurrtum.create.catnip.config.ConfigBase.ConfigFloat;
import com.zurrtum.create.catnip.config.ConfigBase.ConfigGroup;

public class CClient extends ConfigBase {
   public final ConfigGroup animation = this.group(1, "animation", new String[]{"How players move while they wear a Frapple"});
   public final ConfigBool armAnimation = this.b(true, "armAnimation", new String[]{"Arms and legs react while grappling (third person)"});
   public final ConfigBool bodyLean = this.b(true, "bodyLean", new String[]{"The whole body leans into your speed"});
   public final ConfigBool handAnimation = this.b(true, "handAnimation", new String[]{"The glove moves in first person"});
   public final ConfigFloat leanStrength = this.f(1.0F, 0.0F, 2.0F, "leanStrength", new String[]{"How far the body leans"});
   public final ConfigGroup feel = this.group(1, "feel", new String[]{"The sense of speed"});
   public final ConfigFloat speedFov = this.f(1.0F, 0.0F, 2.0F, "speedFov", new String[]{"How much the view widens at speed"});
   public final ConfigEnum<CClient.ChainControls> chainControls = this.e(
      CClient.ChainControls.FRAPPLE,
      "chainControls",
      new String[]{
         "Riding chains, drives and ropes on a Frapple. FRAPPLE: hold use to stay on, let go to drop off. CREATE: ride without holding, sneak to get off, like Create's own chains"
      }
   );
   public final ConfigEnum<CClient.DualControls> dualControls = this.e(
      CClient.DualControls.TOGETHER,
      "dualControls",
      new String[]{
         "With a Frapple in each hand. TOGETHER: use fires both. MOUSE: use fires the main hand, attack fires the offhand (attack doesn't hit or mine then)"
      }
   );
   public final ConfigBool chainSwing = this.b(
      true, "chainSwing", new String[]{"Swing from a bit of tongue under chains and drives, instead of hanging tight like a Wrench rider"}
   );
   public final ConfigFloat windVolume = this.f(1.0F, 0.0F, 1.0F, "windVolume", new String[]{"Loudness of the wind at speed"});
   public final ConfigGroup hud = this.group(1, "hud", new String[]{"Crosshair and previews"});
   public final ConfigEnum<CClient.Crosshair> crosshair = this.e(
      CClient.Crosshair.FRAPPLE, "crosshair", new String[]{"Which crosshair to show while holding a Frapple"}
   );
   public final ConfigBool hookPreview = this.b(true, "hookPreview", new String[]{"The white cube showing where a chain or rope would be hooked"});
   public final ConfigGroup performance = this.group(1, "performance", new String[]{"Cosmetic work you can switch off"});
   public final ConfigBool tongueDrape = this.b(true, "tongueDrape", new String[]{"The tongue bends over block edges"});
   public final ConfigBool smoothArm = this.b(true, "smoothArm", new String[]{"The arm eases into place instead of snapping"});
   public final ConfigGroup screen = this.group(1, "screen", new String[]{"This screen"});
   public final ConfigEnum<CClient.Screens> configScreen = this.e(
      CClient.Screens.CREATE, "configScreen", new String[]{"Which screen the Mods list opens. CLOTH needs Cloth Config installed"}
   );

   public CClient() {
   }

   public String getName() {
      return "client";
   }

   public static enum ChainControls {
      FRAPPLE,
      CREATE;

      private ChainControls() {
      }
   }

   public static enum Crosshair {
      FRAPPLE,
      VANILLA;

      private Crosshair() {
      }
   }

   public static enum DualControls {
      TOGETHER,
      MOUSE;

      private DualControls() {
      }
   }

   public static enum Screens {
      CREATE,
      CLOTH;

      private Screens() {
      }
   }
}
