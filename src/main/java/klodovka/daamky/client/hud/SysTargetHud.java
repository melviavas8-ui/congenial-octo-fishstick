package klodovka.daamky.client.hud;

import net.minecraft.client.gui.screens.ChatScreen;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import klodovka.daamky.DaamkyColor;
import klodovka.daamky.base.font.Font;
import klodovka.daamky.client.modules.impl.combat.AimAssistModule;
import klodovka.daamky.client.modules.impl.combat.AuraModule;
import klodovka.daamky.client.modules.impl.misc.NameProtectModule;
import klodovka.daamky.utility.network.UseItemUtils;
import klodovka.daamky.utility.render.Interface;
import klodovka.daamky.utility.render.display.base.CustomDrawContext;

/** Current target: name, health number and a smooth health bar (yellow overlay for absorption). */
public class SysTargetHud extends Interface {
   private static final DaamkyColor GOLD = new DaamkyColor(240, 196, 84, 255);
   private LivingEntity last;
   private float shown;
   private float health;
   private float absorb;
   private long lastNs;

   public SysTargetHud(String name, float x, float y, float w, float h, float ax, float ay, Interface.Type type) {
      super(name, x, y, w, h, ax, ay, type);
      this.width = 120.0F;
      this.height = 28.0F;
   }

   @Override
   public void method8(CustomDrawContext c) {
      if (!SysHudKit.systemStyle()) {
         return;
      }

      this.width = 120.0F;
      this.height = 28.0F;
      long ns = System.nanoTime();
      float dt = this.lastNs == 0L ? 0.016F : Math.min(0.05F, (ns - this.lastNs) / 1.0E9F);
      this.lastNs = ns;

      LivingEntity target = null;
      if (mc.player != null) {
         if (mc.gui.screen() instanceof ChatScreen) {
            target = mc.player;
         } else {
            LivingEntity aura = AuraModule.INSTANCE.method6358();
            target = aura == null ? AimAssistModule.INSTANCE.method5156() : aura;
         }
      }

      if (target != null) {
         this.last = target;
      }

      this.shown = SysHudKit.approach(this.shown, target != null ? 1.0F : 0.0F, dt, 14.0F);
      if (this.shown < 0.01F || this.last == null) {
         return;
      }

      LivingEntity e = this.last;
      float hp = Mth.clamp(UseItemUtils.method6527(e), 0.0F, 999.0F);
      float max = Math.max(1.0F, e.getMaxHealth());
      this.health = SysHudKit.approach(this.health, Mth.clamp(hp / max, 0.0F, 1.0F), dt, 12.0F);
      this.absorb = SysHudKit.approach(this.absorb, Mth.clamp(Math.max(0.0F, hp - max) / max, 0.0F, 1.0F), dt, 12.0F);

      float a = this.shown;
      float x = this.floatValue;
      float y = this.floatValue2;
      Font nf = SysHudKit.title();
      Font hf = SysHudKit.text();
      String name = nf.clip(NameProtectModule.method5149(e.getName().getString()), this.width - 16.0F - 28.0F);
      String num = String.valueOf(Math.round(hp));

      c.pushMatrix();
      SysHudKit.panel(c, x, y, this.width, this.height, a);
      SysHudKit.text(c, nf, name, x + 8.0F, y + 2.0F, 16.0F, SysHudKit.fade(SysHudKit.TEXT, a));
      SysHudKit.text(c, hf, num, x + this.width - 8.0F - hf.width(num), y + 2.0F, 16.0F, SysHudKit.fade(SysHudKit.MUTED, a));

      float bx = x + 8.0F;
      float bw = this.width - 16.0F;
      float by = y + this.height - 9.0F;
      float low = Mth.clamp((0.35F - this.health) / 0.35F, 0.0F, 1.0F);
      DaamkyColor fill = SysHudKit.accent().method7295(SysHudKit.BAD, low);
      SysHudKit.rect(c, bx, by, bw, 3.0F, 1.5F, SysHudKit.fade(SysHudKit.BORDER, a));
      if (this.health > 0.005F) {
         SysHudKit.rect(c, bx, by, Math.max(3.0F, bw * this.health), 3.0F, 1.5F, SysHudKit.fade(fill, a));
      }

      if (this.absorb > 0.005F) {
         SysHudKit.rect(c, bx, by, Math.max(3.0F, bw * this.absorb), 3.0F, 1.5F, SysHudKit.fade(GOLD, a));
      }

      c.popMatrix();
   }

   @Override
   public float method254() {
      return this.shown;
   }
}
