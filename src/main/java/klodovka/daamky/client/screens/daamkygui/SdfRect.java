package klodovka.daamky.client.screens.daamkygui;

import org.joml.Matrix3x2f;
import klodovka.daamky.utility.render.display.base.ProxyDotRadiusData;

/** The rectangle primitives of the Daamky 1.1 GUI, drawn with the 1.2 renderer. */
public final class SdfRect {
   public static final float[] GA = {0.73F, 0.86F, 1.0F};
   public static final float[] GB = {0.28F, 0.57F, 0.98F};
   public static final float[] GC = {0.09F, 0.25F, 0.64F};

   private SdfRect() {
   }

   private static ProxyDotRadiusData radius(float r, float w, float h) {
      return ProxyDotRadiusData.method8069(Math.max(0.0F, Math.min(r, Math.min(w, h) / 2.0F)));
   }

   private static int accent(float alpha) {
      int a = Math.round(Math.max(0.0F, Math.min(1.0F, alpha)) * 255.0F);
      return a << 24 | Theme.rgb();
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

   /** The animated accent fill of the 1.1 theme: here a solid accent colour. */
   public static void flow(Matrix3x2f m, float x, float y, float w, float h, float r) {
      fill(m, x, y, w, h, r, accent(1.0F));
   }

   public static void flow(Matrix3x2f m, float x, float y, float w, float h, float r, float a) {
      fill(m, x, y, w, h, r, accent(a));
   }

   public static void flowGlow(Matrix3x2f m, float x, float y, float w, float h, float r, float spread, int alpha) {
      glow(m, x, y, w, h, r, spread, alpha << 24 | Theme.rgb());
   }

   /** Soft glow: a few expanding translucent layers around the rectangle. */
   public static void glow(Matrix3x2f m, float x, float y, float w, float h, float r, float spread, int c) {
      int a = c >>> 24;
      if (a <= 0 || spread <= 0.0F) {
         return;
      }

      int layers = 3;
      for (int i = layers; i >= 1; i--) {
         float e = spread * i / layers * 0.6F;
         int la = Math.round(a * 0.22F * (layers - i + 1) / layers);
         fill(m, x - e, y - e, w + e * 2.0F, h + e * 2.0F, r + e, la << 24 | c & 0xFFFFFF);
      }
   }

   /** Vertical gradient built from thin strips (the context has no gradient primitive). */
   public static void gradient(Matrix3x2f m, float x, float y, float w, float h, float r, int tl, int tr, int br, int bl) {
      int strips = Math.max(2, Math.min(10, Math.round(h / 3.0F)));
      float sh = h / strips;
      for (int i = 0; i < strips; i++) {
         float t = (i + 0.5F) / strips;
         int left = mix(tl, bl, t);
         int right = mix(tr, br, t);
         fill(m, x, y + i * sh, w, sh + 0.4F, 0.0F, mix(left, right, 0.5F));
      }
   }

   /** Punches a rounded hole in the 1.1 renderer; here it is skipped (no destination-out blending in the context). */
   public static void cutout(Matrix3x2f m, float x, float y, float w, float h, float r, int c) {
   }

   private static int mix(int a, int b, float t) {
      int out = 0;
      for (int sh = 24; sh >= 0; sh -= 8) {
         int ca = a >>> sh & 0xFF;
         int cb = b >>> sh & 0xFF;
         out |= (Math.round(ca + (cb - ca) * t) & 0xFF) << sh;
      }

      return out;
   }
}
