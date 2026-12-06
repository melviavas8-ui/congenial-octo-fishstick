package klodovka.daamky.client.hud;

import com.mojang.authlib.GameProfile;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import net.minecraft.client.multiplayer.PlayerInfo;
import net.minecraft.network.chat.Component;
import net.minecraft.world.level.GameType;
import klodovka.daamky.Daamky;
import klodovka.daamky.utility.render.Interface;

/** Staff members that are online (found in the tab list): name, their prefix, a dim dot while vanished. */
public class SysStaffHud extends SysListHud {
   private static final Set<String> KEYWORDS = Set.of("helper", "ᴀдмин", "moder", "staff", "admin", "curator", "стажёр", "сотрудник", "помощник", "админ", "модер");

   public SysStaffHud(String name, float x, float y, float w, float h, float ax, float ay, Interface.Type type) {
      super(name, x, y, w, h, ax, ay, type);
   }

   @Override
   protected String title() {
      return "Staff";
   }

   @Override
   protected String emptyText() {
      return "Nobody online";
   }

   private static boolean prefixMatches(String prefix) {
      String low = prefix.toLowerCase(Locale.US);
      for (String key : KEYWORDS) {
         if (low.contains(key)) {
            return true;
         }
      }

      return false;
   }

   @Override
   protected void collect(List<SysListHud.Row> out) {
      if (mc.getConnection() == null) {
         return;
      }

      for (PlayerInfo info : mc.getConnection().getOnlinePlayers()) {
         GameProfile profile = info.getProfile();
         Component display = info.getTabListDisplayName();
         if (profile == null) {
            continue;
         }

         String name = profile.name();
         boolean known = Daamky.getInstance().getStaffName().method1668(name);
         if (display == null && !known) {
            continue;
         }

         String full = display != null ? display.getString() : name;
         String prefix = full.replace(name, "").trim();
         if (known || prefixMatches(prefix) && prefix.length() >= 2) {
            boolean vanished = info.getGameMode() == GameType.SPECTATOR;
            String shownPrefix = vanished ? "vanish" : (prefix.isEmpty() ? "staff" : prefix);
            out.add(new SysListHud.Row(name, name, shownPrefix, vanished ? SysHudKit.DIM : SysHudKit.BAD));
         }
      }
   }
}
