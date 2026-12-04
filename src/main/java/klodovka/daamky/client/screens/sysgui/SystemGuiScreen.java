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
import klodovka.daamky.Animation;
import klodovka.daamky.Daamky;
import klodovka.daamky.DaamkyColor;
import klodovka.daamky.Easing;
import klodovka.daamky.MinecraftAccess;
import klodovka.daamky.ModuleCategory;
import klodovka.daamky.base.Module;
import klodovka.daamky.base.font.Font;
import klodovka.daamky.base.font.Fonts;
import klodovka.daamky.client.modules.impl.render.MenuModule;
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
 * Daamky "System" style ClickGUI: sidebar with categories, top bar with search,
 * three columns of module panels with all settings expanded inline.
 * Draws itself in extractRenderState (does not use NLMenuScreen).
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

   private final Animation openAnim = new Animation(260L, 0.0F, Easing.INSTANCE12);
   private final Map<Object, Animation> anims = new HashMap<>();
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
   private Module bindModule;
   private BindSetting bindSetting;
   private TextSetting editText;
   private DragFn drag;
   private float dragX;
   private float dragW;
   private boolean closing;
   private int frame;

   // transform of the last rendered frame
   private float ox;
   private float oy;
   private float scale = 1.0F;
   private float alpha = 1.0F;
   private float mx;
   private float my;

   public SystemGuiScreen() {
      super(Component.empty());
   }

   // =====================================================================
   //  helpers
   // =====================================================================

   private DaamkyColor k(DaamkyColor c) {
      return this.alpha >= 0.999F ? c : c.method7294(this.alpha);
   }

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

   private float anim(Object key, boolean on, long ms) {
      Animation a = this.anims.computeIfAbsent(key, kk -> new Animation(ms, on ? 1.0F : 0.0F, Easing.INSTANCE12));
      return Mth.clamp(a.method2808(on ? 1.0F : 0.0F), 0.0F, 1.0F);
   }

   private boolean over(float x, float y, float w, float h) {
      return this.mx >= x && this.mx <= x + w && this.my >= y && this.my <= y + h;
   }

   private void clip(MenuDrawContext c, float x, float y, float w, float h) {
      c.draw();
      c.enableScissor(x, y, x + w, y + h);
   }

   private void unclip(MenuDrawContext c) {
      c.draw();
      c.disableScissor();
   }

   private void hit(MenuDrawContext c, boolean content, float x, float y, float w, float h, Runnable left, Runnable right) {
      if (c != null) {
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

   private void invalidate() {
      this.heightCache.clear();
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
   //  render
   // =====================================================================

   @Override
   public void extractBackground(GuiGraphicsExtractor context, int mouseX, int mouseY, float deltaTicks) {
   }

   @Override
   public void extractRenderState(GuiGraphicsExtractor context, int mouseX, int mouseY, float deltaTicks) {
      MenuDrawContext c = MenuDrawContext.method8080(context, mouseX, mouseY, deltaTicks);
      float gw = mc.getWindow().getGuiScaledWidth();
      float gh = mc.getWindow().getGuiScaledHeight();
      float fit = Math.min(1.0F, Math.min(gw * 0.94F / W, gh * 0.92F / H));
      float open = Mth.clamp(this.openAnim.method2808(this.closing ? 0.0F : 1.0F), 0.0F, 1.0F);
      this.alpha = open;
      this.scale = fit * (0.965F + 0.035F * open);
      this.ox = (gw - W * this.scale) / 2.0F;
      this.oy = (gh - H * this.scale) / 2.0F;
      this.mx = (mouseX - this.ox) / this.scale;
      this.my = (mouseY - this.oy) / this.scale;

      if (++this.frame % 20 == 0) {
         this.invalidate();
         this.settingsCache.clear();
      }

      this.scroll += (this.scrollTarget - this.scroll) * 0.28F;
      if (Math.abs(this.scrollTarget - this.scroll) < 0.05F) {
         this.scroll = this.scrollTarget;
      }

      this.hits.clear();
      c.pushMatrix();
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
      c.popMatrix();
      c.draw();
   }

   private void drawSidebar(MenuDrawContext c) {
      this.rr(c, 12.0F, 11.0F, 8.0F, 8.0F, 2.5F, C_ACCENT);
      this.rr(c, 14.5F, 13.5F, 3.0F, 3.0F, 1.0F, C_SIDE);
      this.txt(c, fTitle(), "Daamky", 25.0F, 15.0F - fTitle().height() / 2.0F, C_TEXT);

      float y = 34.0F;
      this.txt(c, fDesc(), "Client categories", 12.0F, y, C_DIM);
      y += 11.0F;
      y = this.navItem(c, null, "All", y);
      for (ModuleCategory cat : CATEGORIES) {
         y = this.navItem(c, cat, cat.getName(), y);
      }

      y += 8.0F;
      this.txt(c, fDesc(), "Settings", 12.0F, y, C_DIM);
      y += 11.0F;
      float h = 14.0F;
      boolean hov = this.over(5.0F, y, SB - 10.0F, h);
      float a = this.anim("nav:classic", hov, 120L);
      if (a > 0.01F) {
         this.rr(c, 5.0F, y, SB - 10.0F, h, 4.0F, C_HOVER.method7294(a));
      }

      MenuGlyph.forCategory(ModuleCategory.MISC).draw(c, 11.0F, y + 4.0F, this.k(hov ? C_TEXT : C_MUTED));
      this.txt(c, fName(), "Classic menu", 22.0F, y + (h - fName().height()) / 2.0F, hov ? C_TEXT : C_MUTED);
      this.hit(c, false, 5.0F, y, SB - 10.0F, h, () -> MenuModule.INSTANCE.openClassic(), null);
   }

   private float navItem(MenuDrawContext c, ModuleCategory cat, String label, float y) {
      float h = 14.0F;
      boolean selected = this.category == cat;
      boolean hov = this.over(5.0F, y, SB - 10.0F, h);
      float sel = this.anim("navsel:" + (cat == null ? "all" : cat.name()), selected, 160L);
      float hv = this.anim("nav:" + (cat == null ? "all" : cat.name()), hov, 120L);
      float a = Math.max(sel, hv * 0.55F);
      if (a > 0.01F) {
         this.rr(c, 5.0F, y, SB - 10.0F, h, 4.0F, C_HOVER.method7294(a));
      }

      DaamkyColor col = selected ? C_TEXT : (hov ? C_TEXT : C_MUTED);
      MenuGlyph.forCategory(cat == null ? ModuleCategory.MISC : cat).draw(c, 11.0F, y + 4.0F, this.k(col));
      this.txt(c, fName(), label, 22.0F, y + (h - fName().height()) / 2.0F, col);
      this.hit(c, false, 5.0F, y, SB - 10.0F, h, () -> {
         this.category = cat;
         this.scrollTarget = 0.0F;
         this.scroll = 0.0F;
         this.invalidate();
      }, null);
      return y + h + 1.5F;
   }

   private void drawTopBar(MenuDrawContext c) {
      String title = this.category == null ? "All" : this.category.getName();
      float ty = TOP / 2.0F + 1.0F;
      this.txt(c, fTitle(), title, SB + 12.0F, ty - fTitle().height() / 2.0F, C_TEXT);

      // search field
      float fw = 150.0F;
      float fh = 14.0F;
      float fx = SB + (W - SB - fw) / 2.0F;
      float fy = ty - fh / 2.0F;
      float focus = this.anim("search", this.searchFocus, 140L);
      this.rr(c, fx, fy, fw, fh, 4.0F, C_FIELD);
      this.bd(c, fx, fy, fw, fh, 4.0F, C_BORDER.method7295(C_MUTED, focus));
      Font f = fName();
      float tx = fx + 8.0F;
      float tyy = fy + (fh - f.height()) / 2.0F;
      if (this.search.isEmpty() && !this.searchFocus) {
         this.txt(c, f, "Search", tx, tyy, C_DIM);
      } else {
         String shown = f.clip(this.search, fw - 22.0F);
         this.txt(c, f, shown, tx, tyy, C_TEXT);
         if (this.searchFocus && (System.currentTimeMillis() / 500L) % 2L == 0L) {
            this.rr(c, tx + f.width(shown) + 0.5F, fy + 3.5F, 0.6F, fh - 7.0F, 0.0F, C_TEXT);
         }
      }

      this.hit(c, false, fx, fy, fw, fh, () -> this.searchFocus = true, null);

      // close
      float cs = 14.0F;
      float cx = W - PAD - cs;
      float cy = ty - cs / 2.0F;
      boolean hov = this.over(cx, cy, cs, cs);
      float a = this.anim("close", hov, 120L);
      if (a > 0.01F) {
         this.rr(c, cx, cy, cs, cs, 4.0F, C_HOVER.method7294(a));
      }

      this.txt(c, fName(), "x", cx + (cs - fName().width("x")) / 2.0F, cy + (cs - fName().height()) / 2.0F - 0.5F, hov ? C_TEXT : C_MUTED);
      this.hit(c, false, cx, cy, cs, cs, this::requestClose, null);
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
      float[] px = new float[n];
      float[] py = new float[n];
      float[] ph = new float[n];
      for (int i = 0; i < n; i++) {
         int col = 0;
         for (int j = 1; j < 3; j++) {
            if (colH[j] < colH[col] - 0.01F) {
               col = j;
            }
         }

         Module m = mods.get(i);
         Float cached = this.heightCache.get(m);
         float h;
         if (cached != null) {
            h = cached;
         } else {
            h = this.panel(null, m, 0.0F, 0.0F, colW, false);
            this.heightCache.put(m, h);
         }

         ph[i] = h;
         px[i] = vx + col * (colW + GAP);
         py[i] = colH[col];
         colH[col] += h + GAP;
      }

      float total = Math.max(colH[0], Math.max(colH[1], colH[2])) - GAP;
      this.maxScroll = Math.max(0.0F, total - vh);
      this.scrollTarget = Mth.clamp(this.scrollTarget, 0.0F, this.maxScroll);
      this.scroll = Mth.clamp(this.scroll, 0.0F, this.maxScroll);

      this.clip(c, vx - 1.0F, vy, vw + 2.0F, vh);
      for (int i = 0; i < n; i++) {
         float y = vy + py[i] - this.scroll;
         if (y + ph[i] < vy - 2.0F || y > vy + vh + 2.0F) {
            continue;
         }

         this.panel(c, mods.get(i), px[i], y, colW, true);
      }

      if (n == 0) {
         String msg = "Nothing found";
         this.txt(c, fName(), msg, vx + (vw - fName().width(msg)) / 2.0F, vy + 24.0F, C_DIM);
      }

      this.unclip(c);

      // scrollbar
      if (this.maxScroll > 0.5F) {
         float trackH = vh;
         float barH = Math.max(18.0F, trackH * (vh / (vh + this.maxScroll)));
         float barY = vy + (trackH - barH) * (this.scroll / this.maxScroll);
         this.rr(c, W - 4.0F, barY, 1.5F, barH, 0.75F, C_BORDER.method7295(C_MUTED, 0.5F));
      }
   }

   // ---------------------------------------------------------------------
   //  module panel
   // ---------------------------------------------------------------------

   /** Draws the panel when c != null, otherwise only measures. Returns the panel height. */
   private float panel(MenuDrawContext c, Module m, float x, float y, float w, boolean draw) {
      boolean on = m.isEnabled();
      List<Setting> all = this.settingsCache.computeIfAbsent(m, Module::getSettings);
      List<Setting> settings = visibleSettings(all);
      boolean hasBody = !settings.isEmpty();
      boolean isCollapsed = this.collapsed.getOrDefault(m, false);

      float h = HEAD;
      if (hasBody && !isCollapsed) {
         float yy = y + HEAD + 5.0F;
         for (Setting s : settings) {
            yy += this.setting(null, s, x + 8.0F, yy, w - 16.0F, on, 0);
         }

         h = yy - y + 1.0F;
      }

      if (!draw || c == null) {
         return h;
      }

      float hover = this.anim("pan:" + m.getName(), this.over(x, y, w, HEAD) && this.my > 0.0F, 140L);
      this.rr(c, x, y, w, h, 6.0F, C_PANEL);
      this.bd(c, x, y, w, h, 6.0F, C_BORDER.method7295(C_MUTED, hover * 0.25F));

      float on01 = this.anim(m, on, 180L);
      DaamkyColor headCol = C_TEXT.method7295(C_MUTED, 1.0F - on01).method7295(C_TEXT, hover * 0.4F);
      MenuGlyph.forCategory(m.getCategory()).draw(c, x + 8.0F, y + (HEAD - 6.0F) / 2.0F, this.k(headCol));

      // switch
      float sw = 17.0F;
      float sh = 9.0F;
      float sx = x + w - 8.0F - sw;
      float sy = y + (HEAD - sh) / 2.0F;
      this.rr(c, sx, sy, sw, sh, sh / 2.0F, C_OFF.method7295(C_ACCENT, on01));
      float kx = sx + 1.5F + (sw - sh) * on01;
      this.rr(c, kx, sy + 1.5F, sh - 3.0F, sh - 3.0F, (sh - 3.0F) / 2.0F, C_TEXT.method7295(C_KNOB_ON, on01));

      // bind chip
      float rightEdge = sx - 5.0F;
      boolean binding = this.bindModule == m;
      int code = m.getKeyCode();
      if (code > 0 || binding) {
         String label = binding ? "..." : keyLabel(code);
         Font cf = fDesc();
         float cw = cf.width(label) + 9.0F;
         float cx = rightEdge - cw;
         this.rr(c, cx, y + (HEAD - 11.0F) / 2.0F, cw, 11.0F, 3.0F, C_FIELD);
         this.bd(c, cx, y + (HEAD - 11.0F) / 2.0F, cw, 11.0F, 3.0F, binding ? C_MUTED : C_BORDER);
         this.txt(c, cf, label, cx + 4.5F, y + (HEAD - cf.height()) / 2.0F, binding ? C_TEXT : C_MUTED);
         rightEdge = cx - 5.0F;
      }

      Font hf = fHead();
      String name = hf.clip(m.getName(), rightEdge - (x + 20.0F));
      this.txt(c, hf, name, x + 20.0F, y + (HEAD - hf.height()) / 2.0F, headCol);

      // header hit first, the switch is registered last so it is the topmost
      this.hit(c, true, x, y, w, HEAD, () -> {
         if (this.bindModule == m) {
            this.bindModule = null;
         } else if (hasBody) {
            this.collapsed.put(m, !this.collapsed.getOrDefault(m, false));
            this.invalidate();
         }
      }, () -> {
         this.bindModule = m;
         this.bindSetting = null;
         this.editText = null;
      });
      this.hit(c, true, sx - 3.0F, y, sw + 11.0F, HEAD, () -> {
         m.toggle();
         this.invalidate();
      }, null);

      if (hasBody && !isCollapsed) {
         this.rr(c, x + 8.0F, y + HEAD, w - 16.0F, 0.5F, 0.0F, C_BORDER);
         float yy = y + HEAD + 5.0F;
         for (Setting s : settings) {
            yy += this.setting(c, s, x + 8.0F, yy, w - 16.0F, on, 0);
         }
      }

      return h;
   }

   // ---------------------------------------------------------------------
   //  settings
   // ---------------------------------------------------------------------

   private float labelBlock(MenuDrawContext c, Setting s, float x, float y, float maxW, boolean on, Font nameFont) {
      DaamkyColor nameCol = on ? C_TEXT : C_MUTED;
      float yy = y;
      if (c != null) {
         this.txt(c, nameFont, nameFont.clip(s.getName(), maxW), x, y + (NAME_H - nameFont.height()) / 2.0F, nameCol);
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

   private float setting(MenuDrawContext c, Setting s, float x, float y, float w, boolean on, int depth) {
      if (s instanceof BooleanSetting b) {
         return this.rowBoolean(c, b, x, y, w, on);
      } else if (s instanceof SliderSetting sl) {
         return this.rowSlider(c, sl, x, y, w, on);
      } else if (s instanceof ModeSetting ms) {
         return this.rowMode(c, ms, x, y, w, on);
      } else if (s instanceof MultiSelectSetting ms) {
         return this.rowMulti(c, ms, x, y, w, on);
      } else if (s instanceof BindSetting bs) {
         return this.rowBind(c, bs, x, y, w, on);
      } else if (s instanceof ButtonSetting bt) {
         return this.rowButton(c, bt, x, y, w, on);
      } else if (s instanceof ColorSetting cs) {
         return this.rowColor(c, cs, x, y, w, on);
      } else if (s instanceof TextSetting ts) {
         return this.rowText(c, ts, x, y, w, on);
      } else if (s instanceof GroupSetting g) {
         return this.rowGroup(c, g, x, y, w, on, depth);
      }

      return 0.0F;
   }

   private void checkbox(MenuDrawContext c, float x, float y, float a) {
      float sz = 9.0F;
      this.rr(c, x, y, sz, sz, 2.5F, C_FIELD.method7295(C_ACCENT, a));
      this.bd(c, x, y, sz, sz, 2.5F, C_BORDER.method7295(C_ACCENT, a));
      if (a > 0.05F) {
         // check mark made of two small rects
         this.rr(c, x + 2.2F, y + 4.4F, 2.2F, 1.1F, 0.5F, C_KNOB_ON.method7294(a));
         this.rr(c, x + 3.6F, y + 3.6F, 3.4F, 1.1F, 0.5F, C_KNOB_ON.method7294(a));
      }
   }

   private float rowBoolean(MenuDrawContext c, BooleanSetting s, float x, float y, float w, boolean on) {
      float h = this.labelBlock(c, s, x, y, w - 16.0F, on, fName());
      if (c != null) {
         float a = this.anim(s, s.isEnabled(), 140L);
         this.checkbox(c, x + w - 9.0F, y + (NAME_H - 9.0F) / 2.0F, a);
         this.hit(c, true, x, y, w, Math.max(h, NAME_H), () -> {
            s.toggle();
            this.invalidate();
         }, null);
      }

      return h + 5.0F;
   }

   private float rowSlider(MenuDrawContext c, SliderSetting s, float x, float y, float w, boolean on) {
      String value = fmt(s);
      float vw = fName().width(value);
      float h = this.labelBlock(c, s, x, y, w - vw - 6.0F, on, fName());
      float ty = y + h + 2.0F;
      if (c != null) {
         this.txt(c, fName(), value, x + w - vw, y + (NAME_H - fName().height()) / 2.0F, on ? C_MUTED : C_DIM);
         float range = s.getMax() - s.getMin();
         float ratio = range <= 0.0F ? 0.0F : Mth.clamp((s.getValue3() - s.getMin()) / range, 0.0F, 1.0F);
         float shown = ratio;
         this.rr(c, x, ty, w, 3.0F, 1.5F, C_OFF);
         if (shown > 0.001F) {
            this.rr(c, x, ty, Math.max(3.0F, w * shown), 3.0F, 1.5F, on ? C_ACCENT : C_MUTED);
         }

         float kx = x + (w - 6.0F) * shown;
         this.rr(c, kx, ty - 1.5F, 6.0F, 6.0F, 3.0F, C_TEXT);
         this.hit(c, true, x - 2.0F, ty - 4.0F, w + 4.0F, 11.0F, () -> {
            this.dragX = x;
            this.dragW = w;
            this.drag = r -> this.applySlider(s, r);
            this.drag.apply(Mth.clamp((this.mx - x) / w, 0.0F, 1.0F));
         }, null);
      }

      return h + 2.0F + 7.0F + 5.0F;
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
      s.method2400(v);
   }

   private float rowMode(MenuDrawContext c, ModeSetting s, float x, float y, float w, boolean on) {
      float h = this.labelBlock(c, s, x, y, w, on, fName());
      float by = y + h + 2.0F;
      float bh = 14.0F;
      boolean open = this.opened.contains(s);
      float total = h + 2.0F + bh;
      List<ModeSetting.Entry> entries = s.getValues();
      float oa = this.anim(s, open, 140L);
      if (open) {
         total += 2.0F + entries.size() * 12.0F;
      }

      if (c != null) {
         boolean hov = this.over(x, by, w, bh);
         this.rr(c, x, by, w, bh, 4.0F, C_FIELD);
         this.bd(c, x, by, w, bh, 4.0F, C_BORDER.method7295(C_MUTED, Math.max(oa, hov ? 0.35F : 0.0F)));
         ModeSetting.Entry cur = s.getValue2();
         String shown = cur == null ? "" : cur.getName();
         this.txt(c, fName(), fName().clip(shown, w - 22.0F), x + 6.0F, by + (bh - fName().height()) / 2.0F, on ? C_TEXT : C_MUTED);
         float ax = x + w - 11.0F;
         float ay = by + bh / 2.0F - 1.0F;
         this.rr(c, ax, ay, 5.0F, 1.0F, 0.0F, C_MUTED);
         this.rr(c, ax + 1.0F, ay + 1.0F, 3.0F, 1.0F, 0.0F, C_MUTED);
         this.rr(c, ax + 2.0F, ay + 2.0F, 1.0F, 1.0F, 0.0F, C_MUTED);
         this.hit(c, true, x, by, w, bh, () -> {
            if (!this.opened.remove(s)) {
               this.opened.add(s);
            }

            this.invalidate();
         }, null);

         if (open) {
            float ey = by + bh + 2.0F;
            this.rr(c, x, ey, w, entries.size() * 12.0F, 4.0F, C_FIELD);
            this.bd(c, x, ey, w, entries.size() * 12.0F, 4.0F, C_BORDER);
            for (ModeSetting.Entry e : entries) {
               boolean sel = e == cur;
               boolean eh = this.over(x, ey, w, 12.0F);
               if (eh) {
                  this.rr(c, x + 1.5F, ey + 0.5F, w - 3.0F, 11.0F, 3.0F, C_HOVER);
               }

               this.txt(c, fName(), fName().clip(e.getName(), w - 16.0F), x + 6.0F, ey + (12.0F - fName().height()) / 2.0F, sel ? C_TEXT : C_MUTED);
               if (sel) {
                  this.rr(c, x + w - 8.0F, ey + 4.5F, 3.0F, 3.0F, 1.5F, C_ACCENT);
               }

               final String key = e.getKey();
               this.hit(c, true, x, ey, w, 12.0F, () -> {
                  s.set(key);
                  this.opened.remove(s);
                  this.invalidate();
               }, null);
               ey += 12.0F;
            }
         }
      }

      return total + 5.0F;
   }

   private float rowMulti(MenuDrawContext c, MultiSelectSetting s, float x, float y, float w, boolean on) {
      float h = this.labelBlock(c, s, x, y, w, on, fName());
      float yy = y + h + 1.0F;
      for (MultiSelectSetting.Entry e : s.getItems2()) {
         if (c != null) {
            boolean hov = this.over(x, yy, w, 13.0F);
            this.txt(c, fName(), fName().clip(e.getName(), w - 16.0F), x, yy + (13.0F - fName().height()) / 2.0F, e.isEnabled() ? (on ? C_TEXT : C_MUTED) : (hov ? C_MUTED : C_DIM));
            this.checkbox(c, x + w - 9.0F, yy + 2.0F, this.anim(e, e.isEnabled(), 140L));
            this.hit(c, true, x, yy, w, 13.0F, () -> {
               e.toggle();
               this.invalidate();
            }, null);
         }

         yy += 13.0F;
      }

      return yy - y + 4.0F;
   }

   private float rowBind(MenuDrawContext c, BindSetting s, float x, float y, float w, boolean on) {
      boolean binding = this.bindSetting == s;
      String label = binding ? "..." : keyLabel(s.getKeyCode());
      float cw = fName().width(label) + 12.0F;
      float h = this.labelBlock(c, s, x, y, w - cw - 6.0F, on, fName());
      if (c != null) {
         float cx = x + w - cw;
         float cy = y + (NAME_H - 12.0F) / 2.0F;
         this.rr(c, cx, cy, cw, 12.0F, 3.5F, C_FIELD);
         this.bd(c, cx, cy, cw, 12.0F, 3.5F, binding ? C_MUTED : C_BORDER);
         this.txt(c, fName(), label, cx + 6.0F, cy + (12.0F - fName().height()) / 2.0F, binding ? C_TEXT : C_MUTED);
         this.hit(c, true, cx, cy, cw, 12.0F, () -> {
            this.bindSetting = binding ? null : s;
            this.bindModule = null;
            this.editText = null;
         }, null);
      }

      return h + 5.0F;
   }

   private float rowButton(MenuDrawContext c, ButtonSetting s, float x, float y, float w, boolean on) {
      float bh = 15.0F;
      if (c != null) {
         boolean hov = this.over(x, y, w, bh);
         float a = this.anim(s, hov, 120L);
         this.rr(c, x, y, w, bh, 4.0F, C_FIELD.method7295(C_HOVER, a));
         this.bd(c, x, y, w, bh, 4.0F, C_BORDER.method7295(C_MUTED, a * 0.4F));
         String label = fName().clip(s.getName(), w - 10.0F);
         this.txt(c, fName(), label, x + (w - fName().width(label)) / 2.0F, y + (bh - fName().height()) / 2.0F, on ? C_TEXT : C_MUTED);
         this.hit(c, true, x, y, w, bh, () -> {
            Runnable r = s.getRunnable();
            if (r != null) {
               r.run();
            }
         }, null);
      }

      return bh + 5.0F;
   }

   private float rowColor(MenuDrawContext c, ColorSetting s, float x, float y, float w, boolean on) {
      float h = this.labelBlock(c, s, x, y, w - 24.0F, on, fName());
      boolean open = this.opened.contains(s);
      float total = Math.max(h, NAME_H);
      if (open) {
         total += 3.0F + 3.0F * 11.0F;
      }

      if (c != null) {
         DaamkyColor cur = s.getDaamkyColor();
         DaamkyColor solid = new DaamkyColor(cur.getIntValue(), cur.getIntValue2(), cur.getIntValue3(), 255);
         float sx = x + w - 18.0F;
         float sy = y + (NAME_H - 9.0F) / 2.0F;
         this.rr(c, sx, sy, 18.0F, 9.0F, 3.0F, solid);
         this.bd(c, sx, sy, 18.0F, 9.0F, 3.0F, C_BORDER.method7295(C_ACCENT, open ? 0.6F : 0.0F));
         this.hit(c, true, x, y, w, Math.max(h, NAME_H), () -> {
            if (!this.opened.remove(s)) {
               this.opened.add(s);
            }

            this.invalidate();
         }, null);

         if (open) {
            float[] hsb = Color.RGBtoHSB(cur.getIntValue(), cur.getIntValue2(), cur.getIntValue3(), null);
            float by = y + Math.max(h, NAME_H) + 3.0F;
            this.hsbBar(c, s, x, by, w, 0, hsb, cur.getIntValue4());
            this.hsbBar(c, s, x, by + 11.0F, w, 1, hsb, cur.getIntValue4());
            this.hsbBar(c, s, x, by + 22.0F, w, 2, hsb, cur.getIntValue4());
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

      float kx = x + (w - 4.0F) * hsb[channel];
      this.rr(c, kx, y, 4.0F, 9.0F, 2.0F, C_TEXT);
      this.hit(c, true, x - 2.0F, y, w + 4.0F, 9.0F, () -> {
         this.dragX = x;
         this.dragW = w;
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

   private float rowText(MenuDrawContext c, TextSetting s, float x, float y, float w, boolean on) {
      float h = this.labelBlock(c, s, x, y, w, on, fName());
      float fy = y + h + 2.0F;
      float fh = 14.0F;
      if (c != null) {
         boolean editing = this.editText == s;
         float a = this.anim(s, editing, 140L);
         this.rr(c, x, fy, w, fh, 4.0F, C_FIELD);
         this.bd(c, x, fy, w, fh, 4.0F, C_BORDER.method7295(C_MUTED, a));
         String v = s.getValue() == null ? "" : s.getValue();
         String shown = fName().clip(v, w - 12.0F);
         this.txt(c, fName(), shown, x + 6.0F, fy + (fh - fName().height()) / 2.0F, on ? C_TEXT : C_MUTED);
         if (editing && (System.currentTimeMillis() / 500L) % 2L == 0L) {
            this.rr(c, x + 6.5F + fName().width(shown), fy + 3.5F, 0.6F, fh - 7.0F, 0.0F, C_TEXT);
         }

         this.hit(c, true, x, fy, w, fh, () -> {
            this.editText = s;
            this.bindModule = null;
            this.bindSetting = null;
            this.searchFocus = false;
         }, null);
      }

      return h + 2.0F + fh + 5.0F;
   }

   private float rowGroup(MenuDrawContext c, GroupSetting g, float x, float y, float w, boolean on, int depth) {
      float h = this.labelBlock(c, g, x, y, w - 16.0F, on, fHead());
      float total = h;
      if (c != null) {
         float a = this.anim(g, g.isActive(), 140L);
         this.checkbox(c, x + w - 9.0F, y + (NAME_H - 9.0F) / 2.0F, a);
         this.hit(c, true, x, y, w, Math.max(h, NAME_H), () -> {
            g.toggle();
            this.invalidate();
         }, null);
      }

      if (g.isActive()) {
         float yy = y + h + 2.0F;
         float inner = x + 6.0F;
         float start = yy;
         for (Setting child : visibleSettings(g.getSettings())) {
            yy += this.setting(c, child, inner, yy, w - 6.0F, on, depth + 1);
         }

         if (c != null && yy > start) {
            this.rr(c, x + 1.0F, start, 0.6F, yy - start - 4.0F, 0.3F, C_BORDER);
         }

         total = yy - y;
      }

      return total + 5.0F;
   }

   // =====================================================================
   //  input
   // =====================================================================

   private void requestClose() {
      if (this.closing) {
         return;
      }

      this.closing = true;
      mc.gui.setScreen(null);
      if (MenuModule.INSTANCE.isEnabled()) {
         MenuModule.INSTANCE.toggle();
      }
   }

   @Override
   public void onClose() {
      this.requestClose();
   }

   private void updateMouse(double x, double y) {
      this.mx = (float)((x - this.ox) / this.scale);
      this.my = (float)((y - this.oy) / this.scale);
   }

   @Override
   public boolean mouseClicked(MouseButtonEvent click, boolean doubled) {
      this.updateMouse(click.x(), click.y());
      int button = KeyCompat.mouseToGlfw(click.button());

      if ((this.bindModule != null || this.bindSetting != null) && button == 0) {
         // a left click cancels an active key capture
         this.bindModule = null;
         this.bindSetting = null;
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
      return super.mouseClicked(click, doubled);
   }

   @Override
   public boolean mouseReleased(MouseButtonEvent click) {
      this.drag = null;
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
         return true;
      }

      return super.mouseScrolled(mouseX, mouseY, horizontalAmount, verticalAmount);
   }

   @Override
   public boolean keyPressed(KeyEvent input) {
      int key = KeyCompat.toGlfw(input.key());

      if (this.bindModule != null || this.bindSetting != null) {
         if (key == 256) {
            // ESC: cancel
         } else if (this.bindModule != null) {
            this.bindModule.setKeyCode(key == 261 || key == 259 ? -1 : key);
         } else {
            this.bindSetting.setBind(key == 261 || key == 259 ? -1 : key, 0);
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
         } else if (key == 257 || key == 335 || key == 256) {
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

      if (key == MenuModule.INSTANCE.getKeyCode()) {
         this.requestClose();
         return true;
      }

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
