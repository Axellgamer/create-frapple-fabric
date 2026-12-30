package net.galaxihd.create_frapple.content.equipment.frapple;

import com.google.common.base.Suppliers;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.serialization.MapCodec;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Supplier;
import net.galaxihd.create_frapple.CreateFrapple;
import net.galaxihd.create_frapple.infrastructure.config.AllConfigs;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.block.dispatch.BlockModelRotation;
import net.minecraft.client.renderer.item.CuboidItemModelWrapper;
import net.minecraft.client.renderer.item.ItemModel;
import net.minecraft.client.renderer.item.ItemModelResolver;
import net.minecraft.client.renderer.item.ItemModels;
import net.minecraft.client.renderer.item.ItemStackRenderState;
import net.minecraft.client.renderer.item.ModelRenderProperties;
import net.minecraft.client.resources.model.ModelBaker;
import net.minecraft.client.resources.model.ResolvableModel;
import net.minecraft.client.resources.model.ResolvedModel;
import net.minecraft.client.resources.model.geometry.BakedQuad;
import net.minecraft.client.resources.model.geometry.ItemQuads;
import net.minecraft.client.resources.model.geometry.QuadCollection;
import net.minecraft.client.resources.model.sprite.TextureSlots;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.ItemOwner;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import org.joml.Matrix4f;
import org.joml.Matrix4fc;
import org.joml.Vector3fc;
import org.jspecify.annotations.Nullable;

public final class FrappleItemModel implements ItemModel {
   private static final Identifier BASE = CreateFrapple.asResource("item/frapple");
   private static final Identifier BODY_ID = CreateFrapple.asResource("item/frapple_body");
   private static final Identifier JAW_ID = CreateFrapple.asResource("item/frapple_jaw");
   private static final Identifier TIP_ID = CreateFrapple.asResource("item/frapple_tip");
   private static final Identifier COG_ID = CreateFrapple.asResource("item/frapple_cog");
   private static final Identifier SHAFT_ID = CreateFrapple.asResource("item/frapple_shaft");
   private static final MapCodec<Unbaked> MAP_CODEC = MapCodec.unit(new Unbaked());
   private final ItemQuads body;
   private final ItemQuads jaw;
   private final ItemQuads tip;
   private final ItemQuads cog;
   private final ItemQuads shaft;
   private final ModelRenderProperties properties;
   private final Supplier<Vector3fc[]> extents;

   private FrappleItemModel(
      ItemQuads body, ItemQuads jaw, ItemQuads tip, ItemQuads cog, ItemQuads shaft, ModelRenderProperties properties
   ) {
      this.body = body;
      this.jaw = jaw;
      this.tip = tip;
      this.cog = cog;
      this.shaft = shaft;
      this.properties = properties;
      List<BakedQuad> all = new ArrayList<>();
      all.addAll(body.all());
      all.addAll(jaw.all());
      all.addAll(tip.all());
      all.addAll(cog.all());
      all.addAll(shaft.all());
      this.extents = Suppliers.memoize(() -> CuboidItemModelWrapper.computeExtents(all));
   }

   public static void register() {
      try {
         Field field = ItemModels.class.getDeclaredField("ID_MAPPER");
         field.setAccessible(true);
         Object mapper = field.get(null);
         Method put = mapper.getClass().getMethod("put", Object.class, Object.class);
         put.invoke(mapper, CreateFrapple.asResource("frapple"), MAP_CODEC);
      } catch (ReflectiveOperationException e) {
         throw new RuntimeException("Could not register the create_frapple item model type", e);
      }
   }

   private static ItemQuads bakePart(ItemModel.BakingContext context, Identifier id) {
      ModelBaker baker = context.blockModelBaker();
      ResolvedModel model = baker.getModel(id);
      TextureSlots slots = model.getTopTextureSlots();
      QuadCollection quads = model.bakeTopGeometry(slots, baker, BlockModelRotation.IDENTITY);
      return ItemQuads.split(quads.getAll());
   }

   @Override
   public void update(
      ItemStackRenderState output,
      ItemStack item,
      ItemModelResolver resolver,
      ItemDisplayContext displayContext,
      @Nullable ClientLevel level,
      @Nullable ItemOwner owner,
      int seed
   ) {
      output.appendModelIdentityElement(this);
      ItemStackRenderState.LayerRenderState layer = output.newLayer();
      if (item.hasFoil()) {
         ItemStackRenderState.FoilType foil = ItemStackRenderState.FoilType.STANDARD;
         layer.setFoilType(foil);
         output.setAnimated();
         output.appendModelIdentityElement(foil);
      }

      Minecraft mc = Minecraft.getInstance();
      float partial = mc.getDeltaTracker().getGameTimeDeltaPartialTick(false);
      layer.setExtents(this.extents);
      layer.setLocalTransform(this.localTransform(displayContext, owner, partial));
      this.properties.applyToLayer(layer, displayContext);
      FrappleItemRenderer.Arg arg = this.argument(item, displayContext, owner, partial);
      layer.setupSpecialModel(FrappleItemRenderer.INSTANCE, arg);
   }

   private Matrix4fc localTransform(ItemDisplayContext context, @Nullable ItemOwner owner, float partial) {
      Matrix4f matrix = new Matrix4f();
      if (context.firstPerson() && owner != null && owner.asLivingEntity() instanceof LocalPlayer player) {
         HumanoidArm arm = context == ItemDisplayContext.FIRST_PERSON_LEFT_HAND ? HumanoidArm.LEFT : HumanoidArm.RIGHT;
         PoseStack pose = new PoseStack();
         try {
            FrappleArmPoses.hand(pose, player, arm, partial);
            matrix.set(pose.last().pose());
         } catch (RuntimeException e) {
            matrix.identity();
         }
      }

      return matrix;
   }

   private FrappleItemRenderer.Arg argument(ItemStack item, ItemDisplayContext context, @Nullable ItemOwner owner, float partial) {
      boolean leftSide = context == ItemDisplayContext.FIRST_PERSON_LEFT_HAND || context == ItemDisplayContext.THIRD_PERSON_LEFT_HAND;
      boolean heldContext = context.firstPerson() || context == ItemDisplayContext.THIRD_PERSON_LEFT_HAND || context == ItemDisplayContext.THIRD_PERSON_RIGHT_HAND;
      LivingEntity living = owner == null ? null : owner.asLivingEntity();
      FrappleClientHandler.State state = null;
      boolean offhand = false;
      if (heldContext && living != null) {
         offhand = leftSide == (living.getMainArm() == HumanoidArm.RIGHT);
         state = FrappleClientHandler.of(living.getId(), offhand);
      }

      float open = state == null ? 0.0F : state.jaw(partial);
      float spin = state == null ? 0.0F : state.spin(partial);
      float out = state == null ? 0.0F : state.out(partial);
      boolean charged = !AllConfigs.server().usesSlime() || FrappleItem.charges(item) > 0 || living instanceof net.minecraft.world.entity.player.Player p && p.isCreative();
      int holderId = living == null ? -1 : living.getId();
      return new FrappleItemRenderer.Arg(
         context,
         open,
         spin,
         out,
         heldContext && state != null,
         state == null ? offhand : state.offhand,
         context.firstPerson(),
         holderId,
         charged,
         FrappleItem.dye(item)
      );
   }

   static final class Unbaked implements ItemModel.Unbaked {
      private Unbaked() {
      }

      @Override
      public MapCodec<? extends ItemModel.Unbaked> type() {
         return MAP_CODEC;
      }

      @Override
      public void resolveDependencies(ResolvableModel.Resolver resolver) {
         resolver.markDependency(BASE);
         resolver.markDependency(BODY_ID);
         resolver.markDependency(JAW_ID);
         resolver.markDependency(TIP_ID);
         resolver.markDependency(COG_ID);
         resolver.markDependency(SHAFT_ID);
      }

      @Override
      public ItemModel bake(ItemModel.BakingContext context, Matrix4fc transformation) {
         ModelBaker baker = context.blockModelBaker();
         ResolvedModel base = baker.getModel(BASE);
         TextureSlots slots = base.getTopTextureSlots();
         ModelRenderProperties properties = ModelRenderProperties.fromResolvedModel(baker, base, slots);
         ItemQuads body = bakePart(context, BODY_ID);
         ItemQuads jaw = bakePart(context, JAW_ID);
         ItemQuads tip = bakePart(context, TIP_ID);
         ItemQuads cog = bakePart(context, COG_ID);
         ItemQuads shaft = bakePart(context, SHAFT_ID);
         FrappleItemRenderer.setParts(body, jaw, tip, cog, shaft);
         return new FrappleItemModel(body, jaw, tip, cog, shaft, properties);
      }
   }
}
