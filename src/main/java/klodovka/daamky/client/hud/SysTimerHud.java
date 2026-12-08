package klodovka.daamky.client.hud;

import net.minecraft.client.gui.screens.ChatScreen;
import net.minecraft.util.Mth;
import klodovka.daamky.base.font.Font;
import klodovka.daamky.client.modules.impl.movement.TimerModule;
import klodovka.daamky.utility.render.Interface;
import klodovka.daamky.utility.render.display.base.CustomDrawContext;

/** Timer charge: a small panel with the percentage and a charge line, visible while the Timer module is on. */
public class SysTimerHud extends Interface {
   private float shown;
   private float charge;
   private long lastNs;

   public SysTimerHud(String name, float x, float y, float w, float h, float ax, float ay, Interface.Type type) {
      super(name, x, y, w, h, ax, ay, type);
      this.width = 96.0F;
      this.height = 22.0F;
   }

   @Override
   public void method8(CustomDrawContext c) {
      if (!SysHudKit.systemStyle()) {
         return;
      }

      this.width = 96.0F;
      this.height = 22.0F;
      long ns = System.nanoTime();
      float dt = this.lastNs == 0L ? 0.016F : Math.min(0.05F, (ns - this.lastNs) / 1.0E9F);
      this.lastNs = ns;

      TimerModule timer = TimerModule.INSTANCE;
      boolean visible = timer.isEnabled() || mc.gui.screen() instanceof ChatScreen;
      this.shown = SysHudKit.approach(this.shown, visible ? 1.0F : 0.0F, dt, 14.0F);
      this.charge = SysHudKit.approach(this.charge, Mth.clamp(timer.method131(), 0.0F, 1.0F), dt, 16.0F);
      if (this.shown < 0.01F) {
         return;
      }

      float a = this.shown;
      float x = this.floatValue;
      float y = this.floatValue2;
      Font f = SysHudKit.text();
      Font sf = SysHudKit.title();
      String percent = Math.round(this.charge * 100.0F) + "%";

      c.pushMatrix();
      SysHudKit.panel(c, x, y, this.width, this.height, a);
      SysHudKit.text(c, f, "Timer", x + 8.0F, y, this.height - 4.0F, SysHudKit.fade(SysHudKit.TEXT, a));
      SysHudKit.text(c, sf, percent, x + this.width - 8.0F - sf.width(percent), y, this.height - 4.0F, SysHudKit.fade(SysHudKit.MUTED, a));
      float bx = x + 8.0F;
      float bw = this.width - 16.0F;
      float by = y + this.height - 6.0F;
      SysHudKit.rect(c, bx, by, bw, 2.0F, 1.0F, SysHudKit.fade(SysHudKit.BORDER, a));
      if (this.charge > 0.005F) {
         SysHudKit.rect(c, bx, by, Math.max(2.0F, bw * this.charge), 2.0F, 1.0F, SysHudKit.fade(SysHudKit.accent(), a));
      }

      c.popMatrix();
   }

   @Override
   public float method254() {
      return this.shown;
   }
}
