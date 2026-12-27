package com.lidarhorror.client.scan;

import com.lidarhorror.client.LidarClient;
import com.lidarhorror.client.horror.HitAftermath;
import com.lidarhorror.client.render.RenderStateSnapshot;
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
import java.util.Map.Entry;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.BiomeColors;
import net.minecraft.client.renderer.block.model.BakedQuad;
import net.minecraft.client.renderer.texture.AbstractTexture;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.BlockPos.MutableBlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.FluidTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.inventory.InventoryMenu;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.client.extensions.common.IClientFluidTypeExtensions;
import net.minecraftforge.common.Tags.Blocks;
import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL15;

public class PerceptionColors {
   public static final int FRIENDLY = 619077887;
   public static final int HOSTILE = -3197953;
   public static final int WATER = 915144703;
   public static final int LAVA = -8707841;
   public static final int ORE = 1125779711;
   private static final Map<BlockState, List<BakedQuad>> QUADS = new IdentityHashMap<>();
   private static final Map<TextureAtlasSprite, Integer> SPRITES = new IdentityHashMap<>();
   private static final Map<ResourceLocation, Integer> TEXTURES = new HashMap<>();
   private static final Map<TextureAtlasSprite, Boolean> ANIMATED = new IdentityHashMap<>();
   private static final Map<PerceptionColors.ModelKey, List<BakedQuad>> HIT_QUADS = new LinkedHashMap<PerceptionColors.ModelKey, List<BakedQuad>>(
      128, 0.75F, true
   ) {
      @Override
      protected boolean removeEldestEntry(Entry<PerceptionColors.ModelKey, List<BakedQuad>> entry) {
         return this.size() > 4096;
      }
   };
   private static final MutableBlockPos BLOCK = new MutableBlockPos();

   public static void reload() {
      QUADS.clear();
      HIT_QUADS.clear();
      SPRITES.clear();
      TEXTURES.clear();
      ANIMATED.clear();
      SurfaceOwnership.reload();
   }

   public static PerceptionColors.Frame capture(UpgradeLevels upgrades, float partialTick, Vec3 origin, double range) {
      int tier = upgrades.perception();
      if (tier == 0 && !LidarClient.INSTANCE.isSphereScan() && !HitAftermath.redirecting()) {
         return new PerceptionColors.Frame(0, List.of());
      } else {
         Minecraft mc = Minecraft.getInstance();
         List<PerceptionColors.EntitySample> entities = new ArrayList<>();

         for (Entity entity : mc.level.entitiesForRendering()) {
            if (entity != mc.getCameraEntity() && !entity.isInvisible() && !(entity.distanceToSqr(origin) > (range + 4.0) * (range + 4.0))) {
               Vec3 now = entity.position();
               Vec3 rendered = entity.getPosition(partialTick);
               AABB bounds = entity.getBoundingBox().move(rendered.subtract(now)).inflate(0.035);
               int category = entity instanceof Mob mob ? (!(entity instanceof Enemy) && mob.getTarget() != mc.player ? 619077887 : -3197953) : -522133249;
               int palette = tier == 2 && !upgrades.entityCategories() ? entityPalette(entity) : category;
               entities.add(new PerceptionColors.EntitySample(entity, bounds, category, palette));
            }
         }

         return new PerceptionColors.Frame(tier, upgrades.entityCategories(), entities);
      }
   }

   public static int resolve(PerceptionColors.Frame frame, Vec3 origin, double x, double y, double z, int renderedRgb) {
      if (frame.tier == 0) {
         return -522133249;
      } else {
         if (frame.tier == 3) {
            for (PerceptionColors.EntitySample entity : frame.entities) {
               if (entity.bounds.contains(x, y, z)) {
                  return linearRgba(renderedRgb);
               }
            }
         }

         Minecraft mc = Minecraft.getInstance();
         double dx = x - origin.x;
         double dy = y - origin.y;
         double dz = z - origin.z;
         double length = Math.max(0.001, Math.sqrt(dx * dx + dy * dy + dz * dz));
         BLOCK.set(x + dx / length * 0.006, y + dy / length * 0.006, z + dz / length * 0.006);
         BlockState state = mc.level.getBlockState(BLOCK);
         if (frame.tier != 1 && frame.tier != 2) {
            int texel = blockTexel(state, BLOCK, x, y, z);
            return linearRgba(texel < 0 ? renderedRgb : texel);
         } else {
            SurfaceOwnership.Match owner = SurfaceOwnership.resolve(state, BLOCK, x, y, z, frame.tier == 2);
            state = owner.state();
            if (frame.tier == 2) {
               return blockPalette(state, owner.pos(), owner.fluid());
            } else {
               if (owner.fluid()) {
                  if (state.getFluidState().is(FluidTags.WATER)) {
                     return 915144703;
                  }

                  if (state.getFluidState().is(FluidTags.LAVA)) {
                     return -8707841;
                  }
               }

               return state.is(Blocks.ORES) ? 1125779711 : -522133249;
            }
         }
      }
   }

   private static List<BakedQuad> quads(BlockState state) {
      return QUADS.computeIfAbsent(state, key -> bake(key, 42L));
   }

   private static List<BakedQuad> bake(BlockState state, long seed) {
      BakedModel model = Minecraft.getInstance().getBlockRenderer().getBlockModel(state);
      RandomSource random = RandomSource.create(seed);
      List<BakedQuad> result = new ArrayList<>(model.getQuads(state, null, random));

      for (Direction face : Direction.values()) {
         random.setSeed(seed);
         result.addAll(model.getQuads(state, face, random));
      }

      return result;
   }

   static List<BakedQuad> surfaceQuads(BlockState state, BlockPos pos) {
      return HIT_QUADS.computeIfAbsent(new PerceptionColors.ModelKey(state, state.getSeed(pos)), key -> bake(key.state, key.seed));
   }

   private static int blockPalette(BlockState state, BlockPos pos, boolean fluid) {
      Minecraft mc = Minecraft.getInstance();
      if (state.isAir()) {
         return -522133249;
      } else if (fluid && state.getFluidState().is(FluidTags.WATER)) {
         return linearRgba(BiomeColors.getAverageWaterColor(mc.level, pos));
      } else if (fluid && state.getFluidState().is(FluidTags.LAVA)) {
         ResourceLocation texture = IClientFluidTypeExtensions.of(state.getFluidState()).getStillTexture();
         return linearRgba(spritePalette((TextureAtlasSprite)mc.getTextureAtlas(InventoryMenu.BLOCK_ATLAS).apply(texture)));
      } else {
         long r = 0L;
         long g = 0L;
         long b = 0L;
         int count = 0;

         for (BakedQuad quad : quads(state)) {
            int rgb = tint(spritePalette(quad.getSprite()), state, pos, quad);
            r += rgb >> 16 & 0xFF;
            g += rgb >> 8 & 0xFF;
            b += rgb & 0xFF;
            count++;
         }

         return count == 0
            ? linearRgba(state.getMapColor(mc.level, pos).col)
            : linearRgba((int)(r / count) << 16 | (int)(g / count) << 8 | (int)(b / count));
      }
   }

   private static int entityPalette(Entity entity) {
      Minecraft mc = Minecraft.getInstance();
      if (entity instanceof ItemEntity item) {
         BakedModel model = mc.getItemRenderer().getModel(item.getItem(), mc.level, null, 0);
         return linearRgba(spritePalette(model.getParticleIcon()));
      } else {
         ResourceLocation texture = mc.getEntityRenderDispatcher().getRenderer(entity).getTextureLocation(entity);
         int rgb = TEXTURES.computeIfAbsent(texture, key -> {
            try {
               Integer var20;
               try (InputStream input = mc.getResourceManager().open(key)) {
                  NativeImage image = NativeImage.read(input);

                  try {
                     var20 = average(image, image.getWidth(), image.getHeight());
                  } catch (Throwable var16) {
                     if (image != null) {
                        try {
                           image.close();
                        } catch (Throwable var14) {
                           var16.addSuppressed(var14);
                        }
                     }

                     throw var16;
                  }

                  if (image != null) {
                     image.close();
                  }
               }

               return var20;
            } catch (Exception var18) {
               AbstractTexture liveTexture = mc.getTextureManager().getTexture(key);
               if (liveTexture == null) {
                  return 12105912;
               } else {
                  Integer var8;
                  try (RenderStateSnapshot ignored = new RenderStateSnapshot()) {
                     GL15.glBindBuffer(35051, 0);
                     RenderSystem.bindTexture(liveTexture.getId());
                     int width = GL11.glGetTexLevelParameteri(3553, 0, 4096);
                     int height = GL11.glGetTexLevelParameteri(3553, 0, 4097);
                     if (width <= 0 || height <= 0 || width > 1024 || height > 1024) {
                        return 12105912;
                     }

                     NativeImage image = new NativeImage(width, height, false);

                     try {
                        image.downloadTexture(0, false);
                        var8 = average(image, width, height);
                     } catch (Throwable var12) {
                        try {
                           image.close();
                        } catch (Throwable var11) {
                           var12.addSuppressed(var11);
                        }

                        throw var12;
                     }

                     image.close();
                  }

                  return var8;
               }
            }
         });
         return linearRgba(rgb);
      }
   }

   private static int spritePalette(TextureAtlasSprite sprite) {
      return SPRITES.computeIfAbsent(sprite, key -> average(key.contents().getOriginalImage(), key.contents().width(), key.contents().height()));
   }

   private static int average(NativeImage image, int width, int height) {
      long r = 0L;
      long g = 0L;
      long b = 0L;
      long weight = 0L;
      int step = Math.max(1, Math.max(width, height) / 64);

      for (int y = 0; y < height; y += step) {
         for (int x = 0; x < width; x += step) {
            int abgr = image.getPixelRGBA(x, y);
            int alpha = abgr >>> 24;
            if (alpha >= 32) {
               r += (long)(abgr & 0xFF) * alpha;
               g += (long)(abgr >> 8 & 0xFF) * alpha;
               b += (long)(abgr >> 16 & 0xFF) * alpha;
               weight += alpha;
            }
         }
      }

      return weight == 0L ? 12105912 : (int)(r / weight) << 16 | (int)(g / weight) << 8 | (int)(b / weight);
   }

   private static int tint(int rgb, BlockState state, BlockPos pos, BakedQuad quad) {
      if (!quad.isTinted()) {
         return rgb;
      } else {
         int tint = Minecraft.getInstance().getBlockColors().getColor(state, Minecraft.getInstance().level, pos, quad.getTintIndex());
         return tint == -1
            ? rgb
            : (rgb >> 16 & 0xFF) * (tint >> 16 & 0xFF) / 255 << 16 | (rgb >> 8 & 0xFF) * (tint >> 8 & 0xFF) / 255 << 8 | (rgb & 0xFF) * (tint & 0xFF) / 255;
      }
   }

   private static int blockTexel(BlockState state, BlockPos pos, double x, double y, double z) {
      if (state.isAir()) {
         return -1;
      } else {
         Vec3 offset = state.getOffset(Minecraft.getInstance().level, pos);
         Vec3 point = new Vec3(x - pos.getX() - offset.x, y - pos.getY() - offset.y, z - pos.getZ() - offset.z);

         for (BakedQuad quad : HIT_QUADS.computeIfAbsent(new PerceptionColors.ModelKey(state, state.getSeed(pos)), key -> bake(key.state, key.seed))) {
            int rgb = triangle(quad, point, 0, 1, 2);
            if (rgb < 0) {
               rgb = triangle(quad, point, 0, 2, 3);
            }

            if (rgb >= 0) {
               return tint(rgb, state, pos, quad);
            }
         }

         return -1;
      }
   }

   private static int triangle(BakedQuad quad, Vec3 point, int ia, int ib, int ic) {
      int[] data = quad.getVertices();
      int stride = data.length / 4;
      Vec3 a = position(data, ia * stride);
      Vec3 ab = position(data, ib * stride).subtract(a);
      Vec3 ac = position(data, ic * stride).subtract(a);
      Vec3 ap = point.subtract(a);
      Vec3 normal = ab.cross(ac);
      if (Math.abs(ap.dot(normal)) > 0.008 * normal.length()) {
         return -1;
      } else {
         double aa = ab.dot(ab);
         double bb = ac.dot(ac);
         double cross = ab.dot(ac);
         double determinant = aa * bb - cross * cross;
         if (determinant < 1.0E-12) {
            return -1;
         } else {
            double s = (bb * ap.dot(ab) - cross * ap.dot(ac)) / determinant;
            double t = (aa * ap.dot(ac) - cross * ap.dot(ab)) / determinant;
            if (!(s < -0.008) && !(t < -0.008) && !(s + t > 1.008)) {
               float u = (float)((1.0 - s - t) * value(data, ia * stride + 4) + s * value(data, ib * stride + 4) + t * value(data, ic * stride + 4));
               float v = (float)((1.0 - s - t) * value(data, ia * stride + 5) + s * value(data, ib * stride + 5) + t * value(data, ic * stride + 5));
               TextureAtlasSprite sprite = quad.getSprite();
               if (ANIMATED.computeIfAbsent(sprite, key -> key.contents().getUniqueFrames().limit(2L).count() > 1L)) {
                  return -1;
               } else {
                  int px = Math.max(
                     0,
                     Math.min(
                        sprite.contents().width() - 1,
                        (int)((u - sprite.getU0()) / (sprite.getU1() - sprite.getU0()) * sprite.contents().width())
                     )
                  );
                  int py = Math.max(
                     0,
                     Math.min(
                        sprite.contents().height() - 1,
                        (int)((v - sprite.getV0()) / (sprite.getV1() - sprite.getV0()) * sprite.contents().height())
                     )
                  );
                  int abgr = sprite.getPixelRGBA(0, px, py);
                  return abgr >>> 24 < 32 ? -1 : (abgr & 0xFF) << 16 | abgr & 0xFF00 | abgr >> 16 & 0xFF;
               }
            } else {
               return -1;
            }
         }
      }
   }

   private static Vec3 position(int[] data, int at) {
      return new Vec3(value(data, at), value(data, at + 1), value(data, at + 2));
   }

   private static float value(int[] data, int at) {
      return Float.intBitsToFloat(data[at]);
   }

   public static int linearRgba(int rgb) {
      int r = linear(rgb >> 16 & 0xFF);
      int g = linear(rgb >> 8 & 0xFF);
      int b = linear(rgb & 0xFF);
      return r << 24 | g << 16 | b << 8 | 0xFF;
   }

   private static int linear(int value) {
      return (int)Math.round(Math.pow(value / 255.0, 2.2) * 255.0);
   }

   public static int entityColor(PerceptionColors.Frame frame, int id) {
      if (id >= 1 && id <= frame.entities.size()) {
         PerceptionColors.EntitySample entity = frame.entities.get(id - 1);
         return frame.entityCategories ? entity.category : entity.palette;
      } else {
         return -522133249;
      }
   }

   public record EntitySample(Entity entity, AABB bounds, int category, int palette) {
   }

   public record Frame(int tier, boolean entityCategories, List<PerceptionColors.EntitySample> entities) {
      public Frame(int tier, List<PerceptionColors.EntitySample> entities) {
         this(tier, tier == 1, entities);
      }
   }

   private record ModelKey(BlockState state, long seed) {
   }
}
