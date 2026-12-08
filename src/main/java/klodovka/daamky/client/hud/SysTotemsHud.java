package klodovka.daamky.client.hud;

import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import klodovka.daamky.DaamkyColor;
import klodovka.daamky.base.font.Font;
import klodovka.daamky.base.font.Fonts;
import klodovka.daamky.client.modules.impl.combat.AutoTotemModule;
import klodovka.daamky.utility.render.Interface;
import klodovka.daamky.utility.render.display.base.CustomDrawContext;

/** Totem counter: the totem icon, the number in the inventory and a status line (AutoTotem state). */
public class SysTotemsHud extends Interface {
   private static final DaamkyColor WARN = new DaamkyColor(240, 196, 84, 255);
   // an ItemStack can only be built after item components are bound, i.e. not during mod init
   private static ItemStack icon;
   private float shown;
   private long lastNs;

   public SysTotemsHud(String name, float x, float y, float w, float h, float ax, float ay, Interface.Type type) {
      super(name, x, y, w, h, ax, ay, type);
      this.width = 46.0F;
      this.height = 20.0F;
   }

   @Override
   public void method8(CustomDrawContext c) {
      if (!SysHudKit.systemStyle()) {
         return;
      }

      this.width = 46.0F;
      this.height = 20.0F;
      if (mc.player == null) {
         return;
      }

      long ns = System.nanoTime();
      float dt = this.lastNs == 0L ? 0.016F : Math.min(0.05F, (ns - this.lastNs) / 1.0E9F);
      this.lastNs = ns;
      this.shown = SysHudKit.approach(this.shown, 1.0F, dt, 12.0F);

      int count = 0;
      for (int i = 0; i < mc.player.getInventory().getContainerSize(); i++) {
         ItemStack s = mc.player.getInventory().getItem(i);
         if (s.is(Items.TOTEM_OF_UNDYING)) {
            count += s.getCount();
         }
      }

      boolean offhand = mc.player.getOffhandItem().is(Items.TOTEM_OF_UNDYING);
      DaamkyColor status = AutoTotemModule.INSTANCE.isFlag() ? WARN : (offhand && AutoTotemModule.INSTANCE.method707() ? SysHudKit.GOOD : SysHudKit.BAD);
      float a = this.shown;
      float x = this.floatValue;
      float y = this.floatValue2;

      c.pushMatrix();
      SysHudKit.panel(c, x, y, this.width, this.height, a);
      if (icon == null) {
         icon = new ItemStack(Items.TOTEM_OF_UNDYING);
      }

      c.pushMatrix();
      c.pose().translate(x + 5.0F, y + 3.0F);
      c.pose().scale(0.8F, 0.8F);
      c.item(icon, 0, 0);
      c.popMatrix();

      Font f = Fonts.NEW_SEMIBOLD.getFont(6.2F);
      String text = String.valueOf(count);
      SysHudKit.text(c, f, text, x + 22.0F + (24.0F - f.width(text)) / 2.0F - 2.0F, y, this.height, SysHudKit.fade(count > 0 ? SysHudKit.TEXT : SysHudKit.BAD, a));
      SysHudKit.rect(c, x + 4.0F, y + this.height - 3.0F, this.width - 8.0F, 1.5F, 0.75F, SysHudKit.fade(status, a));
      c.popMatrix();
   }

   @Override
   public float method254() {
      return this.shown;
   }
}
