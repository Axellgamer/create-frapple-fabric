package net.galaxihd.create_frapple;

import net.minecraft.core.registries.Registries;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;

public final class AllTags {
   public static final TagKey<EntityType<?>> UNREELABLE = TagKey.create(Registries.ENTITY_TYPE, CreateFrapple.asResource("unreelable"));
   public static final TagKey<Block> UNSTICKABLE = TagKey.create(Registries.BLOCK, CreateFrapple.asResource("unstickable"));
   public static final TagKey<Block> WRENCHABLE = TagKey.create(Registries.BLOCK, CreateFrapple.asResource("wrenchable"));
   public static final TagKey<Block> UNWRENCHABLE = TagKey.create(Registries.BLOCK, CreateFrapple.asResource("unwrenchable"));
   public static final TagKey<Item> AMMO = TagKey.create(Registries.ITEM, CreateFrapple.asResource("ammo"));

   public AllTags() {
   }
}
