package net.galaxihd.create_frapple;

import net.fabricmc.fabric.api.creativetab.v1.CreativeModeTabEvents;
import net.galaxihd.create_frapple.content.equipment.frapple.FrappleItem;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.ItemStack;

public class AllCreativeModeTabs {
   public AllCreativeModeTabs() {
   }

   public static void register() {
      ResourceKey<CreativeModeTab> base = ResourceKey.create(
         Registries.CREATIVE_MODE_TAB, Identifier.fromNamespaceAndPath("create", "base")
      );
      CreativeModeTabEvents.modifyOutputEvent(base).register(entries -> {
         ItemStack frapple = new ItemStack(AllItems.FRAPPLE);
         frapple.set(AllDataComponents.CHARGES, FrappleItem.capacity(frapple));
         entries.accept(frapple);
      });
   }
}
