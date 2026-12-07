package klodovka.daamky.client.screens.daamkygui;

import klodovka.daamky.utility.misc.KeyName;

/** A key bind as the Daamky 1.1 GUI sees it (a keyboard key or a mouse button). */
public final class KeyBind {
   public static final KeyBind NONE = new KeyBind(false, -1);

   private final boolean mouse;
   private final int code;

   private KeyBind(boolean mouse, int code) {
      this.mouse = mouse;
      this.code = code;
   }

   public static KeyBind keyboard(int code) {
      return code <= 0 ? NONE : new KeyBind(false, code);
   }

   public static KeyBind mouse(int button) {
      return new KeyBind(true, button);
   }

   public boolean isMouse() {
      return this.mouse;
   }

   public int getCode() {
      return this.code;
   }

   public boolean isBound() {
      return this.mouse || this.code > 0;
   }

   public String getDisplayName() {
      if (this.mouse) {
         return "Mouse " + (this.code + 1);
      }

      if (this.code <= 0) {
         return "None";
      }

      String name = KeyName.method6701(this.code);
      return name == null || name.isEmpty() ? "None" : name;
   }
}
