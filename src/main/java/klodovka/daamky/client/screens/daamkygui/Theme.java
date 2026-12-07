package klodovka.daamky.client.screens.daamkygui;

import klodovka.daamky.client.hud.SysHudKit;
import klodovka.daamky.DaamkyColor;

/** Accent colour of the Daamky 1.1 look, taken from the current client theme. */
public final class Theme {
   public static boolean blur = false;
   public static boolean glow = false;
   public static float speed = 1.0F;

   private Theme() {
   }

   public static int rgb() {
      DaamkyColor c = SysHudKit.accent();
      int v = c.getIntValue() << 16 | c.getIntValue2() << 8 | c.getIntValue3();
      return v == 0xFFFFFF ? 0xFEFEFE : v;
   }

   /** Recomputes the three-stop gradient (light, base, dark) from the accent, like the 1.1 theme did. */
   public static void apply() {
      int v = rgb();
      float r = (v >> 16 & 255) / 255.0F;
      float g = (v >> 8 & 255) / 255.0F;
      float bl = (v & 255) / 255.0F;
      float[] a = SdfRect.GA;
      float[] b = SdfRect.GB;
      float[] c = SdfRect.GC;
      b[0] = r;
      b[1] = g;
      b[2] = bl;
      a[0] = r + (1.0F - r) * 0.55F;
      a[1] = g + (1.0F - g) * 0.55F;
      a[2] = bl + (1.0F - bl) * 0.55F;
      c[0] = r * 0.7F;
      c[1] = g * 0.57F;
      c[2] = bl * 0.88F;
   }
}
