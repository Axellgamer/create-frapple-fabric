package net.galaxihd.create_frapple;

import com.mojang.serialization.Codec;
import net.minecraft.core.Registry;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.codec.ByteBufCodecs;

public class AllDataComponents {
   public static final DataComponentType<Integer> CHARGES = Registry.register(
      BuiltInRegistries.DATA_COMPONENT_TYPE,
      CreateFrapple.asResource("charges"),
      DataComponentType.<Integer>builder().persistent(Codec.INT).networkSynchronized(ByteBufCodecs.VAR_INT).build()
   );

   public AllDataComponents() {
   }

   public static void register() {
   }
}
