package net.galaxihd.create_frapple.content.equipment.frapple;

import com.zurrtum.create.content.equipment.armor.BacktankUtil;
import java.awt.Color;
import net.galaxihd.create_frapple.AllDataComponents;
import net.galaxihd.create_frapple.AllEnchantments;
import net.galaxihd.create_frapple.AllTags;
import net.galaxihd.create_frapple.infrastructure.config.AllConfigs;
import net.galaxihd.create_frapple.infrastructure.config.CServer;
import net.minecraft.core.Holder;
import net.minecraft.core.component.DataComponents;
import net.minecraft.resources.Identifier;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.DyedItemColor;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.item.enchantment.ItemEnchantments;
import net.minecraft.world.level.Level;

public class FrappleItem extends Item {
   public static final double REACH = 24.0;
   public static final float SAFE_SPEED = 0.95F;
   private static final int SLIME = 7648872;
   private static final Identifier ALLOY = Identifier.fromNamespaceAndPath("create", "andesite_alloy");

   public FrappleItem(Properties properties) {
      super(properties);
   }

   @Override
   public InteractionResult use(Level level, Player player, InteractionHand hand) {
      ItemStack stack = player.getItemInHand(hand);
      if (!usable(stack)) {
         return InteractionResult.PASS;
      } else {
         if (level.isClientSide()) {
            FrappleClientHandler.fire();
         }

         return InteractionResult.CONSUME;
      }
   }

   private static boolean wears() {
      CServer rules = AllConfigs.server();
      return rules.mode() == CServer.AmmoMode.DURABILITY
         || rules.mode() == CServer.AmmoMode.BACKTANK && (Boolean)rules.backtankFallback.get();
   }

   @Override
   public boolean isBarVisible(ItemStack stack) {
      CServer rules = AllConfigs.server();

      return switch (rules.mode()) {
         case SLIME -> true;
         case DURABILITY -> super.isBarVisible(stack);
         case BACKTANK -> BacktankUtil.isBarVisible(stack, rules.shotsPerTank.get());
         case FREE -> false;
      };
   }

   @Override
   public int getBarWidth(ItemStack stack) {
      CServer rules = AllConfigs.server();

      return switch (rules.mode()) {
         case SLIME -> Math.min(13, Math.round(13.0F * charges(stack) / capacity(stack)));
         case BACKTANK -> BacktankUtil.getBarWidth(stack, rules.shotsPerTank.get());
         default -> super.getBarWidth(stack);
      };
   }

   @Override
   public int getBarColor(ItemStack stack) {
      CServer rules = AllConfigs.server();

      return switch (rules.mode()) {
         case SLIME -> slime(9424498, dye(stack));
         case BACKTANK -> BacktankUtil.getBarColor(stack, rules.shotsPerTank.get());
         default -> super.getBarColor(stack);
      };
   }

   public static boolean usable(ItemStack stack) {
      return stack.getItem() instanceof FrappleItem
         && (AllConfigs.server().mode() != CServer.AmmoMode.DURABILITY || stack.getDamageValue() < stack.getMaxDamage() - 1);
   }

   public static boolean loaded(Player player, ItemStack stack) {
      return AllConfigs.server().mode() == CServer.AmmoMode.BACKTANK
         ? usable(stack)
            && (
               player.isCreative()
                  || !BacktankUtil.getAllWithAir(player).isEmpty()
                  || (Boolean)AllConfigs.server().backtankFallback.get() && stack.getDamageValue() < stack.getMaxDamage() - 1
            )
         : usable(stack)
            && (!AllConfigs.server().usesSlime() || player.isCreative() || charges(stack) > 0 || player.getInventory().hasAnyMatching(s -> s.is(AllTags.AMMO)));
   }

   public static int charges(ItemStack stack) {
      return stack.getOrDefault(AllDataComponents.CHARGES, 0);
   }

   public static int capacity(ItemStack stack) {
      int level = 0;
      ItemEnchantments enchantments = stack.getEnchantments();

      for (var entry : enchantments.entrySet()) {
         if (entry.getKey().is(AllEnchantments.CAPACITY)) {
            level = Math.max(level, entry.getIntValue());
         }
      }

      return AllConfigs.server().capacity(level);
   }

   public static int dye(ItemStack stack) {
      DyedItemColor dyed = stack.get(DataComponents.DYED_COLOR);
      return dyed == null ? -1 : dyed.rgb() & 16777215;
   }

   public static int slime(int texel, int dye) {
      if (dye < 0) {
         return texel;
      } else {
         float[] of = hsb(texel);
         float[] to = hsb(dye);
         float k = of[2] / hsb(7648872)[2];
         float hue = to[0];
         float sat = to[1];
         boolean colour = sat > 0.25F;
         float value = Math.min(1.0F, k * Math.max(to[2], colour ? 0.9F : 0.34F) * 0.86F);
         if (colour) {
            sat = Math.clamp(sat * (1.0F + (1.0F - k) * 0.7F), 0.0F, 1.0F);
            boolean warm = hue < 0.2F || hue > 0.85F;
            hue += warm ? -0.07F * (1.0F - k) : (0.66F - hue) * 0.3F * Math.max(-0.5F, 1.0F - k);
         }

         return Color.HSBtoRGB(hue, sat, value) & 16777215;
      }
   }

   private static float[] hsb(int rgb) {
      return Color.RGBtoHSB(rgb >> 16 & 0xFF, rgb >> 8 & 0xFF, rgb & 0xFF, null);
   }
}
