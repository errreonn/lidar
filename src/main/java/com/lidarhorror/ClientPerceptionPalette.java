package com.lidarhorror;

import com.mojang.blaze3d.platform.NativeImage;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.block.dispatch.BlockStateModelPart;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.client.resources.model.geometry.BakedQuad;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.resources.Identifier;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

/** Old perception-card behavior, using Forge 26.4's block-state model API. */
public final class ClientPerceptionPalette {
    private static final Map<TextureAtlasSprite, Integer> SPRITE_PALETTES = new LinkedHashMap<>(128, 0.75f, true) {
        @Override
        protected boolean removeEldestEntry(Map.Entry<TextureAtlasSprite, Integer> eldest) {
            return size() > 4096;
        }
    };
    private static final Map<Integer, Identifier> ENTITY_TEXTURE_IDS = new LinkedHashMap<>(128, 0.75f, true) {
        @Override
        protected boolean removeEldestEntry(Map.Entry<Integer, Identifier> eldest) {
            return size() > 256;
        }
    };
    private static final Map<Identifier, EntityTexture> ENTITY_TEXTURES = new LinkedHashMap<>(128, 0.75f, true) {
        @Override
        protected boolean removeEldestEntry(Map.Entry<Identifier, EntityTexture> eldest) {
            return size() > 128;
        }
    };
    private static final Map<PaletteKey, List<BakedQuad>> BLOCK_QUADS = new LinkedHashMap<>(128, 0.75f, true) {
        @Override
        protected boolean removeEldestEntry(Map.Entry<PaletteKey, List<BakedQuad>> eldest) {
            return size() > 4096;
        }
    };
    private static final Map<PaletteKey, Integer> BLOCK_PALETTES = new LinkedHashMap<>(256, 0.75f, true) {
        @Override
        protected boolean removeEldestEntry(Map.Entry<PaletteKey, Integer> eldest) {
            return size() > 4096;
        }
    };

    private ClientPerceptionPalette() { }

    public static int color(Minecraft minecraft, Vec3 point, String category, int entityId, int tier) {
        if (tier <= 0) return 0xFFE6F7FF;
        if (tier == 1) return categoryColor(category);
        if (entityId >= 0) {
            EntityTexture texture = entityTexture(minecraft, entityId);
            if (texture == null) return categoryColor(category);
            if (tier == 2) return texture.palette();
            var entity = minecraft.level.getEntity(entityId);
            if (entity == null) return texture.palette();
            var bounds = entity.getBoundingBox();
            double width = Math.max(0.001, bounds.getXsize());
            double height = Math.max(0.001, bounds.getYsize());
            int x = clamp((int) ((point.x - bounds.minX) / width * texture.width()), 0, texture.width() - 1);
            int y = clamp((int) ((1.0 - (point.y - bounds.minY) / height) * texture.height()), 0, texture.height() - 1);
            int abgr = texture.pixels()[y * texture.width() + x];
            if ((abgr >>> 24) >= 32) return 0xFF000000 | (abgr & 255) << 16 | (abgr >> 8 & 255) << 8 | (abgr >> 16 & 255);
            return texture.palette();
        }
        BlockPos pos = BlockPos.containing(point);
        BlockState state = minecraft.level.getBlockState(pos);
        if (state.getFluidState().isEmpty()) {
            if (tier == 2) return blockPalette(minecraft, state, pos);
            int sampled = surfaceTexel(minecraft, state, pos, point);
            if (sampled != -1) return sampled;
        }
        return categoryColor(category);
    }

    @SuppressWarnings({"rawtypes", "unchecked"})
    private static EntityTexture entityTexture(Minecraft minecraft, int entityId) {
        Identifier cachedId = ENTITY_TEXTURE_IDS.get(entityId);
        if (cachedId != null) {
            EntityTexture cachedTexture = ENTITY_TEXTURES.get(cachedId);
            if (cachedTexture != null) return cachedTexture;
            ENTITY_TEXTURE_IDS.remove(entityId);
        }
        var entity = minecraft.level.getEntity(entityId);
        if (entity == null) return null;
        EntityRenderer renderer = minecraft.getEntityRenderDispatcher().getRenderer(entity);
        if (!(renderer instanceof LivingEntityRenderer livingRenderer)) return null;
        LivingEntityRenderState state = (LivingEntityRenderState) livingRenderer.createRenderState();
        livingRenderer.extractRenderState(entity, state, 0.0F);
        Identifier texture = livingRenderer.getTextureLocation(state);
        ENTITY_TEXTURE_IDS.put(entityId, texture);
        return ENTITY_TEXTURES.computeIfAbsent(texture, id -> {
            var resource = minecraft.getResourceManager().getResource(id).orElse(null);
            if (resource == null) return EntityTexture.EMPTY;
            try (InputStream input = resource.open(); NativeImage image = NativeImage.read(input)) {
                long red = 0, green = 0, blue = 0, alphaTotal = 0;
                int[] pixels = image.getPixelsABGR();
                int step = Math.max(1, Math.max(image.getWidth(), image.getHeight()) / 64);
                for (int y = 0; y < image.getHeight(); y += step) {
                    for (int x = 0; x < image.getWidth(); x += step) {
                        int abgr = image.getPixel(x, y);
                        int alpha = abgr >>> 24;
                        if (alpha < 32) continue;
                        red += (long) (abgr & 255) * alpha;
                        green += (long) (abgr >> 8 & 255) * alpha;
                        blue += (long) (abgr >> 16 & 255) * alpha;
                        alphaTotal += alpha;
                    }
                }
                int palette = alphaTotal == 0 ? 0xFFB7C7D6 : 0xFF000000
                    | (int) (red / alphaTotal) << 16 | (int) (green / alphaTotal) << 8 | (int) (blue / alphaTotal);
                return new EntityTexture(image.getWidth(), image.getHeight(), pixels, palette);
            } catch (Exception ignored) {
                return EntityTexture.EMPTY;
            }
        });
    }

    private static int categoryColor(String category) {
        return switch (category) {
            case "peaceful" -> 0xFF45D66B;
            case "dangerous" -> 0xFFFFCF38;
            case "ore" -> 0xFFFF8B32;
            case "water" -> 0xFF4A9DFF;
            case "lava" -> 0xFFFF672B;
            default -> 0xFFB7C7D6;
        };
    }

    private static int blockPalette(Minecraft minecraft, BlockState state, BlockPos pos) {
        PaletteKey key = new PaletteKey(state, pos.asLong());
        Integer cached = BLOCK_PALETTES.get(key);
        if (cached != null) return cached;
        long red = 0, green = 0, blue = 0;
        int samples = 0;
        for (BakedQuad quad : quads(minecraft, state, pos)) {
            if (quad.materialInfo() == null) continue;
            int color = spritePalette(quad.materialInfo().sprite());
            int tintIndex = quad.materialInfo().tintIndex();
            if (tintIndex >= 0) {
                var tint = minecraft.getBlockColors().getTintSource(state, tintIndex);
                if (tint != null) color = tint(color, tint.colorInWorld(state, minecraft.level, pos));
            }
            red += color >> 16 & 255;
            green += color >> 8 & 255;
            blue += color & 255;
            samples++;
        }
        int color = samples == 0 ? state.getMapColor(minecraft.level, pos).col
            : 0xFF000000 | (int) (red / samples) << 16 | (int) (green / samples) << 8 | (int) (blue / samples);
        BLOCK_PALETTES.put(key, color);
        return color;
    }

    private static int spritePalette(TextureAtlasSprite sprite) {
        return SPRITE_PALETTES.computeIfAbsent(sprite, texture -> {
            NativeImage image = texture.contents().getOriginalImage();
            long red = 0, green = 0, blue = 0;
            int samples = 0;
            int step = Math.max(1, Math.max(image.getWidth(), image.getHeight()) / 64);
            long alphaTotal = 0;
            for (int y = 0; y < image.getHeight(); y += step) {
                for (int x = 0; x < image.getWidth(); x += step) {
                    int abgr = texture.getPixelRGBA(0, x, y);
                    int alpha = abgr >>> 24;
                    if (alpha < 32) continue;
                    red += (long) (abgr & 255) * alpha;
                    green += (long) (abgr >> 8 & 255) * alpha;
                    blue += (long) (abgr >> 16 & 255) * alpha;
                    alphaTotal += alpha;
                    samples++;
                }
            }
            return alphaTotal == 0 ? 0xFFB7C7D6
                : 0xFF000000 | (int) (red / alphaTotal) << 16 | (int) (green / alphaTotal) << 8 | (int) (blue / alphaTotal);
        });
    }

    private static int surfaceTexel(Minecraft minecraft, BlockState state, BlockPos pos, Vec3 worldPoint) {
        Vec3 point = worldPoint.subtract(pos.getX(), pos.getY(), pos.getZ()).subtract(state.getOffset(pos));
        for (BakedQuad quad : quads(minecraft, state, pos)) {
            if (quad.materialInfo() == null) continue;
            int color = triangleTexel(quad, point, 0, 1, 2);
            if (color == -1) color = triangleTexel(quad, point, 0, 2, 3);
            if (color == -1) continue;
            int tintIndex = quad.materialInfo().tintIndex();
            if (tintIndex >= 0) {
                var tint = minecraft.getBlockColors().getTintSource(state, tintIndex);
                if (tint != null) color = tint(color, tint.colorInWorld(state, minecraft.level, pos));
            }
            return color;
        }
        return -1;
    }

    private static int triangleTexel(BakedQuad quad, Vec3 point, int ia, int ib, int ic) {
        Vec3 a = vec(quad.position(ia));
        Vec3 b = vec(quad.position(ib));
        Vec3 c = vec(quad.position(ic));
        Vec3 ab = b.subtract(a);
        Vec3 ac = c.subtract(a);
        Vec3 ap = point.subtract(a);
        Vec3 normal = ab.cross(ac);
        double normalLength = normal.length();
        if (normalLength < 1.0e-8 || Math.abs(ap.dot(normal)) > 0.008 * normalLength) return -1;
        double d00 = ab.dot(ab), d01 = ab.dot(ac), d11 = ac.dot(ac);
        double d20 = ap.dot(ab), d21 = ap.dot(ac);
        double denominator = d00 * d11 - d01 * d01;
        if (Math.abs(denominator) < 1.0e-12) return -1;
        double v = (d11 * d20 - d01 * d21) / denominator;
        double w = (d00 * d21 - d01 * d20) / denominator;
        double u = 1.0 - v - w;
        if (u < -0.008 || v < -0.008 || w < -0.008) return -1;
        float textureU = (float) (u * uvU(quad.packedUV(ia)) + v * uvU(quad.packedUV(ib)) + w * uvU(quad.packedUV(ic)));
        float textureV = (float) (u * uvV(quad.packedUV(ia)) + v * uvV(quad.packedUV(ib)) + w * uvV(quad.packedUV(ic)));
        TextureAtlasSprite sprite = quad.materialInfo().sprite();
        int x = clamp((int) ((textureU - sprite.getU0()) / (sprite.getU1() - sprite.getU0()) * sprite.contents().width()), 0, sprite.contents().width() - 1);
        int y = clamp((int) ((textureV - sprite.getV0()) / (sprite.getV1() - sprite.getV0()) * sprite.contents().height()), 0, sprite.contents().height() - 1);
        int abgr = sprite.getPixelRGBA(0, x, y);
        if ((abgr >>> 24) < 32) return -1;
        return 0xFF000000 | (abgr & 255) << 16 | (abgr >> 8 & 255) << 8 | (abgr >> 16 & 255);
    }

    private static List<BakedQuad> quads(Minecraft minecraft, BlockState state, BlockPos pos) {
        PaletteKey key = new PaletteKey(state, pos.asLong());
        List<BakedQuad> cached = BLOCK_QUADS.get(key);
        if (cached != null) return cached;
        List<BlockStateModelPart> parts = new ArrayList<>();
        minecraft.getModelManager().getBlockStateModelSet().get(state).collectParts(RandomSource.create(state.getSeed(pos)), parts);
        List<BakedQuad> result = new ArrayList<>();
        for (BlockStateModelPart part : parts) {
            result.addAll(part.getQuads(null));
            for (Direction direction : Direction.values()) result.addAll(part.getQuads(direction));
        }
        List<BakedQuad> immutable = List.copyOf(result);
        BLOCK_QUADS.put(key, immutable);
        return immutable;
    }

    private static int tint(int color, int tint) {
        return 0xFF000000 | ((color >> 16 & 255) * (tint >> 16 & 255) / 255) << 16
            | ((color >> 8 & 255) * (tint >> 8 & 255) / 255) << 8
            | (color & 255) * (tint & 255) / 255;
    }

    private static Vec3 vec(org.joml.Vector3fc value) {
        return new Vec3(value.x(), value.y(), value.z());
    }

    private static float uvU(long packed) { return Float.intBitsToFloat((int) packed); }
    private static float uvV(long packed) { return Float.intBitsToFloat((int) (packed >>> 32)); }
    private static int clamp(int value, int min, int max) { return Math.max(min, Math.min(max, value)); }

    private record PaletteKey(BlockState state, long position) { }
    private record EntityTexture(int width, int height, int[] pixels, int palette) {
        private static final EntityTexture EMPTY = new EntityTexture(1, 1, new int[]{0}, 0xFFB7C7D6);
    }
}
