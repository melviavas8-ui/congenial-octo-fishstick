package klodovka.daamky.client.screens.daamkygui;

import net.minecraft.resources.Identifier;
import org.joml.Matrix3x2f;

/** Icon textures of the Daamky 1.1 GUI (assets/daamky/textures/gui/...). */
public final class Img {
   private Img() {
   }

   public static Identifier id(String path) {
      return Identifier.fromNamespaceAndPath("daamky", "textures/gui/" + path);
   }

   public static boolean draw(Matrix3x2f m, String path, float x, float y, float w, float h, int color) {
      if (Gfx.ctx == null) {
         return false;
      }

      Gfx.with(m, () -> Gfx.ctx.drawTexture(id(path), x, y, w, h, Gfx.color(color)));
      return true;
   }

   public static String forIcon(int cp) {
      return switch (cp) {
         case Icons.COMBAT -> "category/combat.png";
         case Icons.MOVEMENT -> "category/movement.png";
         case Icons.RENDER -> "category/render.png";
         case Icons.PLAYER -> "category/player.png";
         case Icons.UTIL -> "category/util.png";
         case Icons.CONFIGS -> "category/configs.png";
         case Icons.THEMES -> "category/themes.png";
         case Icons.ITEMS -> "category/autobuy_items.png";
         case Icons.POWER -> "logout.png";
         case Icons.GEAR -> "gear.png";
         case Icons.SEARCH -> "search.png";
         case Icons.FOLDER -> "folder.png";
         case Icons.CLOSE -> "close.png";
         case Icons.ATOM -> "atom64.png";
         case Icons.CLIP -> "attach.png";
         default -> null;
      };
   }
}
