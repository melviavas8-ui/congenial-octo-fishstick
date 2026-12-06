package klodovka.daamky.client.hud;

import java.util.List;
import java.util.Locale;
import klodovka.daamky.client.settings.BooleanSetting;
import klodovka.daamky.utility.misc.ScoreboardParser;
import klodovka.daamky.utility.render.Interface;

/** Coordinates island: x / y / z and, optionally, the speed in blocks per second. */
public class SysCoordsHud extends SysIslandHud {
   private final BooleanSetting showBps = new BooleanSetting("Speed", "Speed", true);

   public SysCoordsHud(String name, float x, float y, float w, float h, float ax, float ay, Interface.Type type) {
      super(name, x, y, w, h, ax, ay, type);
   }

   @Override
   protected void collect(List<SysIslandHud.Seg> out) {
      int x = (int)mc.player.getX();
      int y = (int)mc.player.getY();
      int z = (int)mc.player.getZ();
      if (ScoreboardParser.isActive()) {
         x = ScoreboardParser.method7069(x);
         z = ScoreboardParser.method7070(z);
      }

      out.add(new SysIslandHud.Seg(false).add("x ", false).add(String.valueOf(x), true).add("  y ", false).add(String.valueOf(y), true).add("  z ", false).add(String.valueOf(z), true));
      if (this.showBps.isEnabled()) {
         double bps = Math.hypot(mc.player.getX() - mc.player.xo, mc.player.getZ() - mc.player.zo) * 20.0;
         out.add(new SysIslandHud.Seg(false).add(String.format(Locale.US, "%.1f", bps), true).add(" bps", false));
      }
   }
}
