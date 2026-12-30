package net.galaxihd.create_frapple;

import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.enchantment.Enchantment;

public class AllEnchantments {
   public static final ResourceKey<Enchantment> EXTENDO_TONGUE = key("extendo_tongue");
   public static final ResourceKey<Enchantment> RIPP_IT = key("ripp_it");
   public static final ResourceKey<Enchantment> LEAPFROG = key("leapfrog");
   public static final ResourceKey<Enchantment> FLYCATCHER = key("flycatcher");
   public static final ResourceKey<Enchantment> CAPACITY = ResourceKey.create(
      Registries.ENCHANTMENT, Identifier.fromNamespaceAndPath("create", "capacity")
   );

   public AllEnchantments() {
   }

   private static ResourceKey<Enchantment> key(String name) {
      return ResourceKey.create(Registries.ENCHANTMENT, CreateFrapple.asResource(name));
   }
}
