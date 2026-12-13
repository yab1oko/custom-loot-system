package cts.yblk.cts.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import com.mojang.blaze3d.vertex.VertexConsumer;
import java.lang.reflect.Method;
import java.util.WeakHashMap;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.entity.ItemRenderer;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.ItemTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;
import cts.yblk.cts.block.LootPlateBlock;
import cts.yblk.cts.blockentity.LootPlateBlockEntity;

public class LootPlateRenderer implements BlockEntityRenderer<LootPlateBlockEntity> {
    private static final TagKey<Item> FIXED_DISPLAY = ItemTags.create(new ResourceLocation("cts", "plate_fixed"));

    // Keep measurements only while this renderer and its plates are loaded.
    private final WeakHashMap<LootPlateBlockEntity, Measurement> measurements = new WeakHashMap<>();

    private record Measurement(ItemStack stack, BakedModel model, ItemDisplayContext context, Bounds bounds) {}

    public LootPlateRenderer(BlockEntityRendererProvider.Context context) {
    }

    @Override
    public void render(LootPlateBlockEntity plate, float partialTick, PoseStack poseStack, MultiBufferSource buffer, int packedLight, int packedOverlay) {
        BlockState state = plate.getBlockState();
        if (state.getValue(LootPlateBlock.CONFIGURED) && PlateVisibility.localPlayerHoldingPlate()) {
            Minecraft.getInstance().getBlockRenderer().renderSingleBlock(
                    state.setValue(LootPlateBlock.CONFIGURED, false),
                    poseStack,
                    buffer,
                    packedLight,
                    packedOverlay
            );
        }

        ItemStack stack = plate.getDisplayedItem();
        if (stack.isEmpty()) {
            return;
        }

        ItemRenderer itemRenderer = Minecraft.getInstance().getItemRenderer();
        int seed = (int) plate.getBlockPos().asLong();
        BakedModel model = itemRenderer.getModel(stack, plate.getLevel(), null, seed);
        Direction facing = state.getValue(LootPlateBlock.FACING);
        boolean blockItem = stack.getItem() instanceof BlockItem;
        // A custom renderer may draw a sprite in GUI and a full model in FIXED.
        boolean display = stack.is(FIXED_DISPLAY) || (!blockItem && model.isCustomRenderer());
        boolean flat = !display && !model.isGui3d();
        ItemDisplayContext context = flat ? ItemDisplayContext.GUI
                : display || blockItem || facing != Direction.UP ? ItemDisplayContext.FIXED
                : ItemDisplayContext.GROUND;
        float scale = flat ? 0.45F : 0.75F;

        Measurement cached = measurements.get(plate);
        if (cached == null || cached.stack != stack || cached.model != model || cached.context != context) {
            // Measure the actual display transform, including custom item renderers and attachments.
            Bounds bounds = new Bounds();
            Runnable measure = () -> itemRenderer.renderStatic(stack, context, packedLight, packedOverlay,
                    new PoseStack(), type -> new MeasuringConsumer(bounds), plate.getLevel(), seed);
            if ("tacz".equals(BuiltInRegistries.ITEM.getKey(stack.getItem()).getNamespace())) {
                TaczDisplay.measure(measure);
            } else {
                measure.run();
            }
            cached = new Measurement(stack, model, context, bounds);
            measurements.put(plate, cached);
        }
        Bounds bounds = cached.bounds;
        boolean upright = facing == Direction.UP && !flat && !display;
        if (bounds.valid()) {
            // The projected diagonal bounds the footprint at any random spin.
            double span = Math.hypot(bounds.maxX - bounds.minX, upright
                    ? bounds.maxZ - bounds.minZ : bounds.maxY - bounds.minY);
            scale = Math.min(scale, (float) (0.90 / span));
        }
        scale *= plate.getSizePercent() / 100.0F;

        poseStack.pushPose();
        try {
            poseItem(poseStack, facing, plate.getSpin(), flat, blockItem, display, bounds.valid());
            if (bounds.valid()) {
                double x = -(bounds.minX + bounds.maxX) * 0.5;
                double y = -(bounds.minY + bounds.maxY) * 0.5;
                double z = -(bounds.minZ + bounds.maxZ) * 0.5;
                // Rest the nearest face just above the support even at manual sizes.
                if (upright) y = -bounds.minY;
                else if (flat && facing == Direction.UP) z = -bounds.maxZ;
                else z = -bounds.minZ;
                poseStack.translate(x * scale, y * scale, z * scale);
            }
            poseStack.scale(scale, scale, scale);
            itemRenderer.renderStatic(stack, context, packedLight, packedOverlay, poseStack, buffer, plate.getLevel(), seed);
        } finally {
            poseStack.popPose();
        }
    }

    private static void poseItem(PoseStack poseStack, Direction facing, float spin, boolean flat, boolean blockItem, boolean display, boolean measured) {
        if (facing == Direction.UP) {
            double y = measured ? 0.026D : display ? 0.125D : flat ? 0.04D : blockItem ? 1.0D / 16.0D : 0.18D;
            poseStack.translate(0.5D, y, 0.5D);
            if (flat || display) {
                poseStack.mulPose(Axis.XP.rotationDegrees(display ? -90.0F : 90.0F));
                poseStack.mulPose(Axis.ZP.rotationDegrees(spin));
            } else {
                poseStack.mulPose(Axis.YP.rotationDegrees(spin));
            }
            return;
        }

        // Local +Z points away from the support. The plate sits against local -Z.
        poseStack.translate(0.5D, 0.5D, 0.5D);
        poseStack.mulPose(Axis.YP.rotationDegrees(-facing.toYRot()));
        poseStack.translate(0.0D, 0.0D, measured ? -0.474D : display ? -0.375D : -0.4375D);
        poseStack.mulPose(Axis.ZP.rotationDegrees(spin));
    }

    // TaCZ's static GPU meshes bypass VertexConsumer. Its display context uses the
    // regular vertex path for measurement only. Older versions do not need this hook.
    private static final class TaczDisplay {
        private static final Method RENDER = findRender();

        private static Method findRender() {
            try {
                return Class.forName("com.tacz.guns.client.renderer.item.DisplayItemRenderContext")
                        .getMethod("render", Runnable.class);
            } catch (ReflectiveOperationException | LinkageError unavailable) {
                return null;
            }
        }

        static void measure(Runnable measure) {
            if (RENDER == null) {
                measure.run();
                return;
            }
            try {
                RENDER.invoke(null, measure);
            } catch (ReflectiveOperationException | LinkageError unavailable) {
                // Leave empty bounds to use the normal display transform.
            }
        }
    }

    private static final class Bounds {
        double minX = Double.POSITIVE_INFINITY, minY = minX, minZ = minX;
        double maxX = Double.NEGATIVE_INFINITY, maxY = maxX, maxZ = maxX;

        boolean valid() {
            return minX <= maxX && Double.isFinite(maxX - minX + maxY - minY + maxZ - minZ);
        }

        void include(double x, double y, double z) {
            minX = Math.min(minX, x);
            minY = Math.min(minY, y);
            minZ = Math.min(minZ, z);
            maxX = Math.max(maxX, x);
            maxY = Math.max(maxY, y);
            maxZ = Math.max(maxZ, z);
        }
    }

    // Foil and base passes must have distinct consumer identities, even for measurement.
    private record MeasuringConsumer(Bounds bounds) implements VertexConsumer {
        @Override public VertexConsumer vertex(double x, double y, double z) {
            bounds.include(x,y,z);
            return this;
        }

        @Override public VertexConsumer color(int r, int g, int b, int a) { return this; }
        @Override public VertexConsumer uv(float u, float v) { return this; }
        @Override public VertexConsumer overlayCoords(int u, int v) { return this; }
        @Override public VertexConsumer uv2(int u, int v) { return this; }
        @Override public VertexConsumer normal(float x, float y, float z) { return this; }
        @Override public void endVertex() {}
        @Override public void defaultColor(int r, int g, int b, int a) {}
        @Override public void unsetDefaultColor() {}
    }
}
