package klodovka.daamky.client.screens.daamkygui;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import klodovka.daamky.Daamky;
import klodovka.daamky.utility.api.Manager;

/** Config actions of the Daamky 1.1 GUI (list, save, load, delete, open folder) on the 1.2 config manager. */
public final class ConfigsBridge {
   public static final int OK = 0;
   public static final int ERROR = 1;
   public static final int INFO = 2;

   /** Text typed into the "config name" field. */
   public static String name = "";
   /** Config currently selected in the list (file name without extension), or null. */
   public static String selected;

   private static String status = "";
   private static int statusKind;
   private static long statusUntil;
   private static List<String> cache = List.of();
   private static long cacheAt;

   private ConfigsBridge() {
   }

   private static Manager manager() {
      return Daamky.getInstance().getManager();
   }

   public static List<String> list() {
      if (System.currentTimeMillis() - cacheAt > 2000L) {
         refresh();
      }

      return cache;
   }

   public static void refresh() {
      cacheAt = System.currentTimeMillis();
      List<String> out = new ArrayList<>();
      try {
         for (String n : manager().method7785()) {
            if (n.toLowerCase(Locale.ROOT).endsWith(".daamky")) {
               out.add(n.substring(0, n.length() - 7));
            }
         }
      } catch (RuntimeException ignored) {
      }

      out.sort(String.CASE_INSENSITIVE_ORDER);
      cache = List.copyOf(out);
      if (selected != null && !cache.contains(selected)) {
         selected = null;
      }
   }

   /** Saves under the typed name, or overwrites the selected config when the field is empty. */
   public static void save() {
      String raw = name == null ? "" : name.trim();
      boolean ok;
      String target;
      if (raw.isEmpty()) {
         target = selected;
         if (target == null) {
            report(ERROR, "Enter a config name");
            return;
         }

         ok = manager().method7779(target);
      } else {
         target = raw;
         ok = manager().method7780(raw, true, true, true);
      }

      if (ok) {
         name = "";
         refresh();
         selected = target;
         report(OK, "Saved: " + target);
      } else {
         report(ERROR, "Could not save");
      }
   }

   public static void loadSelected() {
      String target = selected;
      if (target == null) {
         report(ERROR, "Select a config in the list");
         return;
      }

      if (manager().method7766(target)) {
         Modules.refreshFromTarget();
         report(OK, "Loaded: " + target);
      } else {
         report(ERROR, "Could not load");
      }
   }

   public static void deleteSelected() {
      String target = selected;
      if (target == null) {
         report(ERROR, "Select a config in the list");
         return;
      }

      if (manager().method7786(target)) {
         selected = null;
         refresh();
         report(OK, "Deleted: " + target);
      } else {
         report(ERROR, "Could not delete");
      }
   }

   public static void openFolder() {
      try {
         com.mojang.blaze3d.Blaze3D.openPath(Manager.file.toPath());
         report(INFO, "Folder opened");
      } catch (RuntimeException e) {
         report(INFO, "Folder: " + Manager.file.getAbsolutePath());
      }
   }

   public static String status() {
      return System.currentTimeMillis() > statusUntil ? "" : status;
   }

   public static int statusKind() {
      return statusKind;
   }

   private static void report(int kind, String text) {
      status = text;
      statusKind = kind;
      statusUntil = System.currentTimeMillis() + (kind == INFO ? 6000L : 4000L);
   }
}
