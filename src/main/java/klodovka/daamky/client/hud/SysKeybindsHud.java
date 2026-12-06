package klodovka.daamky.client.hud;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import klodovka.daamky.Daamky;
import klodovka.daamky.base.Module;
import klodovka.daamky.utility.misc.KeyName;
import klodovka.daamky.utility.render.Interface;

/** Enabled modules that have a key bind: the module name and its key. */
public class SysKeybindsHud extends SysListHud {
   public SysKeybindsHud(String name, float x, float y, float w, float h, float ax, float ay, Interface.Type type) {
      super(name, x, y, w, h, ax, ay, type);
   }

   @Override
   protected String title() {
      return "Keybinds";
   }

   @Override
   protected String emptyText() {
      return "No bound modules";
   }

   @Override
   protected void collect(List<SysListHud.Row> out) {
      List<Module> mods = new ArrayList<>();
      for (Module m : Daamky.getInstance().getModuleManager().getItems()) {
         if (m != null && m.isEnabled() && m.getKeyCode() != -1) {
            mods.add(m);
         }
      }

      mods.sort(Comparator.comparing(m -> m.getName().toLowerCase(Locale.ROOT)));
      for (Module m : mods) {
         out.add(new SysListHud.Row(m.getName(), m.getName(), KeyName.method6702(m.getKeyCode(), m.getKeyModifiers()), SysHudKit.accent()));
      }
   }
}
