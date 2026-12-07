package klodovka.daamky.client.screens.daamkygui;

import org.joml.Matrix3x2f;
import klodovka.daamky.base.font.Font;
import klodovka.daamky.base.font.Fonts;

/**
 * Text of the Daamky 1.1 GUI. The 1.1 code passes a size in design pixels and the top of the text line
 * (centre - size * 0.58); the sizes are scaled to the 1.2 font units by {@link #SCALE}.
 */
public final class Txt {
   /** 1.1 font size -> 1.2 font size. */
   public static final float SCALE = 0.6F;

   private Txt() {
   }

   private static Font regularFont(float size) {
      return Fonts.NEW_REGULAR.getFont(Math.max(2.0F, size * SCALE));
   }

   private static Font boldFont(float size) {
      return Fonts.NEW_SEMIBOLD.getFont(Math.max(2.0F, size * SCALE));
   }

   private static float draw(Font font, Matrix3x2f m, String s, float x, float y, float size, int color) {
      if (s == null || s.isEmpty()) {
         return 0.0F;
      }

      if ((color >>> 24) != 0) {
         float cy = y + size * 0.58F;
         float top = cy - font.height() / 2.0F;
         Gfx.with(m, () -> Gfx.ctx.drawText(font, s, x, top, Gfx.color(color)));
      }

      return font.width(s);
   }

   public static float reg(Matrix3x2f m, String s, float x, float y, float size, int color) {
      return draw(regularFont(size), m, s, x, y, size, color);
   }

   public static float bold(Matrix3x2f m, String s, float x, float y, float size, int color) {
      return draw(boldFont(size), m, s, x, y, size, color);
   }

   public static float wReg(String s, float size) {
      return s == null || s.isEmpty() ? 0.0F : regularFont(size).width(s);
   }

   public static float wBold(String s, float size) {
      return s == null || s.isEmpty() ? 0.0F : boldFont(size).width(s);
   }

   /** Font icons are replaced by textures (see Img); nothing is drawn for an icon without a texture. */
   public static void icon(Matrix3x2f m, int cp, float x, float y, float size, int color) {
      if (cp == Icons.CHEVRON) {
         // a small downward chevron made of three rows (rotated by the caller's matrix when needed)
         float row = Math.max(0.8F, size / 6.0F);
         SdfRect.fill(m, x + size * 0.12F, y + size * 0.30F, size * 0.76F, row, row / 2.0F, color);
         SdfRect.fill(m, x + size * 0.28F, y + size * 0.30F + row, size * 0.44F, row, row / 2.0F, color);
         SdfRect.fill(m, x + size * 0.43F, y + size * 0.30F + row * 2.0F, size * 0.14F, row, row / 2.0F, color);
      }
   }
}
