package klodovka.daamky.client.hud;

import java.util.List;
import net.minecraft.world.item.ItemStack;
import klodovka.daamky.base.font.Font;
import klodovka.daamky.utility.game.ArmorSlots;
import klodovka.daamky.utility.render.Interface;
import klodovka.daamky.utility.render.display.base.CustomDrawContext;

/** Four armor slots with durability bars. */
public class SysArmorHud extends Interface {
   private static final float SLOT = 20.0F;
   private float shown;
   private long lastNs;

   public SysArmorHud(String name, float x, float y, float w, float h, float ax, float ay, Interface.Type type) {
      super(name, x, y, w, h, ax, ay, type);
      this.width = SLOT * 4.0F;
      this.height = SLOT;
   }

   @Override
   public void method8(CustomDrawContext c) {
      if (!SysHudKit.systemStyle()) {
         return;
      }

      this.width = SLOT * 4.0F;
      this.height = SLOT;
      if (mc.player == null) {
         return;
      }

      long ns = System.nanoTime();
      float dt = this.lastNs == 0L ? 0.016F : Math.min(0.05F, (ns - this.lastNs) / 1.0E9F);
      this.lastNs = ns;
      this.shown = SysHudKit.approach(this.shown, 1.0F, dt, 12.0F);

      float a = this.shown;
      float x = this.floatValue;
      float y = this.floatValue2;
      Font f = SysHudKit.small();
      List<ItemStack> armor = ArmorSlots.method5384(mc.player);

      c.pushMatrix();
      SysHudKit.panel(c, x, y, this.width, this.height, a);
      for (int i = 0; i < 4; i++) {
         float sx = x + i * SLOT;
         ItemStack stack = armor.get(3 - i);
         if (!stack.isEmpty()) {
            c.pushMatrix();
            c.pose().translate(sx + 3.6F, y + 3.6F);
            c.pose().scale(0.8F, 0.8F);
            c.item(stack, 0, 0);
            c.renderItemBar(stack, 0, 0);
            c.renderItemCooldown(stack, 0, 0);
            c.popMatrix();
            if (stack.getCount() > 1) {
               String count = "x" + stack.getCount();
               SysHudKit.text(c, f, count, sx + SLOT - f.width(count) - 2.0F, y + SLOT - f.height() - 2.0F, f.height(), SysHudKit.fade(SysHudKit.TEXT, a));
            }
         } else {
            SysHudKit.rect(c, sx + SLOT / 2.0F - 1.5F, y + SLOT / 2.0F - 1.5F, 3.0F, 3.0F, 1.5F, SysHudKit.fade(SysHudKit.BORDER, a));
         }
      }

      c.popMatrix();
   }

   @Override
   public float method254() {
      return this.shown;
   }
}
