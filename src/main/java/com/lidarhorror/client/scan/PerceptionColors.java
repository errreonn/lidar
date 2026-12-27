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
         Minecraft mc = Minecraft.m_91087_();
         List<PerceptionColors.EntitySample> entities = new ArrayList<>();

         for (Entity entity : mc.f_91073_.m_104735_()) {
            if (entity != mc.m_91288_() && !entity.m_20145_() && !(entity.m_20238_(origin) > (range + 4.0) * (range + 4.0))) {
               Vec3 now = entity.m_20182_();
               Vec3 rendered = entity.m_20318_(partialTick);
               AABB bounds = entity.m_20191_().m_82383_(rendered.m_82546_(now)).m_82400_(0.035);
               int category = entity instanceof Mob mob ? (!(entity instanceof Enemy) && mob.m_5448_() != mc.f_91074_ ? 619077887 : -3197953) : -522133249;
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
               if (entity.bounds.m_82393_(x, y, z)) {
                  return linearRgba(renderedRgb);
               }
            }
         }

         Minecraft mc = Minecraft.m_91087_();
         double dx = x - origin.f_82479_;
         double dy = y - origin.f_82480_;
         double dz = z - origin.f_82481_;
         double length = Math.max(0.001, Math.sqrt(dx * dx + dy * dy + dz * dz));
         BLOCK.m_122169_(x + dx / length * 0.006, y + dy / length * 0.006, z + dz / length * 0.006);
         BlockState state = mc.f_91073_.m_8055_(BLOCK);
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
                  if (state.m_60819_().m_205070_(FluidTags.f_13131_)) {
                     return 915144703;
                  }

                  if (state.m_60819_().m_205070_(FluidTags.f_13132_)) {
                     return -8707841;
                  }
               }

               return state.m_204336_(Blocks.ORES) ? 1125779711 : -522133249;
            }
         }
      }
   }

   private static List<BakedQuad> quads(BlockState state) {
      return QUADS.computeIfAbsent(state, key -> bake(key, 42L));
   }

   private static List<BakedQuad> bake(BlockState state, long seed) {
      BakedModel model = Minecraft.m_91087_().m_91289_().m_110910_(state);
      RandomSource random = RandomSource.m_216335_(seed);
      List<BakedQuad> result = new ArrayList<>(model.m_213637_(state, null, random));

      for (Direction face : Direction.values()) {
         random.m_188584_(seed);
         result.addAll(model.m_213637_(state, face, random));
      }

      return result;
   }

   static List<BakedQuad> surfaceQuads(BlockState state, BlockPos pos) {
      return HIT_QUADS.computeIfAbsent(new PerceptionColors.ModelKey(state, state.m_60726_(pos)), key -> bake(key.state, key.seed));
   }

   private static int blockPalette(BlockState state, BlockPos pos, boolean fluid) {
      Minecraft mc = Minecraft.m_91087_();
      if (state.m_60795_()) {
         return -522133249;
      } else if (fluid && state.m_60819_().m_205070_(FluidTags.f_13131_)) {
         return linearRgba(BiomeColors.m_108811_(mc.f_91073_, pos));
      } else if (fluid && state.m_60819_().m_205070_(FluidTags.f_13132_)) {
         ResourceLocation texture = IClientFluidTypeExtensions.of(state.m_60819_()).getStillTexture();
         return linearRgba(spritePalette((TextureAtlasSprite)mc.m_91258_(InventoryMenu.f_39692_).apply(texture)));
      } else {
         long r = 0L;
         long g = 0L;
         long b = 0L;
         int count = 0;

         for (BakedQuad quad : quads(state)) {
            int rgb = tint(spritePalette(quad.m_173410_()), state, pos, quad);
            r += rgb >> 16 & 0xFF;
            g += rgb >> 8 & 0xFF;
            b += rgb & 0xFF;
            count++;
         }

         return count == 0
            ? linearRgba(state.m_284242_(mc.f_91073_, pos).f_283871_)
            : linearRgba((int)(r / count) << 16 | (int)(g / count) << 8 | (int)(b / count));
      }
   }

   private static int entityPalette(Entity entity) {
      Minecraft mc = Minecraft.m_91087_();
      if (entity instanceof ItemEntity item) {
         BakedModel model = mc.m_91291_().m_174264_(item.m_32055_(), mc.f_91073_, null, 0);
         return linearRgba(spritePalette(model.m_6160_()));
      } else {
         ResourceLocation texture = mc.m_91290_().m_114382_(entity).m_5478_(entity);
         int rgb = TEXTURES.computeIfAbsent(texture, key -> {
            try {
               Integer var20;
               try (InputStream input = mc.m_91098_().m_215595_(key)) {
                  NativeImage image = NativeImage.m_85058_(input);

                  try {
                     var20 = average(image, image.m_84982_(), image.m_85084_());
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
               AbstractTexture liveTexture = mc.m_91097_().m_118506_(key);
               if (liveTexture == null) {
                  return 12105912;
               } else {
                  Integer var8;
                  try (RenderStateSnapshot ignored = new RenderStateSnapshot()) {
                     GL15.glBindBuffer(35051, 0);
                     RenderSystem.bindTexture(liveTexture.m_117963_());
                     int width = GL11.glGetTexLevelParameteri(3553, 0, 4096);
                     int height = GL11.glGetTexLevelParameteri(3553, 0, 4097);
                     if (width <= 0 || height <= 0 || width > 1024 || height > 1024) {
                        return 12105912;
                     }

                     NativeImage image = new NativeImage(width, height, false);

                     try {
                        image.m_85045_(0, false);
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
      return SPRITES.computeIfAbsent(sprite, key -> average(key.m_245424_().getOriginalImage(), key.m_245424_().m_246492_(), key.m_245424_().m_245330_()));
   }

   private static int average(NativeImage image, int width, int height) {
      long r = 0L;
      long g = 0L;
      long b = 0L;
      long weight = 0L;
      int step = Math.max(1, Math.max(width, height) / 64);

      for (int y = 0; y < height; y += step) {
         for (int x = 0; x < width; x += step) {
            int abgr = image.m_84985_(x, y);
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
      if (!quad.m_111304_()) {
         return rgb;
      } else {
         int tint = Minecraft.m_91087_().m_91298_().m_92577_(state, Minecraft.m_91087_().f_91073_, pos, quad.m_111305_());
         return tint == -1
            ? rgb
            : (rgb >> 16 & 0xFF) * (tint >> 16 & 0xFF) / 255 << 16 | (rgb >> 8 & 0xFF) * (tint >> 8 & 0xFF) / 255 << 8 | (rgb & 0xFF) * (tint & 0xFF) / 255;
      }
   }

   private static int blockTexel(BlockState state, BlockPos pos, double x, double y, double z) {
      if (state.m_60795_()) {
         return -1;
      } else {
         Vec3 offset = state.m_60824_(Minecraft.m_91087_().f_91073_, pos);
         Vec3 point = new Vec3(x - pos.m_123341_() - offset.f_82479_, y - pos.m_123342_() - offset.f_82480_, z - pos.m_123343_() - offset.f_82481_);

         for (BakedQuad quad : HIT_QUADS.computeIfAbsent(new PerceptionColors.ModelKey(state, state.m_60726_(pos)), key -> bake(key.state, key.seed))) {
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
      int[] data = quad.m_111303_();
      int stride = data.length / 4;
      Vec3 a = position(data, ia * stride);
      Vec3 ab = position(data, ib * stride).m_82546_(a);
      Vec3 ac = position(data, ic * stride).m_82546_(a);
      Vec3 ap = point.m_82546_(a);
      Vec3 normal = ab.m_82537_(ac);
      if (Math.abs(ap.m_82526_(normal)) > 0.008 * normal.m_82553_()) {
         return -1;
      } else {
         double aa = ab.m_82526_(ab);
         double bb = ac.m_82526_(ac);
         double cross = ab.m_82526_(ac);
         double determinant = aa * bb - cross * cross;
         if (determinant < 1.0E-12) {
            return -1;
         } else {
            double s = (bb * ap.m_82526_(ab) - cross * ap.m_82526_(ac)) / determinant;
            double t = (aa * ap.m_82526_(ac) - cross * ap.m_82526_(ab)) / determinant;
            if (!(s < -0.008) && !(t < -0.008) && !(s + t > 1.008)) {
               float u = (float)((1.0 - s - t) * value(data, ia * stride + 4) + s * value(data, ib * stride + 4) + t * value(data, ic * stride + 4));
               float v = (float)((1.0 - s - t) * value(data, ia * stride + 5) + s * value(data, ib * stride + 5) + t * value(data, ic * stride + 5));
               TextureAtlasSprite sprite = quad.m_173410_();
               if (ANIMATED.computeIfAbsent(sprite, key -> key.m_245424_().m_245638_().limit(2L).count() > 1L)) {
                  return -1;
               } else {
                  int px = Math.max(
                     0,
                     Math.min(
                        sprite.m_245424_().m_246492_() - 1,
                        (int)((u - sprite.m_118409_()) / (sprite.m_118410_() - sprite.m_118409_()) * sprite.m_245424_().m_246492_())
                     )
                  );
                  int py = Math.max(
                     0,
                     Math.min(
                        sprite.m_245424_().m_245330_() - 1,
                        (int)((v - sprite.m_118411_()) / (sprite.m_118412_() - sprite.m_118411_()) * sprite.m_245424_().m_245330_())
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
