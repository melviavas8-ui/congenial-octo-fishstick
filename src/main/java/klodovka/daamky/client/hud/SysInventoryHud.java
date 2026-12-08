package klodovka.daamky.client.hud;

import net.minecraft.world.item.ItemStack;
import klodovka.daamky.base.font.Font;
import klodovka.daamky.utility.render.Interface;
import klodovka.daamky.utility.render.display.base.CustomDrawContext;

/** The 27 inventory slots (without the hotbar) as a compact grid. */
public class SysInventoryHud extends Interface {
   private static final float CELL = 15.0F;
   private static final float PAD = 3.0F;
   private float shown;
   private long lastNs;

   public SysInventoryHud(String name, float x, float y, float w, float h, float ax, float ay, Interface.Type type) {
      super(name, x, y, w, h, ax, ay, type);
      this.width = CELL * 9.0F + PAD * 2.0F;
      this.height = CELL * 3.0F + PAD * 2.0F;
   }

   @Override
   public void method8(CustomDrawContext c) {
      if (!SysHudKit.systemStyle()) {
         return;
      }

      this.width = CELL * 9.0F + PAD * 2.0F;
      this.height = CELL * 3.0F + PAD * 2.0F;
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

      c.pushMatrix();
      SysHudKit.panel(c, x, y, this.width, this.height, a);
      for (int row = 0; row < 3; row++) {
         for (int col = 0; col < 9; col++) {
            ItemStack stack = mc.player.getInventory().getItem(9 + row * 9 + col);
            float sx = x + PAD + col * CELL;
            float sy = y + PAD + row * CELL;
            if (stack.isEmpty()) {
               SysHudKit.rect(c, sx + CELL / 2.0F - 0.75F, sy + CELL / 2.0F - 0.75F, 1.5F, 1.5F, 0.75F, SysHudKit.fade(SysHudKit.BORDER, a));
               continue;
            }

            float size = 0.7F;
            c.pushMatrix();
            c.pose().translate(sx + (CELL - 16.0F * size) / 2.0F, sy + (CELL - 16.0F * size) / 2.0F);
            c.pose().scale(size, size);
            c.item(stack, 0, 0);
            c.renderItemBar(stack, 0, 0);
            c.renderItemCooldown(stack, 0, 0);
            c.popMatrix();
            if (stack.getCount() > 1) {
               String count = String.valueOf(stack.getCount());
               SysHudKit.text(c, f, count, sx + CELL - f.width(count) - 0.5F, sy + CELL - f.height() - 0.5F, f.height(), SysHudKit.fade(SysHudKit.TEXT, a));
            }
         }
      }

      c.popMatrix();
   }

   @Override
   public float method254() {
      return this.shown;
   }
}
