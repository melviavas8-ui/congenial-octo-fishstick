package klodovka.daamky.client.modules.impl.render;

import com.darkmagician6.eventapi.EventTarget;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.ThreadLocalRandom;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.Camera;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;
import klodovka.daamky.DaamkyColor;
import klodovka.daamky.ModuleCategory;
import klodovka.daamky.ModuleInfo;
import klodovka.daamky.RenderState;
import klodovka.daamky.base.Module;
import klodovka.daamky.base.font.Fonts;
import klodovka.daamky.base.font.MsdfFont;
import klodovka.daamky.base.font.MsdfRenderer;
import klodovka.daamky.client.events.TickEvent;
import klodovka.daamky.client.events.WorldRenderEvent;
import klodovka.daamky.client.modules.impl.render.music.LrcParser;
import klodovka.daamky.client.modules.impl.render.music.LrcTrack;
import klodovka.daamky.client.modules.impl.render.music.LyricParticle3D;
import klodovka.daamky.client.modules.impl.render.music.OggStreamPlayer;
import klodovka.daamky.client.settings.BooleanSetting;
import klodovka.daamky.client.settings.ButtonSetting;
import klodovka.daamky.client.settings.ColorSetting;
import klodovka.daamky.client.settings.ModeSetting;
import klodovka.daamky.client.settings.SliderSetting;

/**
 * Local OGG + LRC lyrics in 3D around the player.
 * Port from client 1.1 Music Lyrics to 1.2 API.
 *
 * Place files in:  .minecraft/daamky/music/
 *   song.ogg
 *   song.lrc
 */
@ModuleInfo(
   name = "Music Lyrics",
   category = ModuleCategory.RENDER,
   description = "module.musiclyrics.description"
)
public class MusicLyricsModule extends Module {
   public static final MusicLyricsModule INSTANCE = new MusicLyricsModule();

   private static final String NONE = "Не выбрано";
   private static final float TEXT_SIZE = 28.0F;

   private final Path musicDirectory = FabricLoader.getInstance().getGameDir().resolve("daamky").resolve("music");

   private final ModeSetting track = new ModeSetting("module.musiclyrics.track", "module.musiclyrics.track.desc", NONE);
   private final ButtonSetting refresh = new ButtonSetting(
      "module.musiclyrics.refresh", "↻", "module.musiclyrics.refresh.desc", this::refreshTracks
   );
   private final ModeSetting animation = new ModeSetting(
      "module.musiclyrics.animation",
      "module.musiclyrics.animation.desc",
      "Vaporize", "LyricFlow", "Typewriter", "PopScale", "KineticSlide", "Fade"
   );
   private final ColorSetting textColor = new ColorSetting(
      "module.musiclyrics.textColor", new DaamkyColor(247, 250, 255, 255)
   );
   private final ModeSetting glowMode = new ModeSetting(
      "module.musiclyrics.glowMode",
      "module.musiclyrics.glowMode.desc",
      "Gradient", "Custom", "Rainbow"
   );
   private final ColorSetting glowColor = new ColorSetting(
      "module.musiclyrics.glowColor", new DaamkyColor(120, 150, 255, 255)
   );
   private final ColorSetting glowColor2 = new ColorSetting(
      "module.musiclyrics.glowColor2", new DaamkyColor(255, 110, 200, 255)
   );
   private final SliderSetting glowIntensity = new SliderSetting(
      "module.musiclyrics.glowIntensity", 1.2F, 0.0F, 3.0F, 0.1F
   );
   private final SliderSetting glowSize = new SliderSetting(
      "module.musiclyrics.glowSize", 1.0F, 0.4F, 2.5F, 0.1F
   );
   private final SliderSetting maxLines = new SliderSetting(
      "module.musiclyrics.maxLines", 3.0F, 1.0F, 6.0F, 1.0F
   );
   private final SliderSetting minDistance = new SliderSetting(
      "module.musiclyrics.minDistance", 2.0F, 1.2F, 4.0F, 0.1F
   );
   private final SliderSetting maxDistance = new SliderSetting(
      "module.musiclyrics.maxDistance", 4.5F, 2.0F, 7.0F, 0.1F
   );
   private final SliderSetting arcSpread = new SliderSetting(
      "module.musiclyrics.arcSpread", 70.0F, 20.0F, 85.0F, 5.0F
   );
   private final SliderSetting floatHeight = new SliderSetting(
      "module.musiclyrics.floatHeight", 0.5F, 0.1F, 2.0F, 0.1F
   );
   private final SliderSetting afterglow = new SliderSetting(
      "module.musiclyrics.afterglow", 700.0F, 0.0F, 2000.0F, 50.0F
   );
   private final BooleanSetting glowPulse = new BooleanSetting("module.musiclyrics.glowPulse", true);

   private final List<ModeSetting.Entry> trackEntries = new ArrayList<>();
   private final OggStreamPlayer player = new OggStreamPlayer();
   private final List<LyricParticle3D> activeParticles = new ArrayList<>();
   private List<LrcTrack> lyrics = List.of();
   private long startedAtNanos;
   private long durationMillis;
   private int currentLine;
   private boolean validated;

   private MusicLyricsModule() {
      this.refreshTracks();
   }

   private void refreshTracks() {
      try {
         Files.createDirectories(this.musicDirectory);
      } catch (IOException e) {
         this.message("Не удалось создать daamky/music: " + safeMessage(e));
         return;
      }

      for (ModeSetting.Entry entry : new ArrayList<>(this.trackEntries)) {
         this.track.method2100(entry);
      }
      this.trackEntries.clear();

      List<String> names = new ArrayList<>();
      names.add(NONE);
      try (var stream = Files.list(this.musicDirectory)) {
         stream.filter(Files::isRegularFile)
            .map(p -> p.getFileName().toString())
            .filter(n -> n.toLowerCase(Locale.ROOT).endsWith(".ogg"))
            .sorted(String.CASE_INSENSITIVE_ORDER)
            .forEach(names::add);
      } catch (IOException e) {
         this.message("Не удалось прочитать daamky/music: " + safeMessage(e));
      }

      for (String name : names) {
         ModeSetting.Entry entry = new ModeSetting.Entry(this.track, name);
         this.trackEntries.add(entry);
      }
      if (!this.trackEntries.isEmpty()) {
         this.trackEntries.get(0).method2103();
      }
      this.message("Найдено треков: " + Math.max(0, names.size() - 1));
   }

   @Override
   public void onEnable() {
      super.onEnable();
      this.validated = false;
      this.currentLine = 0;
      this.lyrics = List.of();
      this.activeParticles.clear();
   }

   @Override
   public void onDisable() {
      super.onDisable();
      this.player.close();
      this.lyrics = List.of();
      this.activeParticles.clear();
      this.currentLine = 0;
      this.durationMillis = 0L;
      this.validated = false;
   }

   @EventTarget
   public void onTick(TickEvent event) {
      if (mc.player == null || mc.level == null) {
         return;
      }

      if (!this.validated) {
         this.validated = true;
         if (!this.startSelectedTrack()) {
            this.setToggled(false);
            return;
         }
      }

      this.player.tick();
      long elapsed = (System.nanoTime() - this.startedAtNanos) / 1_000_000L;
      this.spawnDueLyrics(elapsed);
      long now = System.currentTimeMillis();
      long afterglowMs = (long) this.afterglow.getValue3();
      this.activeParticles.removeIf(p -> p.isDead(now, afterglowMs));

      if (this.durationMillis > 0L && elapsed >= this.durationMillis && this.player.isDrained()) {
         this.setToggled(false);
      }
   }

   @EventTarget
   public void onWorldRender(WorldRenderEvent event) {
      if (mc.player == null || mc.level == null || this.activeParticles.isEmpty()) {
         return;
      }

      long now = System.currentTimeMillis();
      Camera camera = mc.getEntityRenderDispatcher().camera;
      Vec3 camPos = camera.position();
      PoseStack stack = event.getMatrixStack();
      MsdfFont font = Fonts.NEW_REGULAR != null ? Fonts.NEW_REGULAR : Fonts.REGULAR;
      int baseRgb = this.textColor.method1445() & 0x00FFFFFF;

      RenderState.method1871();
      RenderState.method1877();
      RenderState.method1878();
      RenderState.method1882(false);

      for (LyricParticle3D particle : this.activeParticles) {
         particle.computeAnim(now);
         float alpha = particle.alpha();
         if (alpha <= 0.01F) {
            continue;
         }

         Vec3 pos = particle.position();
         double x = pos.x - camPos.x;
         double y = pos.y - camPos.y;
         double z = pos.z - camPos.z;

         int a = Mth.clamp((int) (alpha * 255.0F), 0, 255);
         int color = baseRgb | (a << 24);

         stack.pushPose();
         stack.translate(x, y, z);
         stack.mulPose(new Matrix4f().rotation(camera.rotation()));

         float worldScale = 0.02F * particle.scale();
         stack.scale(-worldScale, -worldScale, worldScale);

         if (Math.abs(particle.tilt()) > 0.01F) {
            stack.mulPose(new Matrix4f().rotation(Axis.ZP.rotationDegrees(particle.tilt())));
         }

         Matrix4f matrix = stack.last().pose();
         String text = particle.text();
         float width = font.getWidth(text, TEXT_SIZE);
         float drawX = -width * 0.5F;
         float drawY = -TEXT_SIZE * 0.35F;

         float intensity = this.glowIntensity.getValue3();
         if (intensity > 0.01F && particle.glow() > 0.01F) {
            int glowA = Mth.clamp((int) (alpha * particle.glow() * intensity * 90.0F), 0, 180);
            int glowRgb = this.resolveGlowRgb(particle, now) & 0x00FFFFFF;
            int gColor = glowRgb | (glowA << 24);
            float gScale = this.glowSize.getValue3();
            for (int i = 0; i < 3; i++) {
               float s = 1.0F + (i + 1) * 0.08F * gScale;
               stack.pushPose();
               stack.scale(s, s, s);
               Matrix4f gm = stack.last().pose();
               MsdfRenderer.renderText(font, text, TEXT_SIZE, gColor, gm, drawX / s, drawY / s, 0.0F);
               stack.popPose();
            }
         }

         MsdfRenderer.renderText(font, text, TEXT_SIZE, color, matrix, drawX, drawY, 0.0F);
         stack.popPose();
      }

      MsdfRenderer.flushBatch();
      RenderState.method1882(true);
      RenderState.method1876();
      RenderState.method1872();
   }

   private int resolveGlowRgb(LyricParticle3D particle, long now) {
      String mode = this.glowMode.get();
      if ("Rainbow".equals(mode)) {
         float hue = (particle.hueSeed() + (now % 4000L) / 4000.0F) % 1.0F;
         return java.awt.Color.HSBtoRGB(hue, 0.75F, 1.0F);
      }
      if ("Gradient".equals(mode)) {
         int c1 = this.glowColor.method1445();
         int c2 = this.glowColor2.method1445();
         float t = particle.hueSeed();
         int r = (int) (((c1 >> 16) & 255) * (1 - t) + ((c2 >> 16) & 255) * t);
         int g = (int) (((c1 >> 8) & 255) * (1 - t) + ((c2 >> 8) & 255) * t);
         int b = (int) ((c1 & 255) * (1 - t) + (c2 & 255) * t);
         return (r << 16) | (g << 8) | b;
      }
      return this.glowColor.method1445();
   }

   private boolean startSelectedTrack() {
      String selected = this.track.get();
      if (selected == null || selected.isBlank() || NONE.equals(selected)) {
         this.message("Сначала выбери трек (нажми Обновить, если список пуст).");
         return false;
      }
      if (!selected.toLowerCase(Locale.ROOT).endsWith(".ogg")) {
         this.message("Нужен файл .ogg");
         return false;
      }

      Path audio = this.musicDirectory.resolve(selected).normalize();
      if (!audio.startsWith(this.musicDirectory.normalize()) || !Files.isRegularFile(audio)) {
         this.message("OGG не найден в daamky/music");
         return false;
      }

      String base = stripExtension(audio.getFileName().toString());
      Path lrc = this.musicDirectory.resolve(base + ".lrc");
      if (!Files.isRegularFile(lrc)) {
         this.message("Рядом нет файла " + base + ".lrc");
         return false;
      }

      try {
         this.lyrics = LrcParser.read(lrc);
         if (this.lyrics.isEmpty()) {
            this.message("В LRC нет строк с тайм-кодами");
            return false;
         }
         this.player.open(audio);
         this.durationMillis = this.player.getDurationMillis();
         this.startedAtNanos = System.nanoTime();
         this.currentLine = 0;
         this.activeParticles.clear();
         this.message("Играет: " + selected + " (" + this.lyrics.size() + " строк)");
         return true;
      } catch (Exception e) {
         this.message("Ошибка: " + safeMessage(e));
         this.player.close();
         return false;
      }
   }

   private void spawnDueLyrics(long elapsedMs) {
      if (mc.player == null || this.lyrics.isEmpty()) {
         return;
      }
      int max = Math.max(1, (int) this.maxLines.getValue3());
      while (this.currentLine < this.lyrics.size()) {
         LrcTrack line = this.lyrics.get(this.currentLine);
         if (line.timeMs() > elapsedMs) {
            break;
         }
         if (this.activeParticles.size() < max) {
            this.activeParticles.add(this.createParticle(line));
         }
         this.currentLine++;
      }
   }

   private LyricParticle3D createParticle(LrcTrack line) {
      Vec3 playerPos = mc.player.position().add(0.0, mc.player.getBbHeight() * 0.85, 0.0);
      float minD = this.minDistance.getValue3();
      float maxD = Math.max(minD + 0.1F, this.maxDistance.getValue3());
      float dist = minD + ThreadLocalRandom.current().nextFloat() * (maxD - minD);
      float halfArc = this.arcSpread.getValue3() * 0.5F;
      float yawDeg = mc.player.getYRot()
         + ThreadLocalRandom.current().nextFloat() * this.arcSpread.getValue3()
         - halfArc;
      float yawRad = yawDeg * ((float) Math.PI / 180.0F);
      double dx = -Math.sin(yawRad) * dist;
      double dz = Math.cos(yawRad) * dist;
      Vec3 base = playerPos.add(dx, 0.15 + ThreadLocalRandom.current().nextFloat() * 0.4, dz);
      float tilt = ThreadLocalRandom.current().nextBoolean() ? 1.0F : -1.0F;
      long duration = 2200L + ThreadLocalRandom.current().nextLong(800L);
      return new LyricParticle3D(
         line.text(),
         base,
         System.currentTimeMillis(),
         duration,
         this.floatHeight.getValue3(),
         tilt,
         this.animation.get()
      );
   }

   private void message(String text) {
      if (mc != null && mc.player != null) {
         mc.player.sendSystemMessage(Component.literal("§b[Music Lyrics] §f" + text));
      }
   }

   private static String stripExtension(String name) {
      int dot = name.lastIndexOf('.');
      return dot > 0 ? name.substring(0, dot) : name;
   }

   private static String safeMessage(Throwable t) {
      String m = t.getMessage();
      return m == null || m.isBlank() ? t.getClass().getSimpleName() : m;
   }
}
