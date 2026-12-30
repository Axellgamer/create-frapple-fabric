package net.galaxihd.create_frapple.content.equipment.frapple;

import com.zurrtum.create.content.trains.entity.CarriageContraptionEntity;
import net.galaxihd.create_frapple.AllEnchantments;
import net.galaxihd.create_frapple.AllTags;
import net.galaxihd.create_frapple.infrastructure.config.AllConfigs;
import net.galaxihd.create_frapple.infrastructure.config.CServer;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.decoration.HangingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.level.Level;

public class FrappleEnchantments {
   public FrappleEnchantments() {
   }

   public static int level(Level level, ItemStack stack, ResourceKey<Enchantment> key) {
      return level.registryAccess().lookupOrThrow(Registries.ENCHANTMENT).get(key).map(h -> net.minecraft.world.item.enchantment.EnchantmentHelper.getItemEnchantmentLevel(h, stack)).orElse(0);
   }

   public static double reach(Level level, ItemStack stack) {
      CServer config = AllConfigs.server();
      return ((Integer)config.reach.get()).intValue() * (1.0F + config.reachPerLevel.getF() * level(level, stack, AllEnchantments.EXTENDO_TONGUE));
   }

   public static double grip(Level level, ItemStack stack) {
      return 1.0F + AllConfigs.server().reelPerLevel.getF() * level(level, stack, AllEnchantments.RIPP_IT);
   }

   public static double leap(Level level, ItemStack stack) {
      return 1.0F + AllConfigs.server().leapPerLevel.getF() * level(level, stack, AllEnchantments.LEAPFROG);
   }

   public static double flycatcher(Level level, ItemStack stack) {
      return level(level, stack, AllEnchantments.FLYCATCHER) > 0 ? 1.0 : ((Integer)AllConfigs.server().bareFlycatcher.get()).intValue() / 100.0;
   }

   public static double pull(Entity target) {
      if (target != null && !(target instanceof HangingEntity)) {
         CServer config = AllConfigs.server();
         if ((target instanceof net.minecraft.world.entity.boss.enderdragon.EnderDragon || target instanceof net.minecraft.world.entity.boss.wither.WitherBoss)) {
            return ((Integer)config.bossPull.get()).intValue() / 100.0;
         } else if (target.getType().builtInRegistryHolder().is(AllTags.UNREELABLE)) {
            return ((Integer)config.protectedPull.get()).intValue() / 100.0;
         } else if (target instanceof CarriageContraptionEntity) {
            return config.dragTrains.get() ? 1.0 : 0.0;
         } else if (target.getClass().getName().contains("Contraption")) {
            return 0.0;
         } else {
            return target instanceof Player && !config.dragPlayers.get() ? 0.0 : 1.0;
         }
      } else {
         return 0.0;
      }
   }
}
