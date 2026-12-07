package klodovka.daamky.client.screens.daamkygui;

import org.joml.Matrix3x2f;
import klodovka.daamky.DaamkyColor;
import klodovka.daamky.utility.render.display.base.CustomDrawContext;

/**
 * Drawing bridge of the Daamky 1.1 GUI and HUD: it keeps the context of the current frame and draws with the
 * transform (Matrix3x2f) that the 1.1 code passes to every primitive. Scissors are set in absolute GUI coordinates.
 */
public final class Gfx {
   public static CustomDrawContext ctx;
   private static boolean clipOn;

   private Gfx() {
   }

   public static void begin(CustomDrawContext c) {
      ctx = c;
      clipOn = false;
   }

   public static void end() {
      clearScissor();
      ctx = null;
   }

   public static void setScissor(int x, int y, int w, int h) {
      if (ctx == null) {
         return;
      }

      clearScissor();
      ctx.draw();
      ctx.enableScissor(x, y, x + Math.max(0, w), y + Math.max(0, h));
      clipOn = true;
   }

   public static void clearScissor() {
      if (clipOn && ctx != null) {
         ctx.draw();
         ctx.disableScissor();
      }

      clipOn = false;
   }

   public static DaamkyColor color(int argb) {
      return new DaamkyColor(argb >> 16 & 255, argb >> 8 & 255, argb & 255, argb >>> 24 & 255);
   }

   /** Runs the draw call with the given transform applied to the context's pose stack. */
   public static void with(Matrix3x2f m, Runnable draw) {
      CustomDrawContext c = ctx;
      if (c == null) {
         return;
      }

      c.pushMatrix();
      try {
         if (m != null) {
            c.pose().set(m);
         }

         draw.run();
      } finally {
         c.popMatrix();
      }
   }
}
