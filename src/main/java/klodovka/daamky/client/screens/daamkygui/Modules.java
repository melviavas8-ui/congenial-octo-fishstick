package klodovka.daamky.client.screens.daamkygui;

import java.awt.Color;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.function.BooleanSupplier;
import java.util.function.Consumer;
import java.util.function.DoubleConsumer;
import java.util.function.DoubleSupplier;
import java.util.function.Supplier;
import klodovka.daamky.Daamky;
import klodovka.daamky.DaamkyColor;
import klodovka.daamky.ModuleCategory;
import klodovka.daamky.base.Module;
import klodovka.daamky.client.hud.DaamkyHudElement;
import klodovka.daamky.client.modules.impl.render.InterfaceModule;
import klodovka.daamky.client.modules.impl.render.MenuModule;
import klodovka.daamky.client.screens.nlgui.style.DaamkyStyle;
import klodovka.daamky.client.settings.BindSetting;
import klodovka.daamky.client.settings.BooleanSetting;
import klodovka.daamky.client.settings.ButtonSetting;
import klodovka.daamky.client.settings.ColorSetting;
import klodovka.daamky.client.settings.GroupSetting;
import klodovka.daamky.client.settings.ModeSetting;
import klodovka.daamky.client.settings.MultiSelectSetting;
import klodovka.daamky.client.settings.SliderSetting;
import klodovka.daamky.client.settings.TextSetting;

/**
 * Bridge between the Daamky 1.1 GUI/HUD and the 1.2 module and settings system.
 * Values are read from and written to the real 1.2 Setting instances.
 * Categories: 0 Combat, 1 Movement, 2 Render, 3 Player, 4 Util, 6 Themes / interface.
 */
public final class Modules {
   private Modules() {
   }

   public abstract static class Setting {
      public final String name;
      private BooleanSupplier visible = () -> true;
      protected Runnable pull = () -> {
      };

      Setting(String name) {
         this.name = name == null ? "" : name;
      }

      public boolean isVisible() {
         try {
            this.pull.run();
            return this.visible.getAsBoolean();
         } catch (RuntimeException ignored) {
            return false;
         }
      }

      public void refresh() {
         try {
            this.pull.run();
         } catch (RuntimeException ignored) {
         }
      }

      @SuppressWarnings("unchecked")
      public <T extends Setting> T showIf(BooleanSupplier condition) {
         this.visible = condition == null ? () -> true : condition;
         return (T)this;
      }
   }

   public static final class Section extends Setting {
      public Section(String name) {
         super(name);
      }
   }

   public static class Bool extends Setting {
      public boolean value;
      private Consumer<Boolean> push;

      public Bool(String name, boolean value) {
         super(name);
         this.value = value;
         this.push = v -> this.value = v;
      }

      public void bind(BooleanSupplier getter, Consumer<Boolean> setter) {
         this.pull = () -> this.value = getter.getAsBoolean();
         this.push = setter;
         this.refresh();
      }

      public void set(boolean next) {
         if (next != this.value) {
            this.value = next;
            this.push.accept(next);
         }
      }

      public boolean on() {
         return this.value && this.isVisible();
      }
   }

   public static final class Slider extends Setting {
      public final float min;
      public final float max;
      public final float step;
      public final String suffix;
      public float value;
      private Consumer<Float> push;

      public Slider(String name, float value, float min, float max, float step, String suffix) {
         super(name);
         this.min = min;
         this.max = max;
         this.step = Math.max(1.0E-4F, step);
         this.suffix = suffix == null ? "" : suffix;
         this.value = value;
         this.push = v -> this.value = v;
      }

      public void bind(DoubleSupplier getter, DoubleConsumer setter) {
         this.pull = () -> this.value = (float)getter.getAsDouble();
         this.push = v -> setter.accept(v.doubleValue());
         this.refresh();
      }

      public void set(float v) {
         v = Math.round((v - this.min) / this.step) * this.step + this.min;
         v = Math.max(this.min, Math.min(this.max, v));
         if (Math.abs(v - this.value) > 1.0E-5F) {
            this.value = v;
            this.push.accept(v);
         }
      }

      public float frac() {
         return this.max <= this.min ? 0.0F : (this.value - this.min) / (this.max - this.min);
      }

      public String text() {
         String n = this.step >= 1.0F
            ? String.valueOf(Math.round(this.value))
            : String.format(Locale.ROOT, this.step >= 0.1F ? "%.1f" : "%.2f", this.value);
         return this.suffix.isEmpty() ? n : n + " " + this.suffix;
      }
   }

   public static final class Mode extends Setting {
      public String[] modes;
      public int index;
      public boolean open;
      private Supplier<String> getter;
      private Supplier<List<String>> choices;
      private Consumer<String> setter;

      public Mode(String name, int index, String... modes) {
         super(name);
         this.modes = modes == null ? new String[0] : modes.clone();
         this.index = this.modes.length == 0 ? 0 : Math.max(0, Math.min(this.modes.length - 1, index));
         this.getter = this::get;
         this.choices = () -> Arrays.asList(this.modes);
         this.setter = v -> this.select(v);
      }

      public void bind(Supplier<String> getter, Consumer<String> setter, Supplier<List<String>> choices) {
         this.getter = getter;
         this.setter = setter;
         this.choices = choices;
         this.pull = () -> {
            String current = getter.get();
            List<String> available = new ArrayList<>(choices.get());
            if (current != null && !available.contains(current)) {
               available.add(0, current);
            }

            this.modes = available.toArray(String[]::new);
            int found = -1;
            for (int i = 0; i < this.modes.length; i++) {
               if (Objects.equals(this.modes[i], current)) {
                  found = i;
                  break;
               }
            }

            if (found >= 0) {
               this.index = found;
            }
         };
         this.refresh();
      }

      public String get() {
         return this.modes.length == 0 ? "-" : this.modes[Math.max(0, Math.min(this.index, this.modes.length - 1))];
      }

      public void select(int i) {
         if (this.modes.length == 0) {
            return;
         }

         i = Math.max(0, Math.min(this.modes.length - 1, i));
         if (i != this.index) {
            this.index = i;
            this.setter.accept(this.modes[i]);
         }
      }

      public void select(String mode) {
         for (int i = 0; i < this.modes.length; i++) {
            if (this.modes[i].equals(mode)) {
               this.select(i);
               return;
            }
         }
      }

      public void next() {
         if (this.modes.length > 0) {
            this.select((this.index + 1) % this.modes.length);
         }
      }

      public void prev() {
         if (this.modes.length > 0) {
            this.select((this.index + this.modes.length - 1) % this.modes.length);
         }
      }
   }

   public static class Group extends Setting {
      public final List<Setting> children = new ArrayList<>();
      public boolean open = true;

      public Group(String name, Setting... children) {
         super(name);
         if (children != null) {
            this.children.addAll(Arrays.asList(children));
         }
      }

      @Override
      public boolean isVisible() {
         if (!super.isVisible()) {
            return false;
         }

         for (Setting child : this.children) {
            if (child.isVisible()) {
               return true;
            }
         }

         return this.children.isEmpty();
      }
   }

   public static final class Multi extends Group {
      private int selectedCount;

      public Multi(String name) {
         super(name);
      }

      public void bind(MultiSelectSetting setting) {
         this.children.clear();
         for (MultiSelectSetting.Entry entry : setting.getItems2()) {
            MultiOption option = new MultiOption(entry.getName());
            option.bind(entry::isEnabled, value -> {
               if (entry.isEnabled() != value) {
                  entry.toggle();
               }
            });
            this.children.add(option);
         }

         this.pull = () -> {
            int count = 0;
            for (Setting child : this.children) {
               child.refresh();
               if (child instanceof Bool b && b.value) {
                  count++;
               }
            }

            this.selectedCount = count;
         };
         this.refresh();
      }

      public int selectedCount() {
         this.refresh();
         return this.selectedCount;
      }
   }

   public static final class MultiOption extends Bool {
      public MultiOption(String name) {
         super(name, false);
      }
   }

   public static final class TextValue extends Setting {
      public String value = "";
      private Consumer<String> setter;

      public TextValue(String name) {
         super(name);
         this.setter = v -> this.value = v;
      }

      public void bind(Supplier<String> getter, Consumer<String> setter) {
         this.pull = () -> this.value = Objects.toString(getter.get(), "");
         this.setter = setter;
         this.refresh();
      }

      public void set(String text) {
         this.value = text == null ? "" : text;
         this.setter.accept(this.value);
      }

      public String text() {
         return this.value;
      }
   }

   public static final class ColorValue extends Setting {
      public Color value = Color.WHITE;
      private Consumer<Color> setter;

      public ColorValue(String name) {
         super(name);
         this.setter = v -> this.value = v;
      }

      public void bind(Supplier<Color> getter, Consumer<Color> setter) {
         this.pull = () -> this.value = getter.get() == null ? Color.WHITE : getter.get();
         this.setter = setter;
         this.refresh();
      }

      public void set(Color color) {
         this.value = color == null ? Color.WHITE : color;
         this.setter.accept(this.value);
      }

      public String text() {
         return String.format(Locale.ROOT, "#%02X%02X%02X", this.value.getRed(), this.value.getGreen(), this.value.getBlue());
      }
   }

   public static final class BindValue extends Setting {
      public KeyBind value = KeyBind.NONE;
      private Consumer<KeyBind> setter;

      public BindValue(String name) {
         super(name);
         this.setter = v -> this.value = v;
      }

      public void bind(Supplier<KeyBind> getter, Consumer<KeyBind> setter) {
         this.pull = () -> this.value = getter.get() == null ? KeyBind.NONE : getter.get();
         this.setter = setter;
         this.refresh();
      }

      public void set(KeyBind bind) {
         this.value = bind == null ? KeyBind.NONE : bind;
         this.setter.accept(this.value);
      }

      public String text() {
         return this.value.getDisplayName();
      }
   }

   public static final class Button extends Setting {
      private final Runnable action;

      public Button(String name, Runnable action) {
         super(name);
         this.action = action == null ? () -> {
         } : action;
      }

      public void press() {
         this.action.run();
      }
   }

   public static final class Mod {
      public final String name;
      public final String desc;
      public final int category;
      public boolean enabled;
      public int key = -1;
      public final List<Setting> settings = new ArrayList<>();
      private final Module source;
      private final BooleanSupplier enabledGet;
      private final Consumer<Boolean> enabledSet;

      private Mod(Module source, int category) {
         this.source = source;
         this.name = source.getName();
         this.desc = source.getDescription() == null ? "" : source.getDescription();
         this.category = category;
         this.enabledGet = source::isEnabled;
         this.enabledSet = v -> {
            if (source.isEnabled() != v) {
               source.toggle();
            }
         };
         this.refresh();
         BindValue moduleBind = new BindValue("Module Bind");
         moduleBind.bind(() -> KeyBind.keyboard(source.getKeyCode()), v -> source.setKeyCode(v.isMouse() ? -1 : (v.isBound() ? v.getCode() : -1)));
         this.settings.add(moduleBind);
         boolean ui = source == InterfaceModule.INSTANCE || source == MenuModule.INSTANCE;
         for (klodovka.daamky.client.settings.Setting raw : source.getSettings()) {
            if (ui && dead(raw)) {
               continue;
            }

            Setting adapted = adapt(raw);
            if (adapted != null) {
               this.settings.add(adapted);
            }
         }
      }

      private Mod(String name, String desc, int category, BooleanSupplier enabledGet, Consumer<Boolean> enabledSet, List<Setting> settings) {
         this.source = null;
         this.name = name;
         this.desc = desc;
         this.category = category;
         this.enabledGet = enabledGet;
         this.enabledSet = enabledSet;
         this.settings.addAll(settings);
         this.refresh();
      }

      public boolean hasSettings() {
         return !this.settings.isEmpty();
      }

      public List<Setting> flat() {
         return Modules.flat(this);
      }

      public void refresh() {
         this.enabled = this.enabledGet.getAsBoolean();
         this.key = this.source == null ? -1 : this.source.getKeyCode();
         for (Setting setting : this.settings) {
            setting.refresh();
         }
      }

      public void setEnabled(boolean value) {
         this.enabledSet.accept(value);
         this.enabled = this.enabledGet.getAsBoolean();
      }

      public void setBind(KeyBind value) {
         if (this.source != null && !value.isMouse()) {
            this.source.setKeyCode(value.isBound() ? value.getCode() : -1);
         }

         this.refresh();
      }

      public boolean hasBind() {
         return this.source != null && this.source.getKeyCode() > 0;
      }

      public String keyDisplay() {
         return this.source == null ? "None" : KeyBind.keyboard(this.source.getKeyCode()).getDisplayName();
      }

      public Module source() {
         return this.source;
      }
   }

   public static final List<Mod> ALL = new ArrayList<>();
   public static Mod HUD;

   private static int category(Module module) {
      if (module == InterfaceModule.INSTANCE || module == MenuModule.INSTANCE) {
         return 6;
      }

      ModuleCategory c = module.getCategory();
      if (c == null) {
         return 4;
      }

      return switch (c) {
         case COMBAT -> 0;
         case MOVEMENT -> 1;
         case RENDER -> 2;
         case PLAYER -> 3;
         case MISC -> 4;
         default -> -1;
      };
   }

   /** Builds the model once (the module list does not change while the game runs). */
   public static void ensureBound() {
      if (!ALL.isEmpty()) {
         return;
      }

      for (Module module : Daamky.getInstance().getModuleManager().getItems()) {
         // hidden modules are listed too; container modules (ESP, WorldTweaks, ...) only group other modules
         if (module == null || !module.getSurfacedModules().isEmpty()) {
            continue;
         }

         int cat = category(module);
         if (cat >= 0) {
            ALL.add(new Mod(module, cat));
         }
      }

      // theme selector
      Mode theme = new Mode("Theme", 0);
      theme.bind(
         () -> {
            DaamkyStyle cur = Daamky.getInstance().getStyleManager().getCurrentStyle();
            return cur == null ? "" : styleName(cur);
         },
         value -> {
            for (DaamkyStyle st : Daamky.getInstance().getStyleManager().getStyles()) {
               if (styleName(st).equals(value)) {
                  Daamky.getInstance().getStyleManager().setCurrentStyle(st);
                  return;
               }
            }
         },
         () -> {
            List<String> names = new ArrayList<>();
            for (DaamkyStyle st : Daamky.getInstance().getStyleManager().getStyles()) {
               names.add(styleName(st));
            }

            return names;
         }
      );
      ALL.add(new Mod("Theme", "Accent colour of the client", 6, () -> true, v -> {
      }, List.of(theme)));

      // Daamky HUD toggles
      DaamkyHudElement hud = DaamkyHudElement.I;
      if (hud != null) {
         List<Setting> hudSettings = new ArrayList<>();
         for (klodovka.daamky.client.settings.Setting raw : hud.method2058()) {
            Setting adapted = adapt(raw);
            if (adapted != null) {
               hudSettings.add(adapted);
            }
         }

         HUD = new Mod("HUD", "Watermark, module list, staff, target, potions, cooldowns, binds", 6, hud::isEnabled, hud::setEnabled, hudSettings);
         ALL.add(HUD);
      }

      ALL.sort((a, b) -> a.name.compareToIgnoreCase(b.name));
   }

   /** Settings of the old blur / outline / glass look and of the old menu: they do nothing any more, so they are hidden. */
   private static boolean dead(klodovka.daamky.client.settings.Setting raw) {
      String k = raw.getKey() == null ? "" : raw.getKey().toLowerCase(Locale.ROOT);
      return raw instanceof GroupSetting
         || k.contains("editor") || k.contains("blur") || k.contains("glass") || k.contains("glow") || k.contains("cosmetic")
         || k.contains("frost") || k.contains("glare") || k.contains("hud.outline") || k.contains("hud.density")
         || k.contains("interface.saturation") || k.contains("interface.corners") || k.startsWith("module.menu.");
   }

   private static String styleName(DaamkyStyle st) {
      return st.getName() != null && !st.getName().isBlank() ? st.getName() : "Style";
   }

   public static void refreshFromTarget() {
      ensureBound();
      for (Mod mod : ALL) {
         mod.refresh();
      }
   }

   private static Setting adapt(klodovka.daamky.client.settings.Setting raw) {
      Setting result = null;
      if (raw instanceof BooleanSetting s) {
         Bool b = new Bool(s.getName(), s.isEnabled());
         b.bind(s::isEnabled, v -> s.setEnabled(v));
         result = b;
      } else if (raw instanceof SliderSetting s) {
         Slider sl = new Slider(s.getName(), s.getValue3(), s.getMin(), s.getMax(), s.getFloatValue2(), s.getSuffix());
         sl.bind(s::getValue3, v -> s.method2400((float)v));
         result = sl;
      } else if (raw instanceof ModeSetting s) {
         Mode m = new Mode(s.getName(), 0);
         m.bind(
            () -> s.getValue2() == null ? "" : s.getValue2().getName(),
            value -> {
               for (ModeSetting.Entry e : s.getValues()) {
                  if (e.getName().equals(value)) {
                     s.set(e.getKey());
                     return;
                  }
               }
            },
            () -> {
               List<String> names = new ArrayList<>();
               for (ModeSetting.Entry e : s.getValues()) {
                  names.add(e.getName());
               }

               return names;
            }
         );
         result = m;
      } else if (raw instanceof MultiSelectSetting s) {
         Multi multi = new Multi(s.getName());
         multi.bind(s);
         result = multi;
      } else if (raw instanceof TextSetting s) {
         TextValue text = new TextValue(s.getName());
         text.bind(() -> s.getValue(), v -> {
            if (s.getEntry() == null || s.getEntry().method2123(v)) {
               s.setValue(v);
            }
         });
         result = text;
      } else if (raw instanceof ColorSetting s) {
         ColorValue color = new ColorValue(s.getName());
         color.bind(
            () -> {
               DaamkyColor d = s.getDaamkyColor();
               return new Color(d.getIntValue(), d.getIntValue2(), d.getIntValue3(), d.getIntValue4());
            },
            c -> s.setDaamkyColor(new DaamkyColor(c.getRed(), c.getGreen(), c.getBlue(), c.getAlpha()))
         );
         result = color;
      } else if (raw instanceof BindSetting s) {
         BindValue bind = new BindValue(s.getName());
         bind.bind(() -> KeyBind.keyboard(s.getKeyCode()), v -> s.setBind(v.isMouse() || !v.isBound() ? -1 : v.getCode(), 0));
         result = bind;
      } else if (raw instanceof ButtonSetting s) {
         result = new Button(s.getName(), () -> {
            Runnable r = s.getRunnable();
            if (r != null) {
               r.run();
            }
         });
      } else if (raw instanceof GroupSetting s) {
         Group group = new Group(s.getName());
         for (klodovka.daamky.client.settings.Setting child : s.getSettings()) {
            Setting adapted = adapt(child);
            if (adapted != null) {
               group.children.add(adapted);
            }
         }

         result = group;
      }

      if (result != null) {
         result.showIf(raw::isVisible);
      }

      return result;
   }

   public static List<Setting> rows(Mod mod) {
      List<Setting> out = new ArrayList<>();
      collect(mod.settings, out);
      return out;
   }

   private static void collect(List<Setting> in, List<Setting> out) {
      for (Setting s : in) {
         if (!s.isVisible()) {
            continue;
         }

         out.add(s);
         if (s instanceof Group g && g.open) {
            collect(g.children, out);
         }
      }
   }

   public static List<Setting> flat(Mod mod) {
      List<Setting> out = new ArrayList<>();
      flatten(mod.settings, out);
      return out;
   }

   private static void flatten(List<Setting> in, List<Setting> out) {
      for (Setting s : in) {
         out.add(s);
         if (s instanceof Group g) {
            flatten(g.children, out);
         }
      }
   }
}
