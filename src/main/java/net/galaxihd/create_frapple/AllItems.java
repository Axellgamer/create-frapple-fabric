package net.galaxihd.create_frapple;

import net.galaxihd.create_frapple.content.AdvancementIconItem;
import net.galaxihd.create_frapple.content.equipment.frapple.FrappleItem;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.Item;

public class AllItems {
   public static final Item FRAPPLE = register(
      "frapple",
      new FrappleItem(properties("frapple").durability(432).enchantable(14).repairable(AllTags.AMMO))
   );
   public static final Item DEDICATE_YOUR_HEART = register("dedicate_your_heart", new AdvancementIconItem(properties("dedicate_your_heart")));
   public static final Item LEAP_OF_FAITH = register("leap_of_faith", new AdvancementIconItem(properties("leap_of_faith")));
   public static final Item FRAPPLEMAN = register("frappleman", new AdvancementIconItem(properties("frappleman")));

   private static Item register(String name, Item item) {
      return Registry.register(BuiltInRegistries.ITEM, CreateFrapple.asResource(name), item);
   }

   private static Item.Properties properties(String name) {
      return new Item.Properties().setId(ResourceKey.create(Registries.ITEM, CreateFrapple.asResource(name)));
   }

   public AllItems() {
   }

   public static void register() {
   }
}
