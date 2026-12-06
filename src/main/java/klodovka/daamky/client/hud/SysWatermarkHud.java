package klodovka.daamky.client.hud;

import java.util.List;
import java.util.Locale;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.PlayerInfo;
import klodovka.daamky.Daamky;
import klodovka.daamky.client.settings.BooleanSetting;
import klodovka.daamky.utility.render.Interface;

/** Logo island: Daamky and the main numbers (FPS, ping, TPS, speed). */
public class SysWatermarkHud extends SysIslandHud {
   private final BooleanSetting showFps = new BooleanSetting("FPS", "FPS", true);
   private final BooleanSetting showPing = new BooleanSetting("Ping", "Ping", true);
   private final BooleanSetting showTps = new BooleanSetting("TPS", "TPS", true);
   private final BooleanSetting showBps = new BooleanSetting("Speed", "Speed", false);

   public SysWatermarkHud(String name, float x, float y, float w, float h, float ax, float ay, Interface.Type type) {
      super(name, x, y, w, h, ax, ay, type);
   }

   private String ping() {
      if (mc.player != null && mc.getConnection() != null) {
         PlayerInfo info = mc.getConnection().getPlayerInfo(mc.player.getUUID());
         return info == null ? "-" : String.valueOf(Math.max(0, info.getLatency()));
      }

      return "-";
   }

   @Override
   protected void collect(List<SysIslandHud.Seg> out) {
      out.add(new SysIslandHud.Seg(true).add("Daamky", true));
      if (this.showFps.isEnabled()) {
         out.add(new SysIslandHud.Seg(false).add(String.valueOf(Minecraft.getInstance().getFps()), true).add(" fps", false));
      }

      if (this.showPing.isEnabled()) {
         out.add(new SysIslandHud.Seg(false).add(this.ping(), true).add(" ms", false));
      }

      if (this.showTps.isEnabled()) {
         out.add(new SysIslandHud.Seg(false).add(String.format(Locale.US, "%.1f", Daamky.getInstance().getServerDetector().method1624()), true).add(" tps", false));
      }

      if (this.showBps.isEnabled()) {
         double bps = Math.hypot(mc.player.getX() - mc.player.xo, mc.player.getZ() - mc.player.zo) * 20.0;
         out.add(new SysIslandHud.Seg(false).add(String.format(Locale.US, "%.1f", bps), true).add(" bps", false));
      }
   }
}
