package klodovka.daamky.client.hud;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.resources.language.I18n;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.effect.MobEffectInstance;
import klodovka.daamky.DaamkyColor;
import klodovka.daamky.utility.render.Interface;

/** Active potion effects: name with level, remaining time, a dot that shows good / bad. */
public class SysPotionsHud extends SysListHud {
   public SysPotionsHud(String name, float x, float y, float w, float h, float ax, float ay, Interface.Type type) {
      super(name, x, y, w, h, ax, ay, type);
   }

   @Override
   protected String title() {
      return "Potions";
   }

   @Override
   protected String emptyText() {
      return "No effects";
   }

   @Override
   protected void collect(List<SysListHud.Row> out) {
      List<MobEffectInstance> effects = new ArrayList<>(mc.player.getActiveEffectsMap().values());
      effects.sort((a, b) -> {
         boolean ga = a.getEffect().value().getCategory() == MobEffectCategory.BENEFICIAL;
         boolean gb = b.getEffect().value().getCategory() == MobEffectCategory.BENEFICIAL;
         if (ga != gb) {
            return ga ? -1 : 1;
         }

         return Integer.compare(b.getDuration(), a.getDuration());
      });

      for (MobEffectInstance e : effects) {
         MobEffectCategory cat = e.getEffect().value().getCategory();
         DaamkyColor dot = cat == MobEffectCategory.BENEFICIAL ? SysHudKit.GOOD : (cat == MobEffectCategory.HARMFUL ? SysHudKit.BAD : SysHudKit.MUTED);
         String id = e.getEffect().value().getDescriptionId();
         String name = I18n.get(id) + (e.getAmplifier() > 0 ? " " + (e.getAmplifier() + 1) : "");
         String time;
         if (e.isInfiniteDuration()) {
            time = "inf";
         } else {
            int sec = Math.max(0, e.getDuration() / 20);
            time = sec / 60 + ":" + String.format("%02d", sec % 60);
         }

         out.add(new SysListHud.Row(id + e.getAmplifier(), name, time, dot));
      }
   }
}
