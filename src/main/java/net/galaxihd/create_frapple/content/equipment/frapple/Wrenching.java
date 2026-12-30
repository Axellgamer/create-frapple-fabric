package net.galaxihd.create_frapple.content.equipment.frapple;

import com.zurrtum.create.AllSoundEvents;
import com.zurrtum.create.Create;
import com.zurrtum.create.AllBlockTags;
import com.zurrtum.create.AllItemTags;
import net.galaxihd.create_frapple.AllPackets;
import com.zurrtum.create.content.equipment.wrench.IWrenchable;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import net.galaxihd.create_frapple.AllTags;
import net.galaxihd.create_frapple.infrastructure.config.AllConfigs;
import net.galaxihd.create_frapple.infrastructure.config.CServer;
import net.minecraft.core.BlockPos;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.ClipContext.Block;
import net.minecraft.world.level.ClipContext.Fluid;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.HitResult.Type;

public final class Wrenching {
   private static final Map<UUID, Vec3[]> LANDED = new HashMap<>();

   public Wrenching() {
   }

   static FrappleWrenchPacket aim(Player p, Anchors.Hit got, boolean offhand) {
      if (got != null && !got.moves() && got.face() != null && p.isShiftKeyDown() && p.onGround()) {
         BlockPos pos = BlockPos.containing(got.point().subtract(Vec3.atLowerCornerOf(got.face().getStep()).scale(0.12)));
         return can(p, offhand, pos) ? new FrappleWrenchPacket(pos, got.face(), offhand) : null;
      } else {
         return null;
      }
   }

   static boolean can(Player p, boolean offhand, BlockPos pos) {
      CServer rules = AllConfigs.server();
      ItemStack other = offhand ? p.getMainHandItem() : p.getOffhandItem();
      BlockState state = p.level().getBlockState(pos);
      return (Boolean)rules.tongueWrenching.get()
         && p.mayBuild()
         && (offhand ? p.getOffhandItem() : p.getMainHandItem()).getItem() instanceof FrappleItem
         && (!(Boolean)rules.wrenchInOtherHand.get() || other.is(AllItemTags.TOOLS_WRENCH))
         && state.getDestroySpeed(p.level(), pos) >= 0.0F
         && !state.is(AllTags.UNWRENCHABLE)
         && (state.getBlock() instanceof IWrenchable || state.is(AllBlockTags.WRENCH_PICKUP) || state.is(AllTags.WRENCHABLE));
   }

   static void aim(ServerPlayer p, int hand, FrappleShotPacket shot, boolean hooked) {
      Vec3[] landed = LANDED.computeIfAbsent(p.getUUID(), id -> new Vec3[2]);
      landed[hand] = hooked && shot.entity() < 0 && !shot.ship() && p.isShiftKeyDown() && p.onGround() ? shot.anchor() : null;
   }

   static void forget(UUID who) {
      LANDED.remove(who);
   }

   public static void wrench(ServerPlayer p, FrappleWrenchPacket wrench) {
      Vec3[] landed = LANDED.get(p.getUUID());
      int slot = wrench.offhand() ? 1 : 0;
      Vec3 anchor = landed == null ? null : landed[slot];
      if (anchor != null && anchor.distanceTo(Vec3.atCenterOf(wrench.pos())) <= 1.0) {
         landed[slot] = null;
         ServerLevel level = p.level();
         InteractionHand hand = wrench.offhand() ? InteractionHand.OFF_HAND : InteractionHand.MAIN_HAND;
         ItemStack stack = p.getItemInHand(hand);
         BlockPos pos = wrench.pos();
         if (!p.isSpectator()
            && level.isLoaded(pos)
            && level.mayInteract(p, pos)
            && can(p, wrench.offhand(), pos)
            && p.getEyePosition().distanceTo(Vec3.atCenterOf(pos)) <= FrappleEnchantments.reach(level, stack) + 8.0) {
            BlockHitResult seen = level.clip(new ClipContext(p.getEyePosition(), anchor, Block.COLLIDER, Fluid.NONE, p));
            if (seen.getType() != Type.BLOCK || seen.getBlockPos().equals(pos)) {
               BlockState state = level.getBlockState(pos);
               ItemStack shown = new ItemStack(state.getBlock());
               if (state.getBlock() instanceof IWrenchable wrenchable) {
                  wrenchable.onSneakWrenched(state, new UseOnContext(p, hand, new BlockHitResult(Vec3.atCenterOf(pos), wrench.face(), pos, false)));
               } else {
                  pickup(p, level, pos, state, stack);
               }

               if (level.getBlockState(pos) != state && !shown.isEmpty()) {
                  AllPackets.sendToTrackingAndSelf(
                     p, new FrappleCargoPacket(p.getId(), wrench.offhand(), shown, true)
                  );
               }
            }
         }
      }
   }

   private static void pickup(ServerPlayer p, ServerLevel level, BlockPos pos, BlockState state, ItemStack stack) {
      if (level.mayInteract(p, pos)) {
         if (!p.isCreative()) {
            net.minecraft.world.level.block.Block.getDrops(state, level, pos, level.getBlockEntity(pos), p, stack)
               .forEach(s -> p.getInventory().placeItemBackInInventory(s, net.minecraft.util.Prediction.SERVER_ONLY));
         }

         state.spawnAfterBreak(level, pos, ItemStack.EMPTY, true);
         level.destroyBlock(pos, false);
         AllSoundEvents.WRENCH_REMOVE.playOnServer(level, pos, 1.0F, level.getRandom().nextFloat() * 0.5F + 0.5F);
      }
   }
}
