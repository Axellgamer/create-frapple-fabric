package net.galaxihd.create_frapple;

import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.damagesource.DamageType;

public class AllDamageTypes {
   public static final ResourceKey<DamageType> TONGUE_IMPACT = ResourceKey.create(Registries.DAMAGE_TYPE, CreateFrapple.asResource("tongue_impact"));

   public AllDamageTypes() {
   }
}
