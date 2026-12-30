package net.galaxihd.create_frapple.content.equipment.frapple;

import com.zurrtum.create.content.contraptions.actors.seat.SeatBlock;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import net.galaxihd.create_frapple.infrastructure.config.AllConfigs;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

public final class Seats {
   private static final Map<UUID, BlockPos[]> AIMED = new HashMap<>();
   private static final double LANDED = 1.5;

   public Seats() {
   }

   static void aim(ServerPlayer p, int hand, FrappleShotPacket shot, boolean hooked) {
      BlockPos[] seats = AIMED.computeIfAbsent(p.getUUID(), id -> new BlockPos[2]);
      seats[hand] = null;
      if (hooked && shot.entity() < 0 && !shot.ship() && (Boolean)AllConfigs.server().seatLanding.get()) {
         Vec3 into = shot.anchor().subtract(p.getEyePosition()).normalize().scale(0.05);
         BlockPos pos = BlockPos.containing(shot.anchor().add(into));
         if (p.level().isLoaded(pos)) {
            if (seat(p.level().getBlockState(pos))) {
               seats[hand] = pos;
            }
         }
      }
   }

   static void tick(ServerPlayer p) {
      BlockPos[] seats = AIMED.get(p.getUUID());
      if (seats != null) {
         for (int hand = 0; hand < 2; hand++) {
            BlockPos pos = seats[hand];
            if (pos != null) {
               if (!p.isPassenger() && !p.isShiftKeyDown() && seat(p.level().getBlockState(pos))) {
                  if (!(p.position().distanceTo(Vec3.atBottomCenterOf(pos).add(0.0, 0.5, 0.0)) > 1.5)) {
                     seats[hand] = null;
                     if (!SeatBlock.isSeatOccupied(p.level(), pos) && p.level().mayInteract(p, pos)) {
                        SeatBlock.sitDown(p.level(), pos, p);
                     }
                  }
               } else {
                  seats[hand] = null;
               }
            }
         }
      }
   }

   static void forget(UUID who) {
      AIMED.remove(who);
   }

   private static boolean seat(BlockState state) {
      return state.getBlock() instanceof SeatBlock;
   }
}
