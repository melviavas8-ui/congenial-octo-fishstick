package klodovka.daamky.client.screens.sysgui;

import java.awt.Color;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.CharacterEvent;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;
import klodovka.daamky.Daamky;
import klodovka.daamky.DaamkyColor;
import klodovka.daamky.MinecraftAccess;
import klodovka.daamky.ModuleCategory;
import klodovka.daamky.base.Module;
import klodovka.daamky.base.font.Font;
import klodovka.daamky.base.font.Fonts;
import klodovka.daamky.client.screens.nlgui.MenuGlyph;
import klodovka.daamky.client.settings.BindSetting;
import klodovka.daamky.client.settings.BooleanSetting;
import klodovka.daamky.client.settings.ButtonSetting;
import klodovka.daamky.client.settings.ColorSetting;
import klodovka.daamky.client.settings.GroupSetting;
import klodovka.daamky.client.settings.ModeSetting;
import klodovka.daamky.client.settings.MultiSelectSetting;
import klodovka.daamky.client.settings.Setting;
import klodovka.daamky.client.settings.SliderSetting;
import klodovka.daamky.client.settings.TextSetting;
import klodovka.daamky.utility.misc.KeyCompat;
import klodovka.daamky.utility.misc.KeyName;
import klodovka.daamky.utility.render.display.base.MenuDrawContext;
import klodovka.daamky.utility.render.display.base.ProxyDotRadiusData;

/**
 * Daamky "System" style ClickGUI (v2): fully animated.
 * <p>
 * It is NOT drawn from Screen#extractRenderState. Like the old menu, it is drawn from the
 * ScreenRenderEvent that MenuModule receives (see {@link #renderTop(MenuDrawContext)}),
 * because that is the phase where the project's own shaders/fonts are allowed to draw.
 * <p>
 * Animations: window open/close (fade + scale + slide), staggered sidebar and panels,
 * sliding selection pill, title cross-fade, panel glide when the layout changes,
 * smooth collapse of panels, dropdowns, groups and colour pickers, toggle ripple,
 * checkbox pop, smooth sliders, hover fades everywhere, scrollbar fade, caret blink.
 */
public class SystemGuiScreen extends Screen implements MinecraftAccess {
   // ---- layout (logical units, same unit system as NLMenuScreen) ----
   private static final float W = 520.0F;
   private static final float H = 300.0F;
   private static final float SB = 96.0F;
   private static final float PAD = 6.0F;
   private static final float TOP = 24.0F;
   private static final float GAP = 6.0F;
   private static final float HEAD = 22.0F;
   private static final float NAME_H = 10.0F;
   private static final float DESC_LH = 6.6F;
   private static final float NAV_Y0 = 45.0F;
   private static final float NAV_STEP = 15.5F;

   // ---- palette: black / graphite, calm light accent ----
   private static final DaamkyColor C_WIN = new DaamkyColor(9, 9, 10, 255);
   private static final DaamkyColor C_SIDE = new DaamkyColor(7, 7, 8, 255);
   private static final DaamkyColor C_PANEL = new DaamkyColor(14, 14, 15, 255);
   private static final DaamkyColor C_FIELD = new DaamkyColor(20, 20, 22, 255);
   private static final DaamkyColor C_HOVER = new DaamkyColor(26, 26, 29, 255);
   private static final DaamkyColor C_BORDER = new DaamkyColor(33, 33, 37, 255);
   private static final DaamkyColor C_TEXT = new DaamkyColor(238, 238, 241, 255);
   private static final DaamkyColor C_MUTED = new DaamkyColor(142, 142, 150, 255);
   private static final DaamkyColor C_DIM = new DaamkyColor(92, 92, 99, 255);
   private static final DaamkyColor C_ACCENT = new DaamkyColor(236, 236, 240, 255);
   private static final DaamkyColor C_OFF = new DaamkyColor(40, 40, 45, 255);
   private static final DaamkyColor C_KNOB_ON = new DaamkyColor(12, 12, 13, 255);

   private static final ModuleCategory[] CATEGORIES = {
      ModuleCategory.COMBAT, ModuleCategory.MOVEMENT, ModuleCategory.RENDER, ModuleCategory.PLAYER, ModuleCategory.MISC
   };

   private record K(Object o, String t) {
   }

   private static final class Hit {
      final float x;
      final float y;
      final float w;
      final float h;
      final boolean content;
      final Runnable left;
      final Runnable right;

      Hit(float x, float y, float w, float h, boolean content, Runnable left, Runnable right) {
         this.x = x;
         this.y = y;
         this.w = w;
         this.h = h;
         this.content = content;
         this.left = left;
         this.right = right;
      }

      boolean contains(float px, float py) {
         return px >= this.x && px <= this.x + this.w && py >= this.y && py <= this.y + this.h;
      }
   }

   private interface DragFn {
      void apply(float ratio);
   }

   // ---- animation state ----
   private final Map<Object, float[]> states = new HashMap<>();
   private final Map<Module, float[]> pos = new HashMap<>();
   private final Map<Module, long[]> appear = new HashMap<>();
   private final Map<Module, Boolean> lastState = new HashMap<>();
   private final Map<Module, Long> toggledAt = new HashMap<>();
   private final Map<Module, Boolean> collapsed = new HashMap<>();
   private final Set<Setting> opened = new HashSet<>();
   private final Map<String, List<String>> wrapCache = new HashMap<>();
   private final Map<Module, Float> heightCache = new HashMap<>();
   private final Map<Module, List<Setting>> settingsCache = new HashMap<>();
   private final List<Hit> hits = new ArrayList<>();

   private ModuleCategory category;
   private String search = "";
   private boolean searchFocus;
   private float scroll;
   private float scrollTarget;
   private float maxScroll;
   private long scrollAt;
   private Module bindModule;
   private BindSetting bindSetting;
   private TextSetting editText;
   private DragFn drag;
   private float dragX;
   private float dragW;
   private long lastSliderSound;
   private boolean mouseDown;

   private boolean closing;
   private boolean finished;
   private boolean reported;
   private float openV;
   private int epoch;
   private String titleCur = "All";
   private String titlePrev = "";
   private long titleAt;
   private float selY = Float.NaN;

   // time
   private long openedAt = System.currentTimeMillis();
   private long lastNs;
   private long now = System.currentTimeMillis();
   private long animUntil;
   private float dt = 0.016F;
   private int frame;
   private int scissorDepth;

   // transform of the last rendered frame
   private float ox;
   private float oy;
   private float scale = 1.0F;
   private float alpha = 1.0F;
   private float localAlpha = 1.0F;
   private float rowOn = 1.0F;
   private boolean hitsOn = true;
   private float mx;
   private float my;

   public SystemGuiScreen() {
      super(Component.empty());
   }

   // =====================================================================
   //  tiny animation toolkit
   // =====================================================================

   private float smooth(Object key, float target, float speed) {
      float[] s = this.states.get(key);
      if (s == null) {
         s = new float[]{target, this.frame};
         this.states.put(key, s);
         return target;
      }

      if ((int)s[1] != this.frame) {
         s[0] += (target - s[0]) * (1.0F - (float)Math.exp(-this.dt * speed));
         if (Math.abs(target - s[0]) < 0.002F) {
            s[0] = target;
         }

         s[1] = this.frame;
      }

      return s[0];
   }

   private float anim(Object key, boolean on, float speed) {
      return Mth.clamp(this.smooth(key, on ? 1.0F : 0.0F, speed), 0.0F, 1.0F);
   }

   private static float ease(float t) {
      float c = Mth.clamp(t, 0.0F, 1.0F);
      float i = 1.0F - c;
      return 1.0F - i * i * i;
   }

   /** 0..1 progress of an entrance that starts delayMs after the window opened. */
   private float stage(long delayMs, long durMs) {
      return ease((this.now - this.openedAt - delayMs) / (float)durMs);
   }

   private DaamkyColor k(DaamkyColor c) {
      float a = this.alpha * this.localAlpha;
      return a >= 0.999F ? c : c.method7294(a);
   }

   private DaamkyColor txtCol() {
      return C_MUTED.method7295(C_TEXT, this.rowOn);
   }

   // =====================================================================
   //  sounds (the same events the old menu used)
   // =====================================================================

   private void sfx(int id) {
      try {
         var s = Daamky.getInstance().getClientSounds();
         switch (id) {
            case 2 -> s.method1561(s.soundEvent2);
            case 3 -> s.method1561(s.soundEvent3);
            case 4 -> s.method1561(s.soundEvent4);
            case 5 -> s.method1561(s.soundEvent5);
            case 6 -> s.method1561(s.soundEvent6);
            case 7 -> s.method1561(s.soundEvent7);
            case 8 -> s.method1561(s.soundEvent8);
            case 9 -> s.method1561(s.soundEvent9);
            case 10 -> s.method1561(s.soundEvent10);
            case 11 -> s.method1561(s.soundEvent11);
            case 12 -> s.method1561(s.soundEvent12);
            case 13 -> s.method1561(s.soundEvent13);
            case 14 -> s.method1561(s.soundEvent14);
            default -> {
            }
         }
      } catch (Throwable ignored) {
      }
   }

   // =====================================================================
   //  drawing helpers
   // =====================================================================

   private void rr(MenuDrawContext c, float x, float y, float w, float h, float r, DaamkyColor col) {
      c.drawRoundedRect(x, y, w, h, ProxyDotRadiusData.method8069(r), this.k(col));
   }

   private void bd(MenuDrawContext c, float x, float y, float w, float h, float r, DaamkyColor col) {
      c.drawRoundedBorder(x, y, w, h, 0.5F, ProxyDotRadiusData.method8069(r), this.k(col));
   }

   private void txt(MenuDrawContext c, Font f, String s, float x, float y, DaamkyColor col) {
      if (s != null && !s.isEmpty()) {
         c.drawText(f, s, x, y, this.k(col));
      }
   }

   private static Font fTitle() {
      return Fonts.NEW_SEMIBOLD.getFont(6.6F);
   }

   private static Font fHead() {
      return Fonts.NEW_SEMIBOLD.getFont(5.8F);
   }

   private static Font fName() {
      return Fonts.NEW_MEDIUM.getFont(5.4F);
   }

   private static Font fDesc() {
      return Fonts.NEW_REGULAR.getFont(4.5F);
   }

   private boolean over(float x, float y, float w, float h) {
      return this.mx >= x && this.mx <= x + w && this.my >= y && this.my <= y + h;
   }

   private void clip(MenuDrawContext c, float x, float y, float w, float h) {
      c.draw();
      c.enableScissor(x, y, x + Math.max(0.0F, w), y + Math.max(0.0F, h));
      this.scissorDepth++;
   }

   private void unclip(MenuDrawContext c) {
      c.draw();
      c.disableScissor();
      this.scissorDepth--;
   }

   private void hit(MenuDrawContext c, boolean content, float x, float y, float w, float h, Runnable left, Runnable right) {
      if (c != null && this.hitsOn) {
         this.hits.add(new Hit(x, y, w, h, content, left, right));
      }
   }

   private List<String> wrap(Font f, String text, float maxW, int maxLines) {
      if (text == null || text.isEmpty()) {
         return List.of();
      }

      String key = text + "|" + (int)maxW + "|" + maxLines;
      List<String> cached = this.wrapCache.get(key);
      if (cached != null) {
         return cached;
      }

      List<String> out = new ArrayList<>();
      String[] words = text.split(" ");
      StringBuilder line = new StringBuilder();
      for (String word : words) {
         String test = line.length() == 0 ? word : line + " " + word;
         if (f.width(test) <= maxW || line.length() == 0) {
            line = new StringBuilder(test);
         } else {
            out.add(line.toString());
            line = new StringBuilder(word);
         }
      }

      if (line.length() > 0) {
         out.add(line.toString());
      }

      if (out.size() > maxLines) {
         List<String> cut = new ArrayList<>(out.subList(0, maxLines));
         StringBuilder tail = new StringBuilder(cut.get(maxLines - 1));
         for (int i = maxLines; i < out.size(); i++) {
            tail.append(' ').append(out.get(i));
         }

         cut.set(maxLines - 1, f.clip(tail.toString(), maxW));
         out = cut;
      }

      for (int i = 0; i < out.size(); i++) {
         if (f.width(out.get(i)) > maxW) {
            out.set(i, f.clip(out.get(i), maxW));
         }
      }

      this.wrapCache.put(key, out);
      return out;
   }

   /** Called after any change that can alter heights; heights are re-measured every frame while animating. */
   private void invalidate() {
      this.heightCache.clear();
      this.animUntil = System.currentTimeMillis() + 650L;
   }

   private static String keyLabel(int code) {
      if (code <= 0) {
         return "None";
      }

      String s = KeyName.method6701(code);
      return s == null || s.isEmpty() ? "None" : s;
   }

   private static String fmt(SliderSetting s) {
      float v = s.getValue3();
      float step = s.getFloatValue2();
      String num;
      if (step >= 1.0F) {
         num = String.valueOf(Math.round(v));
      } else if (step >= 0.1F) {
         num = String.format(Locale.ROOT, "%.1f", v);
      } else {
         num = String.format(Locale.ROOT, "%.2f", v);
      }

      String suffix = s.getSuffix();
      return suffix == null || suffix.isEmpty() ? num : num + " " + suffix;
   }

   // =====================================================================
   //  data
   // =====================================================================

   private List<Module> visibleModules() {
      String q = this.search.trim().toLowerCase(Locale.ROOT);
      List<Module> out = new ArrayList<>();
      for (Module m : Daamky.getInstance().getModuleManager().getItems()) {
         if (m == null || m.isHidden() || m.getCategory() == ModuleCategory.THEMES) {
            continue;
         }

         if (this.category != null && m.getCategory() != this.category) {
            continue;
         }

         if (!q.isEmpty() && !m.getName().toLowerCase(Locale.ROOT).contains(q)) {
            continue;
         }

         out.add(m);
      }

      out.sort(Comparator.comparing(m -> m.getName().toLowerCase(Locale.ROOT)));
      return out;
   }

   private static List<Setting> visibleSettings(List<Setting> all) {
      List<Setting> out = new ArrayList<>();
      for (Setting s : all) {
         if (s != null && s.isVisible()) {
            out.add(s);
         }
      }

      return out;
   }

   // =====================================================================
   //  lifecycle (driven by MenuModule)
   // =====================================================================

   /** Starts the closing animation. The module keeps running until {@link #isFinish()} turns true. */
   public void requestClose() {
      if (!this.closing) {
         this.closing = true;
         this.searchFocus = false;
         this.editText = null;
         this.bindModule = null;
         this.bindSetting = null;
         this.drag = null;
         this.sfx(2);
      }
   }

   /** True while a text field, the search box or a key capture is active (the menu key must not toggle the menu then). */
   public boolean isCapturingInput() {
      return this.searchFocus || this.editText != null || this.bindModule != null || this.bindSetting != null;
   }

   public boolean isFinish() {
      return this.closing && this.openV <= 0.02F;
   }

   @Override
   public void onClose() {
      this.requestClose();
   }

   // =====================================================================
   //  render
   // =====================================================================

   /** The screen itself draws nothing: everything is drawn from renderTop(). */
   @Override
   public void extractRenderState(GuiGraphicsExtractor context, int mouseX, int mouseY, float deltaTicks) {
   }

   @Override
   public void extractBackground(GuiGraphicsExtractor context, int mouseX, int mouseY, float deltaTicks) {
   }

   /** Called by MenuModule from the ScreenRenderEvent. */
   public void renderTop(MenuDrawContext c) {
      try {
         this.renderFrame(c);
      } catch (Throwable t) {
         while (this.scissorDepth > 0) {
            c.disableScissor();
            this.scissorDepth--;
         }

         if (!this.reported) {
            this.reported = true;
            t.printStackTrace();
         }
      }
   }

   private void renderFrame(MenuDrawContext c) {
      long ns = System.nanoTime();
      this.dt = this.lastNs == 0L ? 0.016F : Math.min(0.05F, (ns - this.lastNs) / 1.0E9F);
      this.lastNs = ns;
      this.now = System.currentTimeMillis();
      this.frame++;

      float gw = mc.getWindow().getGuiScaledWidth();
      float gh = mc.getWindow().getGuiScaledHeight();
      float fit = Math.min(1.0F, Math.min(gw * 0.94F / W, gh * 0.92F / H));

      // window open / close animation
      this.openV += ((this.closing ? 0.0F : 1.0F) - this.openV) * (1.0F - (float)Math.exp(-this.dt * (this.closing ? 16.0F : 13.0F)));
      if (!this.closing && this.openV > 0.995F) {
         this.openV = 1.0F;
      }

      float o = Mth.clamp(this.openV, 0.0F, 1.0F);
      this.alpha = o;
      this.localAlpha = 1.0F;
      this.scale = fit * (0.93F + 0.07F * o);
      this.ox = (gw - W * this.scale) / 2.0F;
      this.oy = (gh - H * this.scale) / 2.0F + (1.0F - o) * 14.0F * fit;
      this.mx = (c.getMouseX() - this.ox) / this.scale;
      this.my = (c.getMouseY() - this.oy) / this.scale;

      if (this.frame % 40 == 0) {
         this.settingsCache.clear();
         if (this.now >= this.animUntil) {
            this.heightCache.clear();
         }
      }

      float f = 1.0F - (float)Math.exp(-this.dt * 14.0F);
      this.scroll += (this.scrollTarget - this.scroll) * f;
      if (Math.abs(this.scrollTarget - this.scroll) < 0.04F) {
         this.scroll = this.scrollTarget;
      }

      this.hits.clear();
      this.hitsOn = !this.closing;
      c.pushMatrix();
      try {
         c.pose().translate(this.ox, this.oy);
         c.pose().scale(this.scale, this.scale);

         // window
         this.rr(c, 0.0F, 0.0F, W, H, 10.0F, C_WIN);
         this.rr(c, 0.0F, 0.0F, SB, H, 10.0F, C_SIDE);
         this.rr(c, SB - 12.0F, 0.0F, 12.0F, H, 0.0F, C_SIDE);
         this.rr(c, SB, 0.0F, 0.5F, H, 0.0F, C_BORDER);
         this.bd(c, 0.0F, 0.0F, W, H, 10.0F, C_BORDER);

         this.drawSidebar(c);
         this.drawTopBar(c);
         this.drawContent(c);
         c.draw();
      } finally {
         c.popMatrix();
      }
   }

   // ---------------------------------------------------------------------
   //  sidebar
   // ---------------------------------------------------------------------

   private void drawSidebar(MenuDrawContext c) {
      float st = this.stage(0L, 320L);
      this.localAlpha = st;
      this.rr(c, 12.0F, 11.0F, 8.0F, 8.0F, 2.5F, C_ACCENT);
      this.rr(c, 14.5F, 13.5F, 3.0F, 3.0F, 1.0F, C_SIDE);
      this.txt(c, fTitle(), "Daamky", 25.0F, 15.0F - fTitle().height() / 2.0F, C_TEXT);

      this.localAlpha = this.stage(60L, 300L);
      this.txt(c, fDesc(), "Client categories", 12.0F, 34.0F, C_DIM);

      // sliding selection pill
      int selIndex = 0;
      for (int i = 0; i < CATEGORIES.length; i++) {
         if (CATEGORIES[i] == this.category) {
            selIndex = i + 1;
         }
      }

      float targetY = NAV_Y0 + selIndex * NAV_STEP;
      if (Float.isNaN(this.selY)) {
         this.selY = targetY;
      }

      this.selY += (targetY - this.selY) * (1.0F - (float)Math.exp(-this.dt * 18.0F));
      this.localAlpha = this.stage(100L, 300L);
      this.rr(c, 5.0F, this.selY, SB - 10.0F, 14.0F, 4.0F, C_HOVER);

      this.navItem(c, null, "All", 0);
      for (int i = 0; i < CATEGORIES.length; i++) {
         this.navItem(c, CATEGORIES[i], CATEGORIES[i].getName(), i + 1);
      }

      float y = NAV_Y0 + (CATEGORIES.length + 1) * NAV_STEP + 8.0F;
      this.localAlpha = this.stage(280L, 300L);
      this.txt(c, fDesc(), "Settings", 12.0F, y, C_DIM);
      y += 11.0F;
      this.navAction(c, "Close", y, this::requestClose);
      this.localAlpha = 1.0F;
   }

   private void navItem(MenuDrawContext c, ModuleCategory cat, String label, int index) {
      float st = this.stage(110L + index * 40L, 300L);
      this.localAlpha = st;
      float dx = -8.0F * (1.0F - st);
      float y = NAV_Y0 + index * NAV_STEP;
      float h = 14.0F;
      boolean selected = this.category == cat;
      boolean hov = this.over(5.0F, y, SB - 10.0F, h);
      String id = cat == null ? "all" : cat.name();
      float sel = this.anim(new K(id, "sel"), selected, 16.0F);
      float hv = this.anim(new K(id, "hov"), hov && !selected, 18.0F);
      if (hv > 0.01F) {
         this.rr(c, 5.0F + dx, y, SB - 10.0F, h, 4.0F, C_HOVER.method7294(hv * 0.6F));
      }

      DaamkyColor col = C_MUTED.method7295(C_TEXT, Math.max(sel, hv));
      MenuGlyph.forCategory(cat == null ? ModuleCategory.MISC : cat).draw(c, 11.0F + dx + sel * 1.5F, y + 4.0F, this.k(col));
      this.txt(c, fName(), label, 22.0F + dx + sel * 1.5F, y + (h - fName().height()) / 2.0F, col);
      this.hit(c, false, 5.0F, y, SB - 10.0F, h, () -> {
         if (this.category != cat) {
            this.category = cat;
            this.sfx(10);
            this.scrollTarget = 0.0F;
            this.epoch++;
            this.pos.clear();
            this.titlePrev = this.titleCur;
            this.titleCur = cat == null ? "All" : cat.getName();
            this.titleAt = this.now;
            this.invalidate();
         }
      }, null);
      this.localAlpha = 1.0F;
   }

   private void navAction(MenuDrawContext c, String label, float y, Runnable action) {
      float h = 14.0F;
      boolean hov = this.over(5.0F, y, SB - 10.0F, h);
      float hv = this.anim(new K(label, "navact"), hov, 18.0F);
      if (hv > 0.01F) {
         this.rr(c, 5.0F, y, SB - 10.0F, h, 4.0F, C_HOVER.method7294(hv * 0.8F));
      }

      DaamkyColor col = C_MUTED.method7295(C_TEXT, hv);
      MenuGlyph.forCategory(ModuleCategory.MISC).draw(c, 11.0F, y + 4.0F, this.k(col));
      this.txt(c, fName(), label, 22.0F, y + (h - fName().height()) / 2.0F, col);
      this.hit(c, false, 5.0F, y, SB - 10.0F, h, () -> {
         this.sfx(7);
         action.run();
      }, null);
   }

   // ---------------------------------------------------------------------
   //  top bar
   // ---------------------------------------------------------------------

   private void drawTopBar(MenuDrawContext c) {
      float ty = TOP / 2.0F + 1.0F;

      // title cross-fade
      float p = ease((this.now - this.titleAt) / 240.0F);
      this.localAlpha = this.stage(40L, 300L);
      float baseAlpha = this.localAlpha;
      if (p < 0.999F && !this.titlePrev.isEmpty()) {
         this.localAlpha = baseAlpha * (1.0F - p);
         this.txt(c, fTitle(), this.titlePrev, SB + 12.0F, ty - fTitle().height() / 2.0F - 6.0F * p, C_TEXT);
      }

      this.localAlpha = baseAlpha * (this.titlePrev.isEmpty() ? 1.0F : p);
      this.txt(c, fTitle(), this.titleCur, SB + 12.0F, ty - fTitle().height() / 2.0F + 6.0F * (1.0F - p), C_TEXT);

      // search field (grows on focus)
      this.localAlpha = this.stage(120L, 300L);
      float focus = this.anim("search", this.searchFocus, 16.0F);
      float fw = 150.0F + 26.0F * focus;
      float fh = 14.0F;
      float fx = SB + (W - SB - fw) / 2.0F;
      float fy = ty - fh / 2.0F;
      this.rr(c, fx, fy, fw, fh, 4.0F, C_FIELD);
      this.bd(c, fx, fy, fw, fh, 4.0F, C_BORDER.method7295(C_MUTED, focus));
      Font f = fName();
      float tx = fx + 8.0F;
      float tyy = fy + (fh - f.height()) / 2.0F;
      float hint = 1.0F - focus;
      if (this.search.isEmpty()) {
         this.txt(c, f, "Search", tx + focus * 2.0F, tyy, C_DIM.method7294(Math.max(0.35F, hint)));
      } else {
         this.txt(c, f, f.clip(this.search, fw - 22.0F), tx, tyy, C_TEXT);
      }

      if (this.searchFocus && (this.now / 500L) % 2L == 0L) {
         float cw = this.search.isEmpty() ? 0.0F : f.width(f.clip(this.search, fw - 22.0F));
         this.rr(c, tx + cw + 0.5F, fy + 3.5F, 0.6F, fh - 7.0F, 0.0F, C_TEXT);
      }

      this.hit(c, false, fx, fy, fw, fh, () -> this.searchFocus = true, null);

      // close button
      float cs = 14.0F;
      float cx = W - PAD - cs;
      float cy = ty - cs / 2.0F;
      boolean hov = this.over(cx, cy, cs, cs);
      float a = this.anim("close", hov, 18.0F);
      if (a > 0.01F) {
         this.rr(c, cx, cy, cs, cs, 4.0F, C_HOVER.method7294(a));
      }

      this.txt(c, fName(), "x", cx + (cs - fName().width("x")) / 2.0F, cy + (cs - fName().height()) / 2.0F - 0.5F, C_MUTED.method7295(C_TEXT, a));
      this.hit(c, false, cx, cy, cs, cs, () -> {
         this.sfx(7);
         this.requestClose();
      }, null);
      this.localAlpha = 1.0F;
   }

   // ---------------------------------------------------------------------
   //  content (masonry of module panels)
   // ---------------------------------------------------------------------

   private float panelHeight(Module m, float colW) {
      boolean animating = this.now < this.animUntil;
      Float cached = animating ? null : this.heightCache.get(m);
      if (cached != null) {
         return cached;
      }

      boolean prev = this.hitsOn;
      float h = this.panel(null, m, 0.0F, 0.0F, colW, false);
      this.hitsOn = prev;
      if (!animating) {
         this.heightCache.put(m, h);
      }

      return h;
   }

   private void drawContent(MenuDrawContext c) {
      float vx = SB + PAD;
      float vy = TOP + PAD;
      float vw = W - SB - PAD * 2.0F;
      float vh = H - TOP - PAD * 2.0F;
      float colW = (vw - GAP * 2.0F) / 3.0F;

      List<Module> mods = this.visibleModules();
      int n = mods.size();
      float[] colH = new float[3];
      float[] tx = new float[n];
      float[] ty = new float[n];
      float[] ph = new float[n];
      for (int i = 0; i < n; i++) {
         int col = 0;
         for (int j = 1; j < 3; j++) {
            if (colH[j] < colH[col] - 0.01F) {
               col = j;
            }
         }

         Module m = mods.get(i);
         float h = this.panelHeight(m, colW);
         ph[i] = h;
         tx[i] = vx + col * (colW + GAP);
         ty[i] = colH[col];
         colH[col] += h + GAP;

         // entrance + glide bookkeeping
         long[] ap = this.appear.get(m);
         if (ap == null || ap[0] != this.epoch) {
            this.appear.put(m, new long[]{this.epoch, this.now + Math.min(i, 14) * 26L});
         }

         if (!this.pos.containsKey(m)) {
            this.pos.put(m, new float[]{tx[i], ty[i]});
         }
      }

      float total = Math.max(colH[0], Math.max(colH[1], colH[2])) - GAP;
      this.maxScroll = Math.max(0.0F, total - vh);
      this.scrollTarget = Mth.clamp(this.scrollTarget, 0.0F, this.maxScroll);
      this.scroll = Mth.clamp(this.scroll, 0.0F, this.maxScroll);

      float glide = 1.0F - (float)Math.exp(-this.dt * 15.0F);
      this.clip(c, vx - 1.0F, vy, vw + 2.0F, vh);
      for (int i = 0; i < n; i++) {
         Module m = mods.get(i);
         float[] p = this.pos.get(m);
         p[0] += (tx[i] - p[0]) * glide;
         p[1] += (ty[i] - p[1]) * glide;
         if (Math.abs(tx[i] - p[0]) < 0.05F) {
            p[0] = tx[i];
         }

         if (Math.abs(ty[i] - p[1]) < 0.05F) {
            p[1] = ty[i];
         }

         long[] ap = this.appear.get(m);
         float a = ap == null ? 1.0F : ease((this.now - ap[1]) / 320.0F);
         float y = vy + p[1] - this.scroll + (1.0F - a) * 10.0F;
         if (y + ph[i] < vy - 2.0F || y > vy + vh + 2.0F) {
            continue;
         }

         this.localAlpha = a;
         this.hitsOn = !this.closing && a > 0.7F;
         this.panel(c, m, p[0], y, colW, true);
      }

      this.localAlpha = 1.0F;
      this.hitsOn = !this.closing;

      if (n == 0) {
         String msg = "Nothing found";
         this.localAlpha = this.anim("empty", true, 10.0F);
         this.txt(c, fName(), msg, vx + (vw - fName().width(msg)) / 2.0F, vy + 24.0F, C_DIM);
         this.localAlpha = 1.0F;
      }

      this.unclip(c);

      // scrollbar (fades in while scrolling / hovering the edge)
      float sbA = this.anim("sb", this.maxScroll > 0.5F && (this.now - this.scrollAt < 900L || this.mx > W - 14.0F), 10.0F);
      if (this.maxScroll > 0.5F && sbA > 0.01F) {
         float barH = Math.max(18.0F, vh * (vh / (vh + this.maxScroll)));
         float barY = vy + (vh - barH) * (this.scroll / this.maxScroll);
         this.localAlpha = sbA;
         this.rr(c, W - 4.5F, barY, 2.0F, barH, 1.0F, C_MUTED.method7294(0.55F));
         this.localAlpha = 1.0F;
      }
   }

   // ---------------------------------------------------------------------
   //  module panel
   // ---------------------------------------------------------------------

   /** Draws the panel when draw == true, otherwise only measures. Returns the (animated) panel height. */
   private float panel(MenuDrawContext c, Module m, float x, float y, float w, boolean draw) {
      boolean on = m.isEnabled();
      List<Setting> all = this.settingsCache.computeIfAbsent(m, Module::getSettings);
      List<Setting> settings = visibleSettings(all);
      boolean hasBody = !settings.isEmpty();
      boolean isCollapsed = this.collapsed.getOrDefault(m, false);
      float t = hasBody ? this.anim(new K(m, "body"), !isCollapsed, 16.0F) : 0.0F;

      float bodyH = 0.0F;
      if (hasBody && t > 0.002F) {
         float yy = y + HEAD + 5.0F;
         for (Setting s : settings) {
            yy += this.setting(null, s, x + 8.0F, yy, w - 16.0F, 0);
         }

         bodyH = yy - (y + HEAD) - 1.0F;
      }

      float h = HEAD + bodyH * t;
      if (!draw || c == null) {
         return h;
      }

      boolean headHover = this.over(x, y, w, HEAD) && this.my > TOP;
      float hover = this.anim(new K(m, "hov"), headHover, 16.0F);
      float on01 = this.anim(new K(m, "on"), on, 14.0F);
      this.rowOn = on01;

      // state change from anywhere (hotkey, config, our own switch) -> ripple
      Boolean prev = this.lastState.put(m, on);
      if (prev != null && prev != on) {
         this.toggledAt.put(m, this.now);
      }

      this.rr(c, x, y, w, h, 6.0F, C_PANEL);
      this.bd(c, x, y, w, h, 6.0F, C_BORDER.method7295(C_MUTED, Math.max(hover * 0.25F, on01 * 0.2F)));

      DaamkyColor headCol = C_MUTED.method7295(C_TEXT, on01).method7295(C_TEXT, hover * 0.5F);
      MenuGlyph.forCategory(m.getCategory()).draw(c, x + 8.0F, y + (HEAD - 6.0F) / 2.0F, this.k(headCol));

      // switch
      float sw = 17.0F;
      float sh = 9.0F;
      float sx = x + w - 8.0F - sw;
      float sy = y + (HEAD - sh) / 2.0F;
      Long ta = this.toggledAt.get(m);
      if (ta != null) {
         float pr = (this.now - ta) / 520.0F;
         if (pr < 1.0F) {
            float e = ease(pr);
            float rad = 5.0F + 15.0F * e;
            float cx0 = sx + sw / 2.0F;
            float cy0 = sy + sh / 2.0F;
            this.bd(c, cx0 - rad, cy0 - rad * 0.55F, rad * 2.0F, rad * 1.1F, rad * 0.55F, C_ACCENT.method7294((1.0F - pr) * 0.55F));
         }
      }

      this.rr(c, sx, sy, sw, sh, sh / 2.0F, C_OFF.method7295(C_ACCENT, on01));
      float kx = sx + 1.5F + (sw - sh) * on01;
      this.rr(c, kx, sy + 1.5F, sh - 3.0F, sh - 3.0F, (sh - 3.0F) / 2.0F, C_TEXT.method7295(C_KNOB_ON, on01));

      // bind chip
      float rightEdge = sx - 5.0F;
      boolean binding = this.bindModule == m;
      int code = m.getKeyCode();
      float chipA = this.anim(new K(m, "chip"), code > 0 || binding, 16.0F);
      if (chipA > 0.01F) {
         String label = binding ? "..." : keyLabel(code);
         Font cf = fDesc();
         float cw = cf.width(label) + 9.0F;
         float cx = rightEdge - cw;
         float pulse = binding ? 0.55F + 0.45F * (float)Math.sin(this.now / 160.0D) : 0.0F;
         float prevLocal = this.localAlpha;
         this.localAlpha = prevLocal * chipA;
         this.rr(c, cx, y + (HEAD - 11.0F) / 2.0F, cw, 11.0F, 3.0F, C_FIELD);
         this.bd(c, cx, y + (HEAD - 11.0F) / 2.0F, cw, 11.0F, 3.0F, C_BORDER.method7295(C_MUTED, binding ? pulse : 0.0F));
         this.txt(c, cf, label, cx + 4.5F, y + (HEAD - cf.height()) / 2.0F, binding ? C_TEXT : C_MUTED);
         this.localAlpha = prevLocal;
         rightEdge = cx - 5.0F;
      }

      Font hf = fHead();
      this.txt(c, hf, hf.clip(m.getName(), rightEdge - (x + 20.0F)), x + 20.0F, y + (HEAD - hf.height()) / 2.0F, headCol);

      // header hit first, the switch is registered last so it is the topmost
      this.hit(c, true, x, y, w, HEAD, () -> {
         if (hasBody) {
            this.sfx(7);
            this.collapsed.put(m, !this.collapsed.getOrDefault(m, false));
            this.invalidate();
         }
      }, () -> {
         this.sfx(8);
         this.bindModule = m;
         this.bindSetting = null;
         this.editText = null;
      });
      this.hit(c, true, sx - 3.0F, y, sw + 11.0F, HEAD, () -> {
         m.toggle();
         this.sfx(m.isEnabled() ? 3 : 4);
         this.invalidate();
      }, null);

      // body (smooth collapse: the content is clipped to the animated height)
      if (hasBody && t > 0.002F) {
         boolean prevHits = this.hitsOn;
         this.hitsOn = prevHits && t > 0.98F;
         this.rr(c, x + 8.0F, y + HEAD, w - 16.0F, 0.5F, 0.0F, C_BORDER.method7294(t));
         this.clip(c, x, y + HEAD, w, bodyH * t + 1.0F);
         float yy = y + HEAD + 5.0F;
         for (Setting s : settings) {
            yy += this.setting(c, s, x + 8.0F, yy, w - 16.0F, 0);
         }

         this.unclip(c);
         this.hitsOn = prevHits;
      }

      return h;
   }

   // ---------------------------------------------------------------------
   //  settings
   // ---------------------------------------------------------------------

   private float labelBlock(MenuDrawContext c, Setting s, float x, float y, float maxW, Font nameFont) {
      float yy = y;
      if (c != null) {
         this.txt(c, nameFont, nameFont.clip(s.getName(), maxW), x, y + (NAME_H - nameFont.height()) / 2.0F, this.txtCol());
      }

      yy += NAME_H;
      String desc = s.getDescription();
      if (desc != null && !desc.isEmpty() && !desc.equals(s.getKey())) {
         List<String> lines = this.wrap(fDesc(), desc, maxW + 14.0F, 2);
         for (String line : lines) {
            if (c != null) {
               this.txt(c, fDesc(), line, x, yy + (DESC_LH - fDesc().height()) / 2.0F, C_DIM);
            }

            yy += DESC_LH;
         }
      }

      return yy - y;
   }

   private float setting(MenuDrawContext c, Setting s, float x, float y, float w, int depth) {
      if (s instanceof BooleanSetting b) {
         return this.rowBoolean(c, b, x, y, w);
      } else if (s instanceof SliderSetting sl) {
         return this.rowSlider(c, sl, x, y, w);
      } else if (s instanceof ModeSetting ms) {
         return this.rowMode(c, ms, x, y, w);
      } else if (s instanceof MultiSelectSetting ms) {
         return this.rowMulti(c, ms, x, y, w);
      } else if (s instanceof BindSetting bs) {
         return this.rowBind(c, bs, x, y, w);
      } else if (s instanceof ButtonSetting bt) {
         return this.rowButton(c, bt, x, y, w);
      } else if (s instanceof ColorSetting cs) {
         return this.rowColor(c, cs, x, y, w);
      } else if (s instanceof TextSetting ts) {
         return this.rowText(c, ts, x, y, w);
      } else if (s instanceof GroupSetting g) {
         return this.rowGroup(c, g, x, y, w, depth);
      }

      return 0.0F;
   }

   /** Soft highlight behind a row while the mouse is over it. */
   private void rowHover(MenuDrawContext c, Object key, float x, float y, float w, float h) {
      float a = this.anim(new K(key, "rh"), this.over(x - 3.0F, y - 1.0F, w + 6.0F, h + 2.0F) && this.hitsOn && this.my > TOP + PAD, 18.0F);
      if (a > 0.01F) {
         this.rr(c, x - 3.0F, y - 1.0F, w + 6.0F, h + 2.0F, 4.0F, C_HOVER.method7294(a * 0.55F));
      }
   }

   private void checkbox(MenuDrawContext c, float x, float y, float a) {
      float sz = 9.0F;
      this.rr(c, x, y, sz, sz, 2.5F, C_FIELD);
      this.bd(c, x, y, sz, sz, 2.5F, C_BORDER.method7295(C_ACCENT, a));
      if (a > 0.02F) {
         // fill pops in from the centre
         float fs = sz * (0.35F + 0.65F * a);
         this.rr(c, x + (sz - fs) / 2.0F, y + (sz - fs) / 2.0F, fs, fs, 2.5F * a, C_ACCENT.method7294(a));
         float ca = Mth.clamp((a - 0.45F) / 0.55F, 0.0F, 1.0F);
         if (ca > 0.01F) {
            this.rr(c, x + 2.2F, y + 4.4F, 2.2F, 1.1F, 0.5F, C_KNOB_ON.method7294(ca));
            this.rr(c, x + 3.6F, y + 3.6F, 3.4F, 1.1F, 0.5F, C_KNOB_ON.method7294(ca));
         }
      }
   }

   private float rowBoolean(MenuDrawContext c, BooleanSetting s, float x, float y, float w) {
      float h = this.labelBlock(null, s, x, y, w - 16.0F, fName());
      float rh = Math.max(h, NAME_H);
      if (c != null) {
         this.rowHover(c, s, x, y, w, rh);
         this.labelBlock(c, s, x, y, w - 16.0F, fName());
         float a = this.anim(s, s.isEnabled(), 18.0F);
         this.checkbox(c, x + w - 9.0F, y + (NAME_H - 9.0F) / 2.0F, a);
         this.hit(c, true, x, y, w, rh, () -> {
            s.toggle();
            this.sfx(s.isEnabled() ? 5 : 6);
            this.invalidate();
         }, null);
      }

      return h + 5.0F;
   }

   private float rowSlider(MenuDrawContext c, SliderSetting s, float x, float y, float w) {
      String value = fmt(s);
      float vw = fName().width(value);
      float h = this.labelBlock(null, s, x, y, w - vw - 6.0F, fName());
      float ty = y + h + 2.0F;
      if (c != null) {
         this.labelBlock(c, s, x, y, w - vw - 6.0F, fName());
         this.txt(c, fName(), value, x + w - vw, y + (NAME_H - fName().height()) / 2.0F, C_MUTED.method7295(C_TEXT, this.rowOn * 0.6F));
         float range = s.getMax() - s.getMin();
         float ratio = range <= 0.0F ? 0.0F : Mth.clamp((s.getValue3() - s.getMin()) / range, 0.0F, 1.0F);
         float shown = Mth.clamp(this.smooth(new K(s, "v"), ratio, 24.0F), 0.0F, 1.0F);
         boolean hov = this.over(x - 2.0F, ty - 4.0F, w + 4.0F, 11.0F) && this.hitsOn && this.my > TOP + PAD;
         float grow = this.anim(new K(s, "k"), hov || this.dragging(s), 20.0F);
         this.rr(c, x, ty, w, 3.0F, 1.5F, C_OFF);
         if (shown > 0.001F) {
            this.rr(c, x, ty, Math.max(3.0F, w * shown), 3.0F, 1.5F, C_MUTED.method7295(C_ACCENT, this.rowOn));
         }

         float ks = 6.0F + 2.0F * grow;
         float kx = x + (w - ks) * shown;
         this.rr(c, kx, ty + 1.5F - ks / 2.0F, ks, ks, ks / 2.0F, C_TEXT);
         this.hit(c, true, x - 2.0F, ty - 4.0F, w + 4.0F, 11.0F, () -> {
            this.dragX = x;
            this.dragW = w;
            this.dragSetting = s;
            this.drag = r -> this.applySlider(s, r);
            this.drag.apply(Mth.clamp((this.mx - x) / w, 0.0F, 1.0F));
         }, null);
      }

      return h + 2.0F + 7.0F + 5.0F;
   }

   private Object dragSetting;

   private boolean dragging(Object s) {
      return this.drag != null && this.dragSetting == s;
   }

   private void applySlider(SliderSetting s, float ratio) {
      float min = s.getMin();
      float max = s.getMax();
      float step = s.getFloatValue2();
      float v = min + (max - min) * Mth.clamp(ratio, 0.0F, 1.0F);
      if (step > 0.0F) {
         v = min + Math.round((v - min) / step) * step;
      }

      v = Mth.clamp(v, min, max);
      if (Math.abs(v - s.getValue3()) > 1.0E-6F) {
         s.method2400(v);
         if (this.now - this.lastSliderSound > 45L) {
            this.lastSliderSound = this.now;
            this.sfx(9);
         }
      }
   }

   private float rowMode(MenuDrawContext c, ModeSetting s, float x, float y, float w) {
      float h = this.labelBlock(null, s, x, y, w, fName());
      float by = y + h + 2.0F;
      float bh = 14.0F;
      List<ModeSetting.Entry> entries = s.getValues();
      float listH = entries.size() * 12.0F;
      boolean open = this.opened.contains(s);
      float t = this.anim(new K(s, "open"), open, 18.0F);
      float total = h + 2.0F + bh + (listH + 2.0F) * t;

      if (c != null) {
         this.labelBlock(c, s, x, y, w, fName());
         boolean hov = this.over(x, by, w, bh) && this.hitsOn && this.my > TOP + PAD;
         float hv = this.anim(new K(s, "bh"), hov, 18.0F);
         this.rr(c, x, by, w, bh, 4.0F, C_FIELD.method7295(C_HOVER, hv));
         this.bd(c, x, by, w, bh, 4.0F, C_BORDER.method7295(C_MUTED, Math.max(t * 0.8F, hv * 0.4F)));
         ModeSetting.Entry cur = s.getValue2();
         String shown = cur == null ? "" : cur.getName();
         this.txt(c, fName(), fName().clip(shown, w - 22.0F), x + 6.0F, by + (bh - fName().height()) / 2.0F, this.txtCol());

         // chevron: the "down" and "up" triangles cross-fade
         float ax = x + w - 11.0F;
         float ay = by + bh / 2.0F - 1.0F;
         float prevLocal = this.localAlpha;
         this.localAlpha = prevLocal * (1.0F - t);
         this.rr(c, ax, ay, 5.0F, 1.0F, 0.0F, C_MUTED);
         this.rr(c, ax + 1.0F, ay + 1.0F, 3.0F, 1.0F, 0.0F, C_MUTED);
         this.rr(c, ax + 2.0F, ay + 2.0F, 1.0F, 1.0F, 0.0F, C_MUTED);
         this.localAlpha = prevLocal * t;
         this.rr(c, ax, ay + 2.0F, 5.0F, 1.0F, 0.0F, C_TEXT);
         this.rr(c, ax + 1.0F, ay + 1.0F, 3.0F, 1.0F, 0.0F, C_TEXT);
         this.rr(c, ax + 2.0F, ay, 1.0F, 1.0F, 0.0F, C_TEXT);
         this.localAlpha = prevLocal;

         this.hit(c, true, x, by, w, bh, () -> {
            this.sfx(7);
            if (!this.opened.remove(s)) {
               this.opened.add(s);
            }

            this.invalidate();
         }, null);

         if (t > 0.002F) {
            boolean prevHits = this.hitsOn;
            this.hitsOn = prevHits && t > 0.98F;
            float ey = by + bh + 2.0F;
            this.clip(c, x - 1.0F, ey, w + 2.0F, listH * t);
            this.localAlpha = prevLocal * t;
            this.rr(c, x, ey, w, listH, 4.0F, C_FIELD);
            this.bd(c, x, ey, w, listH, 4.0F, C_BORDER);
            for (ModeSetting.Entry e : entries) {
               boolean sel = e == cur;
               float eh = this.anim(new K(e, "eh"), this.over(x, ey, w, 12.0F) && this.hitsOn, 20.0F);
               float es = this.anim(new K(e, "es"), sel, 18.0F);
               if (eh > 0.01F) {
                  this.rr(c, x + 1.5F, ey + 0.5F, w - 3.0F, 11.0F, 3.0F, C_HOVER.method7294(eh));
               }

               this.txt(c, fName(), fName().clip(e.getName(), w - 16.0F), x + 6.0F + es * 1.5F, ey + (12.0F - fName().height()) / 2.0F, C_MUTED.method7295(C_TEXT, Math.max(es, eh * 0.7F)));
               if (es > 0.01F) {
                  float ds = 3.0F * es;
                  this.rr(c, x + w - 6.5F - ds / 2.0F, ey + 6.0F - ds / 2.0F, ds, ds, ds / 2.0F, C_ACCENT);
               }

               final String key = e.getKey();
               this.hit(c, true, x, ey, w, 12.0F, () -> {
                  s.set(key);
                  this.sfx(7);
                  this.opened.remove(s);
                  this.invalidate();
               }, null);
               ey += 12.0F;
            }

            this.localAlpha = prevLocal;
            this.unclip(c);
            this.hitsOn = prevHits;
         }
      }

      return total + 5.0F;
   }

   private float rowMulti(MenuDrawContext c, MultiSelectSetting s, float x, float y, float w) {
      float h = this.labelBlock(null, s, x, y, w, fName());
      float yy = y + h + 1.0F;
      List<MultiSelectSetting.Entry> entries = s.getItems2();
      if (c != null) {
         this.labelBlock(c, s, x, y, w, fName());
         for (MultiSelectSetting.Entry e : entries) {
            this.rowHover(c, e, x, yy, w, 13.0F);
            float a = this.anim(e, e.isEnabled(), 18.0F);
            this.txt(c, fName(), fName().clip(e.getName(), w - 16.0F), x, yy + (13.0F - fName().height()) / 2.0F, C_DIM.method7295(this.txtCol(), a));
            this.checkbox(c, x + w - 9.0F, yy + 2.0F, a);
            this.hit(c, true, x, yy, w, 13.0F, () -> {
               e.toggle();
               this.sfx(e.isEnabled() ? 5 : 6);
               this.invalidate();
            }, null);
            yy += 13.0F;
         }
      } else {
         yy += entries.size() * 13.0F;
      }

      return yy - y + 4.0F;
   }

   private float rowBind(MenuDrawContext c, BindSetting s, float x, float y, float w) {
      boolean binding = this.bindSetting == s;
      String label = binding ? "..." : keyLabel(s.getKeyCode());
      float cw = fName().width(label) + 12.0F;
      float h = this.labelBlock(null, s, x, y, w - cw - 6.0F, fName());
      if (c != null) {
         this.labelBlock(c, s, x, y, w - cw - 6.0F, fName());
         float cx = x + w - cw;
         float cy = y + (NAME_H - 12.0F) / 2.0F;
         float pulse = binding ? 0.55F + 0.45F * (float)Math.sin(this.now / 160.0D) : 0.0F;
         float hv = this.anim(new K(s, "bh"), this.over(cx, cy, cw, 12.0F) && this.hitsOn, 18.0F);
         this.rr(c, cx, cy, cw, 12.0F, 3.5F, C_FIELD.method7295(C_HOVER, hv));
         this.bd(c, cx, cy, cw, 12.0F, 3.5F, C_BORDER.method7295(C_MUTED, Math.max(pulse, hv * 0.4F)));
         this.txt(c, fName(), label, cx + 6.0F, cy + (12.0F - fName().height()) / 2.0F, binding ? C_TEXT : C_MUTED);
         this.hit(c, true, cx, cy, cw, 12.0F, () -> {
            this.sfx(8);
            this.bindSetting = binding ? null : s;
            this.bindModule = null;
            this.editText = null;
         }, null);
      }

      return h + 5.0F;
   }

   private float rowButton(MenuDrawContext c, ButtonSetting s, float x, float y, float w) {
      float bh = 15.0F;
      if (c != null) {
         boolean hov = this.over(x, y, w, bh) && this.hitsOn && this.my > TOP + PAD;
         float a = this.anim(new K(s, "b"), hov, 18.0F);
         float press = this.anim(new K(s, "p"), hov && this.mouseDown, 30.0F);
         float inset = press * 0.8F;
         this.rr(c, x + inset, y + inset, w - inset * 2.0F, bh - inset * 2.0F, 4.0F, C_FIELD.method7295(C_HOVER, a));
         this.bd(c, x + inset, y + inset, w - inset * 2.0F, bh - inset * 2.0F, 4.0F, C_BORDER.method7295(C_MUTED, a * 0.5F));
         String label = fName().clip(s.getName(), w - 10.0F);
         this.txt(c, fName(), label, x + (w - fName().width(label)) / 2.0F, y + (bh - fName().height()) / 2.0F, C_MUTED.method7295(C_TEXT, Math.max(this.rowOn * 0.7F, a)));
         this.hit(c, true, x, y, w, bh, () -> {
            this.sfx(7);
            Runnable r = s.getRunnable();
            if (r != null) {
               r.run();
            }
         }, null);
      }

      return bh + 5.0F;
   }

   private float rowColor(MenuDrawContext c, ColorSetting s, float x, float y, float w) {
      float h = Math.max(this.labelBlock(null, s, x, y, w - 24.0F, fName()), NAME_H);
      boolean open = this.opened.contains(s);
      float t = this.anim(new K(s, "open"), open, 18.0F);
      float pickH = 3.0F * 11.0F;
      float total = h + (3.0F + pickH) * t;

      if (c != null) {
         this.labelBlock(c, s, x, y, w - 24.0F, fName());
         DaamkyColor cur = s.getDaamkyColor();
         DaamkyColor solid = new DaamkyColor(cur.getIntValue(), cur.getIntValue2(), cur.getIntValue3(), 255);
         float sx = x + w - 18.0F;
         float sy = y + (NAME_H - 9.0F) / 2.0F;
         float hv = this.anim(new K(s, "sw"), this.over(sx, sy, 18.0F, 9.0F) && this.hitsOn, 18.0F);
         this.rr(c, sx, sy, 18.0F, 9.0F, 3.0F, solid);
         this.bd(c, sx, sy, 18.0F, 9.0F, 3.0F, C_BORDER.method7295(C_ACCENT, Math.max(t * 0.7F, hv * 0.5F)));
         this.hit(c, true, x, y, w, h, () -> {
            this.sfx(7);
            if (!this.opened.remove(s)) {
               this.opened.add(s);
            }

            this.invalidate();
         }, null);

         if (t > 0.002F) {
            boolean prevHits = this.hitsOn;
            this.hitsOn = prevHits && t > 0.98F;
            float prevLocal = this.localAlpha;
            float[] hsb = Color.RGBtoHSB(cur.getIntValue(), cur.getIntValue2(), cur.getIntValue3(), null);
            float by = y + h + 3.0F;
            this.clip(c, x - 1.0F, by, w + 2.0F, pickH * t);
            this.localAlpha = prevLocal * t;
            this.hsbBar(c, s, x, by, w, 0, hsb, cur.getIntValue4());
            this.hsbBar(c, s, x, by + 11.0F, w, 1, hsb, cur.getIntValue4());
            this.hsbBar(c, s, x, by + 22.0F, w, 2, hsb, cur.getIntValue4());
            this.localAlpha = prevLocal;
            this.unclip(c);
            this.hitsOn = prevHits;
         }
      }

      return total + 5.0F;
   }

   private void hsbBar(MenuDrawContext c, ColorSetting s, float x, float y, float w, int channel, float[] hsb, int alphaValue) {
      int segs = 22;
      float sw = w / segs;
      for (int i = 0; i < segs; i++) {
         float t = (i + 0.5F) / segs;
         float hh = channel == 0 ? t : hsb[0];
         float ss = channel == 1 ? t : hsb[1];
         float bb = channel == 2 ? t : hsb[2];
         int rgb = Color.HSBtoRGB(hh, ss, bb);
         this.rr(c, x + i * sw, y + 2.0F, sw + 0.4F, 5.0F, 0.0F, new DaamkyColor((rgb >> 16) & 255, (rgb >> 8) & 255, rgb & 255, 255));
      }

      float shown = this.smooth(new K(s, "hsb" + channel), hsb[channel], 26.0F);
      float kx = x + (w - 4.0F) * Mth.clamp(shown, 0.0F, 1.0F);
      this.rr(c, kx, y, 4.0F, 9.0F, 2.0F, C_TEXT);
      this.hit(c, true, x - 2.0F, y, w + 4.0F, 9.0F, () -> {
         this.dragX = x;
         this.dragW = w;
         this.dragSetting = s;
         this.drag = r -> this.applyHsb(s, channel, r, alphaValue);
         this.drag.apply(Mth.clamp((this.mx - x) / w, 0.0F, 1.0F));
      }, null);
   }

   private void applyHsb(ColorSetting s, int channel, float ratio, int alphaValue) {
      DaamkyColor cur = s.getDaamkyColor();
      float[] hsb = Color.RGBtoHSB(cur.getIntValue(), cur.getIntValue2(), cur.getIntValue3(), null);
      hsb[channel] = Mth.clamp(ratio, 0.0F, 1.0F);
      int rgb = Color.HSBtoRGB(hsb[0], hsb[1], hsb[2]);
      s.setDaamkyColor(new DaamkyColor((rgb >> 16) & 255, (rgb >> 8) & 255, rgb & 255, alphaValue));
   }

   private float rowText(MenuDrawContext c, TextSetting s, float x, float y, float w) {
      float h = this.labelBlock(null, s, x, y, w, fName());
      float fy = y + h + 2.0F;
      float fh = 14.0F;
      if (c != null) {
         this.labelBlock(c, s, x, y, w, fName());
         boolean editing = this.editText == s;
         float a = this.anim(new K(s, "f"), editing, 16.0F);
         this.rr(c, x, fy, w, fh, 4.0F, C_FIELD);
         this.bd(c, x, fy, w, fh, 4.0F, C_BORDER.method7295(C_MUTED, a));
         String v = s.getValue() == null ? "" : s.getValue();
         String shown = fName().clip(v, w - 12.0F);
         this.txt(c, fName(), shown, x + 6.0F, fy + (fh - fName().height()) / 2.0F, this.txtCol());
         if (editing && (this.now / 500L) % 2L == 0L) {
            this.rr(c, x + 6.5F + fName().width(shown), fy + 3.5F, 0.6F, fh - 7.0F, 0.0F, C_TEXT);
         }

         this.hit(c, true, x, fy, w, fh, () -> {
            this.sfx(7);
            this.editText = s;
            this.bindModule = null;
            this.bindSetting = null;
            this.searchFocus = false;
         }, null);
      }

      return h + 2.0F + fh + 5.0F;
   }

   private float rowGroup(MenuDrawContext c, GroupSetting g, float x, float y, float w, int depth) {
      float h = this.labelBlock(null, g, x, y, w - 16.0F, fHead());
      float rh = Math.max(h, NAME_H);
      float t = this.anim(new K(g, "open"), g.isActive(), 16.0F);

      float kids = 0.0F;
      float inner = x + 6.0F;
      List<Setting> children = visibleSettings(g.getSettings());
      if (t > 0.002F) {
         float yy = y + h + 2.0F;
         for (Setting child : children) {
            yy += this.setting(null, child, inner, yy, w - 6.0F, depth + 1);
         }

         kids = yy - (y + h + 2.0F);
      }

      if (c != null) {
         this.rowHover(c, g, x, y, w, rh);
         this.labelBlock(c, g, x, y, w - 16.0F, fHead());
         this.checkbox(c, x + w - 9.0F, y + (NAME_H - 9.0F) / 2.0F, this.anim(new K(g, "cb"), g.isActive(), 18.0F));
         this.hit(c, true, x, y, w, rh, () -> {
            g.toggle();
            this.sfx(g.isActive() ? 5 : 6);
            this.invalidate();
         }, null);

         if (t > 0.002F) {
            boolean prevHits = this.hitsOn;
            this.hitsOn = prevHits && t > 0.98F;
            float start = y + h + 2.0F;
            this.clip(c, x - 1.0F, start, w + 2.0F, kids * t);
            float yy = start;
            for (Setting child : children) {
               yy += this.setting(c, child, inner, yy, w - 6.0F, depth + 1);
            }

            if (yy > start) {
               this.rr(c, x + 1.0F, start, 0.6F, yy - start - 4.0F, 0.3F, C_BORDER);
            }

            this.unclip(c);
            this.hitsOn = prevHits;
         }
      }

      return h + (kids > 0.0F ? 2.0F + kids * t : 0.0F) + 5.0F;
   }

   // =====================================================================
   //  input
   // =====================================================================

   private void updateMouse(double x, double y) {
      this.mx = (float)((x - this.ox) / this.scale);
      this.my = (float)((y - this.oy) / this.scale);
   }

   @Override
   public boolean mouseClicked(MouseButtonEvent click, boolean doubled) {
      if (this.closing) {
         return true;
      }

      this.updateMouse(click.x(), click.y());
      int button = KeyCompat.mouseToGlfw(click.button());
      this.mouseDown = true;

      if ((this.bindModule != null || this.bindSetting != null) && button == 0) {
         // a left click cancels an active key capture
         this.bindModule = null;
         this.bindSetting = null;
         this.sfx(14);
         return true;
      }

      boolean inView = this.mx >= SB && this.mx <= W && this.my >= TOP + PAD && this.my <= H - PAD;
      for (int i = this.hits.size() - 1; i >= 0; i--) {
         Hit h = this.hits.get(i);
         if (!h.contains(this.mx, this.my) || h.content && !inView) {
            continue;
         }

         Runnable r = button == 1 ? h.right : (button == 0 ? h.left : null);
         if (r == null) {
            continue;
         }

         this.searchFocus = false;
         this.editText = null;
         r.run();
         this.invalidate();
         return true;
      }

      this.searchFocus = false;
      this.editText = null;
      this.bindModule = null;
      this.bindSetting = null;
      return true;
   }

   @Override
   public boolean mouseReleased(MouseButtonEvent click) {
      this.drag = null;
      this.dragSetting = null;
      this.mouseDown = false;
      return super.mouseReleased(click);
   }

   @Override
   public boolean mouseDragged(MouseButtonEvent click, double offsetX, double offsetY) {
      if (this.drag != null) {
         this.updateMouse(click.x(), click.y());
         this.drag.apply(Mth.clamp((this.mx - this.dragX) / this.dragW, 0.0F, 1.0F));
         return true;
      }

      return super.mouseDragged(click, offsetX, offsetY);
   }

   @Override
   public boolean mouseScrolled(double mouseX, double mouseY, double horizontalAmount, double verticalAmount) {
      this.updateMouse(mouseX, mouseY);
      if (this.mx >= SB) {
         this.scrollTarget = Mth.clamp(this.scrollTarget - (float)verticalAmount * 26.0F, 0.0F, this.maxScroll);
         this.scrollAt = System.currentTimeMillis();
         return true;
      }

      return super.mouseScrolled(mouseX, mouseY, horizontalAmount, verticalAmount);
   }

   @Override
   public boolean keyPressed(KeyEvent input) {
      int key = KeyCompat.toGlfw(input.key());

      if (this.bindModule != null || this.bindSetting != null) {
         if (key == 256) {
            this.sfx(14);
         } else {
            boolean clear = key == 261 || key == 259;
            if (this.bindModule != null) {
               this.bindModule.setKeyCode(clear ? -1 : key);
            } else {
               this.bindSetting.setBind(clear ? -1 : key, 0);
            }

            this.sfx(clear ? 12 : 11);
         }

         this.bindModule = null;
         this.bindSetting = null;
         this.invalidate();
         return true;
      }

      if (this.editText != null) {
         if (key == 259) {
            String v = this.editText.getValue() == null ? "" : this.editText.getValue();
            if (!v.isEmpty()) {
               this.editText.setValue(v.substring(0, v.length() - 1));
            }
         } else if (key == 257 || key == 335) {
            this.sfx(13);
            this.editText = null;
         } else if (key == 256) {
            this.sfx(14);
            this.editText = null;
         }

         return true;
      }

      if (this.searchFocus) {
         if (key == 259) {
            if (!this.search.isEmpty()) {
               this.search = this.search.substring(0, this.search.length() - 1);
               this.scrollTarget = 0.0F;
               this.invalidate();
            }
         } else if (key == 257 || key == 335 || key == 256) {
            this.searchFocus = false;
         }

         return true;
      }

      if (key == 258) {
         // TAB focuses the search field
         this.searchFocus = true;
         return true;
      }

      // NOTE: the menu key (RShift) is handled by ModuleManager -> MenuModule.toggle(),
      // MenuModule.onDisable() then calls requestClose(). Do not close here, otherwise the
      // same key press that opened the menu would close it again.
      return super.keyPressed(input);
   }

   @Override
   public boolean charTyped(CharacterEvent input) {
      char ch = (char)input.codepoint();
      if (Character.isISOControl(ch)) {
         return true;
      }

      if (this.editText != null) {
         String v = this.editText.getValue() == null ? "" : this.editText.getValue();
         String candidate = v + ch;
         if (this.editText.getEntry() == null || this.editText.getEntry().method2123(candidate)) {
            this.editText.setValue(candidate);
         }

         return true;
      }

      if (this.searchFocus) {
         if (this.search.length() < 32) {
            this.search += ch;
            this.scrollTarget = 0.0F;
            this.invalidate();
         }

         return true;
      }

      return super.charTyped(input);
   }
}
