package net.galaxihd.create_frapple;

import net.minecraft.advancements.AdvancementHolder;
import net.minecraft.server.level.ServerPlayer;

public final class AllAdvancements {
   public AllAdvancements() {
   }

   public static void award(ServerPlayer player, String name) {
      AdvancementHolder advancement = player.level().getServer().getAdvancements().get(CreateFrapple.asResource(name));
      if (advancement != null && !player.isSpectator()) {
         player.getAdvancements().award(advancement, "done");
      }
   }
}
