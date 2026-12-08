package klodovka.daamky.client.hud;

import klodovka.daamky.client.screens.daamkygui.DaamkyHud;
import klodovka.daamky.client.settings.BooleanSetting;
import klodovka.daamky.client.settings.SliderSetting;
import klodovka.daamky.utility.render.Interface;
import klodovka.daamky.utility.render.display.base.CustomDrawContext;
import klodovka.daamky.utility.render.display.base.MenuDrawContext;

/**
 * Hosts the Daamky 1.1 HUD (see {@link DaamkyHud}). It is drawn only while the Menu style is "Daamky";
 * the Sys* elements are drawn only in the "System" style. The elements of the 1.1 HUD are placed and dragged
 * (in the chat) by DaamkyHud itself, so this element reports no size of its own.
 */
public class DaamkyHudElement extends Interface {
   public static DaamkyHudElement I;

   private final BooleanSetting watermark = new BooleanSetting("Watermark", "Watermark", true);
   private final BooleanSetting watermarkLower = new BooleanSetting("Watermark lowercase", "Watermark lowercase", false);
   private final SliderSetting watermarkSize = new SliderSetting("Watermark size", 9.0F, 6.0F, 14.0F, 1.0F, "", "px", null, null);
   private final BooleanSetting arrayList = new BooleanSetting("Module list", "Module list", true);
   private final BooleanSetting arrayGlow = new BooleanSetting("Module list glow", "Module list glow", false);
   private final BooleanSetting arrayLower = new BooleanSetting("Module list lowercase", "Module list lowercase", false);
   private final BooleanSetting staff = new BooleanSetting("Staff viewer", "Staff viewer", true);
   private final BooleanSetting target = new BooleanSetting("Target HUD", "Target HUD", true);
   private final BooleanSetting targetTest = new BooleanSetting("Target HUD preview", "Target HUD preview", false);
   private final BooleanSetting potions = new BooleanSetting("Potions", "Potions", true);
   private final BooleanSetting cooldowns = new BooleanSetting("Cooldowns", "Cooldowns", true);
   private final BooleanSetting keybinds = new BooleanSetting("Keybinds", "Keybinds", true);

   public DaamkyHudElement(String name, float x, float y, float w, float h, float ax, float ay, Interface.Type type) {
      super(name, x, y, w, h, ax, ay, type);
      I = this;
      this.setEnabled(true);
   }

   public static boolean active() {
      return I != null && I.isEnabled();
   }

   public static boolean wmOn() {
      return I != null && I.watermark.isEnabled();
   }

   public static boolean wmLower() {
      return I != null && I.watermarkLower.isEnabled();
   }

   public static float wmSize() {
      return I == null ? 9.0F : I.watermarkSize.getValue3();
   }

   public static boolean arrOn() {
      return I != null && I.arrayList.isEnabled();
   }

   public static boolean arrGlow() {
      return I != null && I.arrayGlow.isEnabled();
   }

   public static boolean arrLower() {
      return I != null && I.arrayLower.isEnabled();
   }

   public static boolean svOn() {
      return I != null && I.staff.isEnabled();
   }

   public static boolean thOn() {
      return I != null && I.target.isEnabled();
   }

   public static boolean thTest() {
      return I != null && I.targetTest.isEnabled();
   }

   public static boolean poOn() {
      return I != null && I.potions.isEnabled();
   }

   public static boolean cdOn() {
      return I != null && I.cooldowns.isEnabled();
   }

   public static boolean kbOn() {
      return I != null && I.keybinds.isEnabled();
   }

   @Override
   public void method8(CustomDrawContext c) {
      // width / height stay 0: the HUD elements of DaamkyHud handle their own dragging
      if (!klodovka.daamky.client.modules.impl.render.MenuModule.INSTANCE.isDaamkyStyle()) {
         return;
      }

      if (c instanceof MenuDrawContext) {
         DaamkyHud.render(c);
      }
   }
}
