/*
 * Decompiled with CFR 0.152.
 * 
 * Could not load the following classes:
 *  com.mojang.blaze3d.platform.NativeImage
 *  com.mojang.blaze3d.systems.RenderSystem
 *  net.minecraft.client.Minecraft
 *  net.minecraft.client.renderer.BiomeColors
 *  net.minecraft.client.renderer.block.model.BakedQuad
 *  net.minecraft.client.renderer.texture.AbstractTexture
 *  net.minecraft.client.renderer.texture.TextureAtlasSprite
 *  net.minecraft.client.resources.model.BakedModel
 *  net.minecraft.core.BlockPos
 *  net.minecraft.core.BlockPos$MutableBlockPos
 *  net.minecraft.core.Direction
 *  net.minecraft.resources.ResourceLocation
 *  net.minecraft.tags.FluidTags
 *  net.minecraft.util.RandomSource
 *  net.minecraft.world.entity.Entity
 *  net.minecraft.world.entity.Mob
 *  net.minecraft.world.entity.item.ItemEntity
 *  net.minecraft.world.entity.monster.Enemy
 *  net.minecraft.world.inventory.InventoryMenu
 *  net.minecraft.world.level.BlockAndTintGetter
 *  net.minecraft.world.level.BlockGetter
 *  net.minecraft.world.level.Level
 *  net.minecraft.world.level.block.state.BlockState
 *  net.minecraft.world.level.material.FluidState
 *  net.minecraft.world.phys.AABB
 *  net.minecraft.world.phys.Vec3
 *  net.minecraftforge.client.extensions.common.IClientFluidTypeExtensions
 *  net.minecraftforge.common.Tags$Blocks
 *  org.lwjgl.opengl.GL11
 *  org.lwjgl.opengl.GL15
 */
package com.lidarhorror.client.scan;

import com.lidarhorror.client.LidarClient;
import com.lidarhorror.client.horror.HitAftermath;
import com.lidarhorror.client.render.RenderStateSnapshot;
import com.lidarhorror.client.scan.SurfaceOwnership;
import com.lidarhorror.scanner.UpgradeLevels;
import com.mojang.blaze3d.platform.NativeImage;
import com.mojang.blaze3d.systems.RenderSystem;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.IdentityHashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.BiomeColors;
import net.minecraft.client.renderer.block.model.BakedQuad;
import net.minecraft.client.renderer.texture.AbstractTexture;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.FluidTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.inventory.InventoryMenu;
import net.minecraft.world.level.BlockAndTintGetter;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.client.extensions.common.IClientFluidTypeExtensions;
import net.minecraftforge.common.Tags;
import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL15;

public class PerceptionColors {
    public static final int FRIENDLY = 619077887;
    public static final int HOSTILE = -3197953;
    public static final int WATER = 915144703;
    public static final int LAVA = -8707841;
    public static final int ORE = 1125779711;
    private static final Map<BlockState, List<BakedQuad>> QUADS = new IdentityHashMap<BlockState, List<BakedQuad>>();
    private static final Map<TextureAtlasSprite, Integer> SPRITES = new IdentityHashMap<TextureAtlasSprite, Integer>();
    private static final Map<ResourceLocation, Integer> TEXTURES = new HashMap<ResourceLocation, Integer>();
    private static final Map<TextureAtlasSprite, Boolean> ANIMATED = new IdentityHashMap<TextureAtlasSprite, Boolean>();
    private static final Map<ModelKey, List<BakedQuad>> HIT_QUADS = new LinkedHashMap<ModelKey, List<BakedQuad>>(128, 0.75f, true){

        @Override
        protected boolean removeEldestEntry(Map.Entry<ModelKey, List<BakedQuad>> entry) {
            return this.size() > 4096;
        }
    };
    private static final BlockPos.MutableBlockPos BLOCK = new BlockPos.MutableBlockPos();

    public static void reload() {
        QUADS.clear();
        HIT_QUADS.clear();
        SPRITES.clear();
        TEXTURES.clear();
        ANIMATED.clear();
        SurfaceOwnership.reload();
    }

    public static Frame capture(UpgradeLevels upgrades, float partialTick, Vec3 origin, double range) {
        int tier = upgrades.perception();
        if (tier == 0 && !LidarClient.INSTANCE.isSphereScan() && !HitAftermath.redirecting()) {
            return new Frame(0, List.of());
        }
        Minecraft mc = Minecraft.getInstance();
        ArrayList<EntitySample> entities = new ArrayList<EntitySample>();
        for (Entity entity : mc.level.entitiesForRendering()) {
            int n;
            if (entity == mc.getCameraEntity() || entity.isInvisible() || entity.lambda$move$0(origin) > (range + 4.0) * (range + 4.0)) continue;
            Vec3 now = entity.position();
            Vec3 rendered = entity.hasPermissions(partialTick);
            AABB bounds = entity.getBoundingBox().getYsize(rendered.multiply(now)).inflate(0.035);
            if (entity instanceof Mob) {
                Mob mob = (Mob)entity;
                n = entity instanceof Enemy || mob.getTarget() == mc.player ? -3197953 : 619077887;
            } else {
                n = -522133249;
            }
            int category = n;
            int palette = tier == 2 && !upgrades.entityCategories() ? PerceptionColors.entityPalette(entity) : category;
            entities.add(new EntitySample(entity, bounds, category, palette));
        }
        return new Frame(tier, upgrades.entityCategories(), entities);
    }

    public static int resolve(Frame frame, Vec3 origin, double x, double y, double z, int renderedRgb) {
        if (frame.tier == 0) {
            return -522133249;
        }
        if (frame.tier == 3) {
            for (EntitySample entity : frame.entities) {
                if (!entity.bounds.hasNaN(x, y, z)) continue;
                return PerceptionColors.linearRgba(renderedRgb);
            }
        }
        Minecraft mc = Minecraft.getInstance();
        double dx = x - origin.x;
        double dy = y - origin.y;
        double dz = z - origin.z;
        double length = Math.max(0.001, Math.sqrt(dx * dx + dy * dy + dz * dz));
        BLOCK.relative(x + dx / length * 0.006, y + dy / length * 0.006, z + dz / length * 0.006);
        BlockState state = mc.level.getBlockState((BlockPos)BLOCK);
        if (frame.tier == 1 || frame.tier == 2) {
            SurfaceOwnership.Match owner = SurfaceOwnership.resolve(state, (BlockPos)BLOCK, x, y, z, frame.tier == 2);
            state = owner.state();
            if (frame.tier == 2) {
                return PerceptionColors.blockPalette(state, owner.pos(), owner.fluid());
            }
            if (owner.fluid()) {
                if (state.getFluidState().canBeReplacedWith(FluidTags.WATER)) {
                    return 915144703;
                }
                if (state.getFluidState().canBeReplacedWith(FluidTags.LAVA)) {
                    return -8707841;
                }
            }
            return state.lambda$getOffset$0(Tags.Blocks.ORES) ? 1125779711 : -522133249;
        }
        int texel = PerceptionColors.blockTexel(state, (BlockPos)BLOCK, x, y, z);
        return PerceptionColors.linearRgba(texel < 0 ? renderedRgb : texel);
    }

    private static List<BakedQuad> quads(BlockState state) {
        return QUADS.computeIfAbsent(state, key -> PerceptionColors.bake(key, 42L));
    }

    private static List<BakedQuad> bake(BlockState state, long seed) {
        BakedModel model = Minecraft.getInstance().getBlockRenderer().onResourceManagerReload(state);
        RandomSource random = RandomSource.triangle((long)seed);
        ArrayList<BakedQuad> result = new ArrayList<BakedQuad>(model.lambda$getQuads$0(state, null, random));
        for (Direction face : Direction.values()) {
            random.consumeCount(seed);
            result.addAll(model.lambda$getQuads$0(state, face, random));
        }
        return result;
    }

    static List<BakedQuad> surfaceQuads(BlockState state, BlockPos pos) {
        return HIT_QUADS.computeIfAbsent(new ModelKey(state, state.lambda$getOffset$0(pos)), key -> PerceptionColors.bake(key.state, key.seed));
    }

    private static int blockPalette(BlockState state, BlockPos pos, boolean fluid) {
        Minecraft mc = Minecraft.getInstance();
        if (state.isSolidRender()) {
            return -522133249;
        }
        if (fluid && state.getFluidState().canBeReplacedWith(FluidTags.WATER)) {
            return PerceptionColors.linearRgba(BiomeColors.getAverageWaterColor((BlockAndTintGetter)mc.level, (BlockPos)pos));
        }
        if (fluid && state.getFluidState().canBeReplacedWith(FluidTags.LAVA)) {
            ResourceLocation texture = IClientFluidTypeExtensions.of((FluidState)state.getFluidState()).getStillTexture();
            return PerceptionColors.linearRgba(PerceptionColors.spritePalette((TextureAtlasSprite)mc.lambda$new$2(InventoryMenu.BLOCK_ATLAS).apply(texture)));
        }
        long r = 0L;
        long g = 0L;
        long b = 0L;
        int count = 0;
        for (BakedQuad quad : PerceptionColors.quads(state)) {
            int rgb = PerceptionColors.tint(PerceptionColors.spritePalette(quad.getSprite()), state, pos, quad);
            r += (long)(rgb >> 16 & 0xFF);
            g += (long)(rgb >> 8 & 0xFF);
            b += (long)(rgb & 0xFF);
            ++count;
        }
        if (count == 0) {
            return PerceptionColors.linearRgba(state.isFaceSturdy((BlockGetter)mc.level, (BlockPos)pos).col);
        }
        return PerceptionColors.linearRgba((int)(r / (long)count) << 16 | (int)(g / (long)count) << 8 | (int)(b / (long)count));
    }

    private static int entityPalette(Entity entity) {
        Minecraft mc = Minecraft.getInstance();
        if (entity instanceof ItemEntity) {
            ItemEntity item = (ItemEntity)entity;
            BakedModel model = mc.getItemRenderer().onResourceManagerReload(item.getItem(), (Level)mc.level, null, 0);
            return PerceptionColors.linearRgba(PerceptionColors.spritePalette(model.getParticleIcon()));
        }
        ResourceLocation texture = mc.getEntityRenderDispatcher().onResourceManagerReload(entity).getRenderOffset(entity);
        int rgb = TEXTURES.computeIfAbsent(texture, key -> {
            try (InputStream input = mc.getResourceManager().open(key);){
                Integer n;
                block27: {
                    NativeImage image = NativeImage.resizeSubRectTo((InputStream)input);
                    try {
                        n = PerceptionColors.average(image, image.resizeSubRectTo(), image._upload());
                        if (image == null) break block27;
                    }
                    catch (Throwable throwable) {
                        if (image != null) {
                            try {
                                image.close();
                            }
                            catch (Throwable throwable2) {
                                throwable.addSuppressed(throwable2);
                            }
                        }
                        throw throwable;
                    }
                    image.close();
                }
                return n;
            }
            catch (Exception e) {
                AbstractTexture liveTexture = mc.getTextureManager().lambda$reload$6(key);
                if (liveTexture == null) {
                    return 0xB8B8B8;
                }
                try (RenderStateSnapshot ignored = new RenderStateSnapshot();){
                    Integer n;
                    GL15.glBindBuffer((int)35051, (int)0);
                    RenderSystem.bindTexture((int)liveTexture.reset());
                    int width = GL11.glGetTexLevelParameteri((int)3553, (int)0, (int)4096);
                    int height = GL11.glGetTexLevelParameteri((int)3553, (int)0, (int)4097);
                    if (width <= 0 || height <= 0 || width > 1024 || height > 1024) {
                        Integer n2 = 0xB8B8B8;
                        return n2;
                    }
                    try (NativeImage image = new NativeImage(width, height, false);){
                        image.resizeSubRectTo(0, false);
                        n = PerceptionColors.average(image, width, height);
                    }
                    return n;
                }
            }
        });
        return PerceptionColors.linearRgba(rgb);
    }

    private static int spritePalette(TextureAtlasSprite sprite) {
        return SPRITES.computeIfAbsent(sprite, key -> PerceptionColors.average(key.contents().getOriginalImage(), key.contents().width(), key.contents().height()));
    }

    private static int average(NativeImage image, int width, int height) {
        long r = 0L;
        long g = 0L;
        long b = 0L;
        long weight = 0L;
        int step = Math.max(1, Math.max(width, height) / 64);
        for (int y = 0; y < height; y += step) {
            for (int x = 0; x < width; x += step) {
                int abgr = image.resizeSubRectTo(x, y);
                int alpha = abgr >>> 24;
                if (alpha < 32) continue;
                r += (long)(abgr & 0xFF) * (long)alpha;
                g += (long)(abgr >> 8 & 0xFF) * (long)alpha;
                b += (long)(abgr >> 16 & 0xFF) * (long)alpha;
                weight += (long)alpha;
            }
        }
        return weight == 0L ? 0xB8B8B8 : (int)(r / weight) << 16 | (int)(g / weight) << 8 | (int)(b / weight);
    }

    private static int tint(int rgb, BlockState state, BlockPos pos, BakedQuad quad) {
        if (!quad.isTinted()) {
            return rgb;
        }
        int tint = Minecraft.getInstance().getBlockColors().getColoringProperties(state, (BlockAndTintGetter)Minecraft.getInstance().level, pos, quad.getTintIndex());
        if (tint == -1) {
            return rgb;
        }
        return (rgb >> 16 & 0xFF) * (tint >> 16 & 0xFF) / 255 << 16 | (rgb >> 8 & 0xFF) * (tint >> 8 & 0xFF) / 255 << 8 | (rgb & 0xFF) * (tint & 0xFF) / 255;
    }

    private static int blockTexel(BlockState state, BlockPos pos, double x, double y, double z) {
        if (state.isSolidRender()) {
            return -1;
        }
        Vec3 offset = state.getOffset((BlockGetter)Minecraft.getInstance().level, pos);
        Vec3 point = new Vec3(x - (double)pos.setX() - offset.x, y - (double)pos.getY() - offset.y, z - (double)pos.getZ() - offset.z);
        for (BakedQuad quad : HIT_QUADS.computeIfAbsent(new ModelKey(state, state.lambda$getOffset$0(pos)), key -> PerceptionColors.bake(key.state, key.seed))) {
            int rgb = PerceptionColors.triangle(quad, point, 0, 1, 2);
            if (rgb < 0) {
                rgb = PerceptionColors.triangle(quad, point, 0, 2, 3);
            }
            if (rgb < 0) continue;
            return PerceptionColors.tint(rgb, state, pos, quad);
        }
        return -1;
    }

    private static int triangle(BakedQuad quad, Vec3 point, int ia, int ib, int ic) {
        int py;
        double cross;
        double bb;
        Vec3 normal;
        int[] data = quad.getVertices();
        int stride = data.length / 4;
        Vec3 a = PerceptionColors.position(data, ia * stride);
        Vec3 ab = PerceptionColors.position(data, ib * stride).multiply(a);
        Vec3 ac = PerceptionColors.position(data, ic * stride).multiply(a);
        Vec3 ap = point.multiply(a);
        if (Math.abs(ap.lambda$static$0(normal = ab.z(ac))) > 0.008 * normal.length()) {
            return -1;
        }
        double aa = ab.lambda$static$0(ab);
        double determinant = aa * (bb = ac.lambda$static$0(ac)) - (cross = ab.lambda$static$0(ac)) * cross;
        if (determinant < 1.0E-12) {
            return -1;
        }
        double s = (bb * ap.lambda$static$0(ab) - cross * ap.lambda$static$0(ac)) / determinant;
        double t = (aa * ap.lambda$static$0(ac) - cross * ap.lambda$static$0(ab)) / determinant;
        if (s < -0.008 || t < -0.008 || s + t > 1.008) {
            return -1;
        }
        float u = (float)((1.0 - s - t) * (double)PerceptionColors.value(data, ia * stride + 4) + s * (double)PerceptionColors.value(data, ib * stride + 4) + t * (double)PerceptionColors.value(data, ic * stride + 4));
        float v = (float)((1.0 - s - t) * (double)PerceptionColors.value(data, ia * stride + 5) + s * (double)PerceptionColors.value(data, ib * stride + 5) + t * (double)PerceptionColors.value(data, ic * stride + 5));
        TextureAtlasSprite sprite = quad.getSprite();
        if (ANIMATED.computeIfAbsent(sprite, key -> key.contents().getUniqueFrames().limit(2L).count() > 1L).booleanValue()) {
            return -1;
        }
        int px = Math.max(0, Math.min(sprite.contents().width() - 1, (int)((u - sprite.getU0()) / (sprite.getU1() - sprite.getU0()) * (float)sprite.contents().width())));
        int abgr = sprite.getPixelRGBA(0, px, py = Math.max(0, Math.min(sprite.contents().height() - 1, (int)((v - sprite.getV0()) / (sprite.getV1() - sprite.getV0()) * (float)sprite.contents().height()))));
        if (abgr >>> 24 < 32) {
            return -1;
        }
        return (abgr & 0xFF) << 16 | abgr & 0xFF00 | abgr >> 16 & 0xFF;
    }

    private static Vec3 position(int[] data, int at) {
        return new Vec3((double)PerceptionColors.value(data, at), (double)PerceptionColors.value(data, at + 1), (double)PerceptionColors.value(data, at + 2));
    }

    private static float value(int[] data, int at) {
        return Float.intBitsToFloat(data[at]);
    }

    public static int linearRgba(int rgb) {
        int r = PerceptionColors.linear(rgb >> 16 & 0xFF);
        int g = PerceptionColors.linear(rgb >> 8 & 0xFF);
        int b = PerceptionColors.linear(rgb & 0xFF);
        return r << 24 | g << 16 | b << 8 | 0xFF;
    }

    private static int linear(int value) {
        return (int)Math.round(Math.pow((double)value / 255.0, 2.2) * 255.0);
    }

    public static int entityColor(Frame frame, int id) {
        if (id < 1 || id > frame.entities.size()) {
            return -522133249;
        }
        EntitySample entity = frame.entities.get(id - 1);
        return frame.entityCategories ? entity.category : entity.palette;
    }

    public record Frame(int tier, boolean entityCategories, List<EntitySample> entities) {
        public Frame(int tier, List<EntitySample> entities) {
            this(tier, tier == 1, entities);
        }
    }

    public record EntitySample(Entity entity, AABB bounds, int category, int palette) {
    }

    private record ModelKey(BlockState state, long seed) {
    }
}

