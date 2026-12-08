package klodovka.daamky.client.hud;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.client.gui.screens.ChatScreen;
import klodovka.daamky.DaamkyColor;
import klodovka.daamky.base.font.Font;
import klodovka.daamky.utility.render.Interface;
import klodovka.daamky.utility.render.display.base.CustomDrawContext;

/**
 * Base for the list panels of the new HUD (Keybinds, Potions, ...): a header with a title and a counter,
 * then animated rows (a coloured dot, a name and a value chip). Rows fade and slide in and out.
 */
public abstract class SysListHud extends Interface {
   private static final float HEAD = 17.0F;
   private static final float ROW = 13.0F;
   private static final float PAD = 8.0F;

   protected static final class Row {
      final String key;
      final String left;
      final String right;
      final DaamkyColor dot;
      float alpha;

      public Row(String key, String left, String right, DaamkyColor dot) {
         this.key = key;
         this.left = left;
         this.right = right;
         this.dot = dot;
      }
   }

   private Map<String, Row> rows = new LinkedHashMap<>();
   private float shown;
   private float animW;
   private long lastNs;

   public SysListHud(String name, float x, float y, float w, float h, float ax, float ay, Interface.Type type) {
      super(name, x, y, w, h, ax, ay, type);
   }

   protected abstract String title();

   /** Rows to show right now. Keys must be unique and stable between frames. */
   protected abstract void collect(List<Row> out);

   protected String emptyText() {
      return "Empty";
   }

   @Override
   public void method8(CustomDrawContext c) {
      if (!SysHudKit.systemStyle()) {
         return;
      }

      long ns = System.nanoTime();
      float dt = this.lastNs == 0L ? 0.016F : Math.min(0.05F, (ns - this.lastNs) / 1.0E9F);
      this.lastNs = ns;

      List<Row> now = new ArrayList<>();
      if (mc.player != null) {
         this.collect(now);
      }

      // merge: keep the animation state of rows that are still there, let the others fade out
      Map<String, Row> next = new LinkedHashMap<>();
      for (Row n : now) {
         Row old = this.rows.get(n.key);
         n.alpha = old == null ? 0.0F : old.alpha;
         next.put(n.key, n);
      }

      for (Row old : this.rows.values()) {
         if (!next.containsKey(old.key) && old.alpha > 0.02F) {
            next.put(old.key, old);
         }
      }

      int alive = now.size();
      for (Row r : next.values()) {
         boolean live = false;
         for (Row n : now) {
            if (n == r) {
               live = true;
               break;
            }
         }

         r.alpha = SysHudKit.approach(r.alpha, live ? 1.0F : 0.0F, dt, 14.0F);
      }

      this.rows = next;

      boolean editing = mc.gui.screen() instanceof ChatScreen;
      boolean visible = mc.player != null && (!this.rows.isEmpty() || editing);
      this.shown = SysHudKit.approach(this.shown, visible ? 1.0F : 0.0F, dt, 14.0F);

      Font tf = SysHudKit.title();
      Font f = SysHudKit.text();
      Font sf = SysHudKit.small();
      String title = this.title();
      float need = PAD + 8.0F + tf.width(title) + 14.0F + sf.width(String.valueOf(alive)) + 8.0F + PAD;
      for (Row r : this.rows.values()) {
         float chip = r.right == null || r.right.isEmpty() ? 0.0F : sf.width(r.right) + 9.0F;
         float dot = r.dot == null ? 0.0F : 7.0F;
         need = Math.max(need, PAD + dot + f.width(r.left) + 12.0F + chip + PAD);
      }

      this.animW = this.animW <= 0.0F ? need : SysHudKit.approach(this.animW, need, dt, 14.0F);
      float rowsH = 0.0F;
      for (Row r : this.rows.values()) {
         rowsH += ROW * r.alpha;
      }

      if (this.rows.isEmpty() && editing) {
         rowsH = ROW;
      }

      float h = HEAD + (rowsH > 0.0F ? 2.0F + rowsH + 3.0F : 0.0F);
      this.width = this.animW;
      this.height = h;
      if (this.shown < 0.01F) {
         return;
      }

      float a = Math.min(1.0F, this.shown);
      float x = this.floatValue;
      float y = this.floatValue2;
      float w = this.animW;

      c.pushMatrix();
      SysHudKit.panel(c, x, y, w, h, a);

      // header
      SysHudKit.rect(c, x + PAD, y + (HEAD - 4.0F) / 2.0F, 4.0F, 4.0F, 2.0F, SysHudKit.fade(SysHudKit.accent(), a));
      SysHudKit.text(c, tf, title, x + PAD + 8.0F, y, HEAD, SysHudKit.fade(SysHudKit.TEXT, a));
      String count = String.valueOf(alive);
      SysHudKit.text(c, sf, count, x + w - PAD - sf.width(count), y, HEAD, SysHudKit.fade(SysHudKit.DIM, a));

      if (rowsH > 0.0F) {
         SysHudKit.rect(c, x + PAD, y + HEAD, w - PAD * 2.0F, 0.5F, 0.0F, SysHudKit.fade(SysHudKit.BORDER, a));
         float yy = y + HEAD + 2.0F;
         if (this.rows.isEmpty()) {
            SysHudKit.text(c, f, this.emptyText(), x + PAD, yy, ROW, SysHudKit.fade(SysHudKit.DIM, a));
         }

         for (Row r : this.rows.values()) {
            float ra = a * r.alpha;
            float ry = yy - (1.0F - r.alpha) * 2.0F;
            float tx = x + PAD;
            if (r.dot != null) {
               SysHudKit.rect(c, tx, ry + (ROW - 3.0F) / 2.0F, 3.0F, 3.0F, 1.5F, SysHudKit.fade(r.dot, ra));
               tx += 7.0F;
            }

            float chip = r.right == null || r.right.isEmpty() ? 0.0F : sf.width(r.right) + 9.0F;
            SysHudKit.text(c, f, f.clip(r.left, w - PAD * 2.0F - (tx - x - PAD) - chip - 6.0F), tx, ry, ROW, SysHudKit.fade(SysHudKit.TEXT, ra));
            if (chip > 0.0F) {
               float cx = x + w - PAD - chip;
               SysHudKit.rect(c, cx, ry + (ROW - 10.0F) / 2.0F, chip, 10.0F, 5.0F, SysHudKit.fade(SysHudKit.CHIP, ra));
               SysHudKit.text(c, sf, r.right, cx + 4.5F, ry, ROW, SysHudKit.fade(SysHudKit.MUTED, ra));
            }

            yy += ROW * r.alpha;
         }
      }

      c.popMatrix();
   }

   @Override
   public float method254() {
      return this.shown;
   }
}
