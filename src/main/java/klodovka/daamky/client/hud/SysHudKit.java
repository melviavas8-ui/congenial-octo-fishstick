package klodovka.daamky.client.hud;

import klodovka.daamky.Daamky;
import klodovka.daamky.DaamkyColor;
import klodovka.daamky.base.font.Font;
import klodovka.daamky.base.font.Fonts;
import klodovka.daamky.client.screens.nlgui.style.DaamkyStyle;
import klodovka.daamky.utility.render.display.base.CustomDrawContext;
import klodovka.daamky.utility.render.display.base.ProxyDotRadiusData;

/**
 * Shared look of the new Daamky HUD (System-style): solid graphite panels, thin borders,
 * calm light text, one accent colour taken from the current theme. No blur, glass or glow.
 */
public final class SysHudKit {
   public static final DaamkyColor PANEL = new DaamkyColor(14, 14, 15, 255);
   public static final DaamkyColor BORDER = new DaamkyColor(34, 34, 38, 255);
   public static final DaamkyColor CHIP = new DaamkyColor(24, 24, 27, 255);
   public static final DaamkyColor TEXT = new DaamkyColor(238, 238, 241, 255);
   public static final DaamkyColor MUTED = new DaamkyColor(142, 142, 150, 255);
   public static final DaamkyColor DIM = new DaamkyColor(96, 96, 104, 255);
   public static final DaamkyColor GOOD = new DaamkyColor(116, 204, 146, 255);
   public static final DaamkyColor BAD = new DaamkyColor(226, 104, 104, 255);
   public static final float RADIUS = 5.0F;

   private SysHudKit() {
   }

   public static DaamkyColor accent() {
      DaamkyStyle style = Daamky.getInstance().getStyleManager().getCurrentStyle();
      return style == null ? new DaamkyColor(236, 236, 240, 255) : style.getPrimaryColor().getDaamkyColor();
   }

   /** The Sys* HUD elements exist only in the "System" Menu style. */
   public static boolean systemStyle() {
      return !klodovka.daamky.client.modules.impl.render.MenuModule.INSTANCE.isDaamkyStyle();
   }

   public static Font title() {
      return Fonts.NEW_SEMIBOLD.getFont(5.6F);
   }

   public static Font text() {
      return Fonts.NEW_MEDIUM.getFont(5.2F);
   }

   public static Font small() {
      return Fonts.NEW_REGULAR.getFont(4.6F);
   }

   public static float approach(float current, float target, float dt, float speed) {
      float next = current + (target - current) * (1.0F - (float)Math.exp(-dt * speed));
      return Math.abs(target - next) < 0.01F ? target : next;
   }

   public static DaamkyColor fade(DaamkyColor color, float alpha) {
      return alpha >= 0.999F ? color : color.method7294(Math.max(0.0F, alpha));
   }

   public static void rect(CustomDrawContext c, float x, float y, float w, float h, float radius, DaamkyColor color) {
      c.drawRoundedRect(x, y, w, h, ProxyDotRadiusData.method8069(radius), color);
   }

   public static void panel(CustomDrawContext c, float x, float y, float w, float h, float alpha) {
      ProxyDotRadiusData r = ProxyDotRadiusData.method8069(RADIUS);
      c.drawRoundedRect(x, y, w, h, r, fade(PANEL, alpha));
      c.drawRoundedBorder(x, y, w, h, 0.5F, r, fade(BORDER, alpha));
   }

   public static void text(CustomDrawContext c, Font font, String text, float x, float yTop, float boxHeight, DaamkyColor color) {
      if (text != null && !text.isEmpty()) {
         c.drawText(font, text, x, yTop + (boxHeight - font.height()) / 2.0F, color);
      }
   }
}
