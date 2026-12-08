package klodovka.daamky.client.screens.daamkygui;

import org.joml.Matrix3x2f;
import klodovka.daamky.DaamkyColor;
import klodovka.daamky.utility.render.display.base.GlowColor;
import klodovka.daamky.utility.render.display.base.ProxyDotRadiusData;

/** The rectangle primitives of the Daamky 1.1 GUI, drawn with the 1.2 renderer (gradients and glow included). */
public final class SdfRect {
   public static final float[] GA = {0.73F, 0.86F, 1.0F};
   public static final float[] GB = {0.28F, 0.57F, 0.98F};
   public static final float[] GC = {0.09F, 0.25F, 0.64F};

   private SdfRect() {
   }

   private static ProxyDotRadiusData radius(float r, float w, float h) {
      return ProxyDotRadiusData.method8069(Math.max(0.0F, Math.min(r, Math.min(w, h) / 2.0F)));
   }

   private static DaamkyColor stop(float[] c, float alpha) {
      return new DaamkyColor(to255(c[0]), to255(c[1]), to255(c[2]), to255(alpha));
   }

   private static DaamkyColor stop(float[] a, float[] b, float alpha) {
      return new DaamkyColor(to255((a[0] + b[0]) / 2.0F), to255((a[1] + b[1]) / 2.0F), to255((a[2] + b[2]) / 2.0F), to255(alpha));
   }

   private static int to255(float v) {
      return Math.max(0, Math.min(255, Math.round(v * 255.0F)));
   }

   /** The bright diagonal accent gradient of the 1.1 theme: light top-left, deep bottom-right. */
   private static GlowColor flowColor(float alpha) {
      return new GlowColor(stop(GA, alpha), stop(GA, GB, alpha), stop(GC, alpha), stop(GB, GC, alpha));
   }

   private static int accent(float alpha) {
      return to255(alpha) << 24 | Theme.rgb();
   }

   public static void fill(Matrix3x2f m, float x, float y, float w, float h, float r, int c) {
      if (w <= 0.0F || h <= 0.0F || (c >>> 24) == 0) {
         return;
      }

      Gfx.with(m, () -> Gfx.ctx.drawRoundedRect(x, y, w, h, radius(r, w, h), Gfx.color(c)));
   }

   public static void border(Matrix3x2f m, float x, float y, float w, float h, float r, float thickness, int c) {
      if (w <= 0.0F || h <= 0.0F || (c >>> 24) == 0) {
         return;
      }

      Gfx.with(m, () -> Gfx.ctx.drawRoundedBorder(x, y, w, h, Math.max(0.5F, thickness), radius(r, w, h), Gfx.color(c)));
   }

   /** The accent fill: a diagonal gradient from the light to the deep accent colour. */
   public static void flow(Matrix3x2f m, float x, float y, float w, float h, float r) {
      flow(m, x, y, w, h, r, 1.0F);
   }

   public static void flow(Matrix3x2f m, float x, float y, float w, float h, float r, float a) {
      if (w <= 0.0F || h <= 0.0F || a <= 0.003F) {
         return;
      }

      Gfx.with(m, () -> Gfx.ctx.drawRoundedRect(x, y, w, h, radius(r, w, h), flowColor(a)));
   }

   /** Glowing rim in the accent gradient. */
   public static void flowGlow(Matrix3x2f m, float x, float y, float w, float h, float r, float spread, int alpha) {
      if (alpha <= 0 || spread <= 0.0F || w <= 0.0F || h <= 0.0F) {
         return;
      }

      int layers = 4;
      for (int i = 1; i <= layers; i++) {
         float e = spread * i / layers;
         float a = alpha / 255.0F * 0.5F * (1.0F - (i - 1) / (float)layers) * 0.7F;
         float t = spread / layers * 1.6F;
         float ex = e;
         Gfx.with(m, () -> Gfx.ctx.drawRoundedBorder(x - ex, y - ex, w + ex * 2.0F, h + ex * 2.0F, t, radius(r + ex, w + ex * 2.0F, h + ex * 2.0F), flowColor(a)));
      }
   }

   /** Soft single-colour glow around a rectangle (expanding translucent rings). */
   public static void glow(Matrix3x2f m, float x, float y, float w, float h, float r, float spread, int c) {
      int alpha = c >>> 24;
      if (alpha <= 0 || spread <= 0.0F || w <= 0.0F || h <= 0.0F) {
         return;
      }

      int layers = 4;
      for (int i = 1; i <= layers; i++) {
         float e = spread * i / layers;
         int la = Math.round(alpha * 0.5F * (1.0F - (i - 1) / (float)layers) * 0.7F);
         float t = spread / layers * 1.6F;
         float ex = e;
         int col = la << 24 | c & 0xFFFFFF;
         Gfx.with(m, () -> Gfx.ctx.drawRoundedBorder(x - ex, y - ex, w + ex * 2.0F, h + ex * 2.0F, t, radius(r + ex, w + ex * 2.0F, h + ex * 2.0F), Gfx.color(col)));
      }
   }

   /** Four-corner gradient (top-left, top-right, bottom-right, bottom-left). */
   public static void gradient(Matrix3x2f m, float x, float y, float w, float h, float r, int tl, int tr, int br, int bl) {
      if (w <= 0.0F || h <= 0.0F) {
         return;
      }

      GlowColor gc = new GlowColor(Gfx.color(tl), Gfx.color(tr), Gfx.color(br), Gfx.color(bl));
      Gfx.with(m, () -> Gfx.ctx.drawRoundedRect(x, y, w, h, radius(r, w, h), gc));
   }

   /** Punches a rounded hole in the 1.1 renderer; here it is skipped (no destination-out blending in the context). */
   public static void cutout(Matrix3x2f m, float x, float y, float w, float h, float r, int c) {
   }
}
