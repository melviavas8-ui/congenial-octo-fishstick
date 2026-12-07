package klodovka.daamky.client.modules.impl.render.music;

import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;

/**
 * Timed lyric line rendered as a 3D billboard around the player.
 */
public final class LyricParticle3D {
   private static final float VAPORIZE_START = 0.64F;
   private static final float REMNANT = 0.55F;

   private final String text;
   private final Vec3 basePosition;
   private final long spawnTimeMs;
   private final long durationMs;
   private final float floatHeight;
   private final float tiltSign;
   private final float hueSeed = (float) Math.random();
   private final String animationMode;

   private float aAlpha = 1.0F;
   private float aGlow = 1.0F;
   private float aScale = 1.0F;
   private float aTilt = 0.0F;
   private float aOffX = 0.0F;
   private double aOffY = 0.0;

   public LyricParticle3D(
      String text,
      Vec3 basePosition,
      long spawnTimeMs,
      long durationMs,
      float floatHeight,
      float tiltSign,
      String animationMode
   ) {
      this.text = text;
      this.basePosition = basePosition;
      this.spawnTimeMs = spawnTimeMs;
      this.durationMs = Math.max(400L, durationMs);
      this.floatHeight = floatHeight;
      this.tiltSign = tiltSign;
      this.animationMode = animationMode == null ? "Fade" : animationMode;
   }

   public boolean isDead(long now, long afterglowMs) {
      return now - this.spawnTimeMs > this.durationMs + afterglowMs;
   }

   public void computeAnim(long now) {
      float t = Mth.clamp((now - this.spawnTimeMs) / (float) this.durationMs, 0.0F, 1.0F);

      this.aOffY = Math.sin(t * Math.PI) * this.floatHeight;
      this.aOffX = 0.0F;
      this.aTilt = 0.0F;
      this.aScale = 1.0F;
      this.aAlpha = 1.0F;
      this.aGlow = 1.0F;

      switch (this.animationMode) {
         case "Vaporize" -> {
            if (t < 0.15F) {
               float in = t / 0.15F;
               this.aAlpha = in;
               this.aScale = 0.7F + 0.3F * in;
            } else if (t > VAPORIZE_START) {
               float out = (t - VAPORIZE_START) / (1.0F - VAPORIZE_START);
               this.aAlpha = 1.0F - out;
               this.aScale = 1.0F + out * 0.35F;
               this.aGlow = 1.0F - out * (1.0F - REMNANT);
            }
         }
         case "Typewriter" -> {
            this.aAlpha = t < 0.12F ? t / 0.12F : (t > 0.85F ? (1.0F - t) / 0.15F : 1.0F);
         }
         case "PopScale" -> {
            if (t < 0.2F) {
               float in = t / 0.2F;
               this.aScale = 0.4F + 0.6F * easeOutBack(in);
               this.aAlpha = in;
            } else if (t > 0.8F) {
               float out = (t - 0.8F) / 0.2F;
               this.aAlpha = 1.0F - out;
               this.aScale = 1.0F - out * 0.3F;
            }
         }
         case "KineticSlide" -> {
            if (t < 0.2F) {
               float in = t / 0.2F;
               this.aOffX = (1.0F - in) * 0.8F * this.tiltSign;
               this.aAlpha = in;
            } else if (t > 0.8F) {
               float out = (t - 0.8F) / 0.2F;
               this.aOffX = out * 0.6F * -this.tiltSign;
               this.aAlpha = 1.0F - out;
            }
            this.aTilt = this.aOffX * 12.0F;
         }
         case "LyricFlow" -> {
            this.aOffY = Math.sin(t * Math.PI * 1.5) * this.floatHeight * 1.2;
            this.aAlpha = t < 0.1F ? t / 0.1F : (t > 0.85F ? (1.0F - t) / 0.15F : 1.0F);
            this.aGlow = 0.7F + 0.3F * (float) Math.sin(t * Math.PI);
         }
         default -> { // Fade
            if (t < 0.15F) {
               this.aAlpha = t / 0.15F;
            } else if (t > 0.8F) {
               this.aAlpha = (1.0F - t) / 0.2F;
            }
            this.aGlow = this.aAlpha;
         }
      }

      this.aAlpha = Mth.clamp(this.aAlpha, 0.0F, 1.0F);
      this.aGlow = Mth.clamp(this.aGlow, 0.0F, 1.5F);
      this.aScale = Math.max(0.05F, this.aScale);
   }

   public float alpha() { return this.aAlpha; }
   public float glow() { return this.aGlow; }
   public float scale() { return this.aScale; }
   public float tilt() { return this.aTilt; }
   public String text() { return this.text; }
   public float hueSeed() { return this.hueSeed; }

   public Vec3 position() {
      return new Vec3(
         this.basePosition.x + this.aOffX,
         this.basePosition.y + this.aOffY,
         this.basePosition.z
      );
   }

   private static float easeOutBack(float x) {
      float c1 = 1.70158F;
      float c3 = c1 + 1.0F;
      return 1.0F + c3 * (float) Math.pow(x - 1.0F, 3.0) + c1 * (float) Math.pow(x - 1.0F, 2.0);
   }
}
