package klodovka.daamky.client.hud;

import java.util.ArrayList;
import java.util.List;
import klodovka.daamky.base.font.Font;
import klodovka.daamky.utility.render.Interface;
import klodovka.daamky.utility.render.display.base.CustomDrawContext;

/**
 * Base for the single-line "island" panels of the new HUD (Watermark, Coordinates):
 * a row of segments separated by thin dividers; the width follows the content smoothly.
 */
public abstract class SysIslandHud extends Interface {
   private static final float HEIGHT = 17.0F;
   private static final float PAD = 8.0F;
   private static final float GAP = 6.0F;

   protected static final class Part {
      final String text;
      final boolean bright;

      public Part(String text, boolean bright) {
         this.text = text;
         this.bright = bright;
      }
   }

   protected static final class Seg {
      final boolean logo;
      final List<Part> parts = new ArrayList<>();

      public Seg(boolean logo) {
         this.logo = logo;
      }

      public Seg add(String text, boolean bright) {
         this.parts.add(new Part(text, bright));
         return this;
      }
   }

   private float shown;
   private float animW;
   private long lastNs;

   public SysIslandHud(String name, float x, float y, float w, float h, float ax, float ay, Interface.Type type) {
      super(name, x, y, w, h, ax, ay, type);
   }

   /** Segments to draw right now (may be empty). */
   protected abstract void collect(List<Seg> out);

   @Override
   public void method8(CustomDrawContext c) {
      if (!SysHudKit.systemStyle()) {
         return;
      }

      long ns = System.nanoTime();
      float dt = this.lastNs == 0L ? 0.016F : Math.min(0.05F, (ns - this.lastNs) / 1.0E9F);
      this.lastNs = ns;

      List<Seg> segs = new ArrayList<>();
      if (mc.player != null) {
         this.collect(segs);
      }

      this.shown = SysHudKit.approach(this.shown, segs.isEmpty() ? 0.0F : 1.0F, dt, 14.0F);

      Font f = SysHudKit.text();
      Font tf = SysHudKit.title();
      float need = PAD * 2.0F;
      for (int i = 0; i < segs.size(); i++) {
         Seg s = segs.get(i);
         if (s.logo) {
            need += 8.0F + 5.0F;
         }

         for (Part p : s.parts) {
            need += (s.logo ? tf : f).width(p.text);
         }

         if (i < segs.size() - 1) {
            need += GAP * 2.0F + 0.5F;
         }
      }

      this.animW = this.animW <= 0.0F ? need : SysHudKit.approach(this.animW, need, dt, 14.0F);
      this.width = this.animW;
      this.height = HEIGHT;
      if (this.shown < 0.01F) {
         return;
      }

      float a = Math.min(1.0F, this.shown);
      float x = this.floatValue;
      float y = this.floatValue2;
      c.pushMatrix();
      SysHudKit.panel(c, x, y, this.animW, HEIGHT, a);

      float cx = x + PAD;
      for (int i = 0; i < segs.size(); i++) {
         Seg s = segs.get(i);
         if (s.logo) {
            SysHudKit.rect(c, cx, y + (HEIGHT - 8.0F) / 2.0F, 8.0F, 8.0F, 2.5F, SysHudKit.fade(SysHudKit.accent(), a));
            SysHudKit.rect(c, cx + 2.5F, y + (HEIGHT - 3.0F) / 2.0F, 3.0F, 3.0F, 1.5F, SysHudKit.fade(SysHudKit.PANEL, a));
            cx += 8.0F + 5.0F;
         }

         for (Part p : s.parts) {
            Font font = s.logo ? tf : f;
            SysHudKit.text(c, font, p.text, cx, y, HEIGHT, SysHudKit.fade(p.bright ? SysHudKit.TEXT : SysHudKit.DIM, a));
            cx += font.width(p.text);
         }

         if (i < segs.size() - 1) {
            cx += GAP;
            SysHudKit.rect(c, cx, y + (HEIGHT - 8.0F) / 2.0F, 0.5F, 8.0F, 0.0F, SysHudKit.fade(SysHudKit.BORDER, a));
            cx += 0.5F + GAP;
         }
      }

      c.popMatrix();
   }

   @Override
   public float method254() {
      return this.shown;
   }
}
