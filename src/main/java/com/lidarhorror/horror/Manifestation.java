package com.lidarhorror.horror;

public record Manifestation(int id, ManifestationForm form, double x, double y, double z, float yaw, float height, int durationTicks, long seed, float density) {
   public static final float FULL_HEIGHT = 4.65F;
   public static final float MIN_EXPOSURE = 1.9F;

   public Manifestation(int id, ManifestationForm form, double x, double y, double z, float yaw, float height, int durationTicks, long seed, float density) {
      if (id < 1
         || id > 1000000
         || form == null
         || !Double.isFinite(x)
         || !Double.isFinite(y)
         || !Double.isFinite(z)
         || Math.abs(x) > 3.0E7
         || Math.abs(z) > 3.0E7
         || Math.abs(y) > 4096.0
         || !Float.isFinite(yaw)
         || !Float.isFinite(height)
         || height < 0.35F
         || height > 5.0F
         || durationTicks < 1
         || durationTicks > 2400
         || !Float.isFinite(density)
         || density < 0.0F
         || density > 1.0F) {
         throw new IllegalArgumentException("Invalid manifestation");
      } else if (form.fullBody() && height < 1.9F) {
         throw new IllegalArgumentException("Creature needs two-block clearance");
      } else {
         this.id = id;
         this.form = form;
         this.x = x;
         this.y = y;
         this.z = z;
         this.yaw = yaw;
         this.height = height;
         this.durationTicks = durationTicks;
         this.seed = seed;
         this.density = density;
      }
   }

   public float meshHeight() {
      return this.form.fullBody() ? 4.65F : this.height;
   }

   public double modelOffsetY() {
      return this.form.fullBody() && this.form != ManifestationForm.CEILING ? this.height - 4.65F : 0.0;
   }

   public double clipBottom() {
      return this.form.fullBody() && this.form != ManifestationForm.FACE ? this.y : -4096.0;
   }

   public double clipTop() {
      return this.form.fullBody() ? this.y + this.height : 4096.0;
   }
}
