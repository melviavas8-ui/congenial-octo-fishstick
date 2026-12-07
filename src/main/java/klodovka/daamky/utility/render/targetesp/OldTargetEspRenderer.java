package klodovka.daamky.utility.render.targetesp;

import com.mojang.renderpearl.api.pipeline.BlendFactor;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.renderpearl.api.pipeline.PrimitiveTopology;
import java.util.Random;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import org.joml.Matrix4f;
import klodovka.daamky.Daamky;
import klodovka.daamky.DaamkyColor;
import klodovka.daamky.RenderState;
import klodovka.daamky.utility.misc.ColorUtils;
import klodovka.daamky.utility.render.ImmediateRenderer;
import klodovka.daamky.utility.render.Tesselator;
import klodovka.daamky.utility.render.TextureFilterUtils;

/**
 * Port of client 1.1 TargetESP styles to 1.2 render stack.
 * Textures expected under assets/daamky/OldTargetESP/ (with fallbacks).
 */
public final class OldTargetEspRenderer {
   private static final Identifier TEX_SOFT = idVisual("soft_64");
   private static final Identifier TEX_STAR = idVisual("star_128");
   private static final Identifier TEX_DOT = idVisual("dot_64");
   private static final Identifier TEX_VORTEX = idVisual("vortex_384");
   private static final Identifier TEX_BRACKETS = idVisual("brackets_384");

   private static final Identifier TEX_GHOST = idOld("ghost-glow.png", TEX_SOFT);
   private static final Identifier TEX_RHOMB = idOld("rhomb.png", TEX_STAR);
   private static final Identifier TEX_MARKER = idOld("marker.png", TEX_DOT);
   private static final Identifier TEX_SKULL = idOld("skull.png", TEX_STAR);
   private static final Identifier TEX_CHAIN = idOld("chain.png", TEX_SOFT);

   private static final Matrix4f TMP = new Matrix4f();
   private static float CAM_YAW;
   private static float CAM_PITCH;
   private static final Random RANDOM = new Random();
   private static final float[] ROT_SPEED = new float[3];
   private static final float[] PITCH_SPEED = new float[3];
   private static final float[] PITCH_PHASE = new float[3];
   private static final float[] YAW_BASE = new float[3];
   private static LivingEntity seededFor;

   private OldTargetEspRenderer() {
   }

   public static void render(
      String mode,
      String circleMode,
      String lightningMode,
      Matrix4f view,
      double x,
      double y,
      double z,
      float width,
      float height,
      float alpha,
      float hurt,
      float impact,
      float size,
      float speed,
      float time,
      int primary,
      int secondary,
      boolean depthTest,
      float camYaw,
      float camPitch
   ) {
      CAM_YAW = camYaw;
      CAM_PITCH = camPitch;
      if (alpha <= 0.01F) {
         return;
      }

      RenderState.method1871();
      if (depthTest) {
         RenderState.method1878();
      } else {
         RenderState.method1879();
      }
      RenderState.method1882(false);
      RenderState.method1877();

      float cy = height * 0.5F;
      String m = mode == null ? "Ghost" : mode;

      switch (m) {
         case "Rhomb", "Rhomb 2" -> renderRhomb(view, x, y, z, cy, width, alpha, hurt, impact, size, time, primary, secondary, m.equals("Rhomb 2"));
         case "Skull" -> renderBillboard(view, x, y, z, cy, 0.48F * size * (1.0F - 0.14F * easeOutCubic(impact)), alpha * 1.85F, time * 0.0F, TEX_SKULL, primary, secondary);
         case "Chain" -> renderChain(view, x, y, z, height, width, alpha, hurt, impact, size, speed, time, primary, secondary);
         case "Vortex" -> renderVortexLayers(view, x, y, z, cy, width, alpha, hurt, size, speed, time, primary, TEX_VORTEX);
         case "Crystal" -> renderCrystal(view, x, y, z, height, width, alpha, hurt, impact, size, speed, time, primary, secondary);
         case "Circle" -> renderCircle(view, x, y, z, height, width, alpha, hurt, impact, size, speed, time, primary, secondary, "2".equals(circleMode));
         case "Lightning" -> renderLightning(view, x, y, z, height, width, alpha, hurt, impact, size, speed, time, primary, secondary, "2".equals(lightningMode));
         default -> renderGhost(view, x, y, z, height, alpha, size, time, primary, secondary);
      }

      RenderState.method1882(true);
      RenderState.method1878();
      RenderState.method1876();
      RenderState.method1872();
      RenderState.method1873();
   }

   private static void renderGhost(Matrix4f view, double x, double y, double z, float height, float alpha, float size, float time, int primary, int secondary) {
      float baseY = height * 0.6F;
      int count = Math.max(4, Math.round(10.0F * alpha));
      float radius = 0.8F * size;
      beginTextured(TEX_GHOST, true);
      BufferBuilder buf = Tesselator.getInstance().begin(PrimitiveTopology.QUADS, DefaultVertexFormat.POSITION_TEX_COLOR);

      for (int t = 0; t < 3; t++) {
         for (int i = 0; i < count; i++) {
            double angle = 0.2 * ((double) time * 55.0 - (double) i * 20.0) / 40.0 + t * 2.1;
            double sin = Math.sin(angle) * radius;
            double cos = Math.cos(angle) * radius;
            double px;
            double py;
            double pz;
            if (t == 0) {
               px = sin;
               py = cos * 0.35;
               pz = cos;
            } else if (t == 1) {
               px = cos;
               py = sin * 0.35;
               pz = sin;
            } else {
               px = sin;
               py = cos;
               pz = -cos * 0.5;
            }
            float particleSize = 0.35F * size * (1.0F - i / (float) (count + 2));
            int a = (int) ((255 - i * 12) * alpha);
            int c = ColorUtils.method6439(i % 2 == 0 ? primary : secondary, Mth.clamp(a / 255.0F, 0.0F, 1.0F));
            float rot = time * 36.0F - i * 10.0F;
            quadBillboard(buf, view, x + px, y + baseY + py, z + pz, particleSize, rot, c);
         }
      }

      flush(buf);
   }

   private static void renderRhomb(
      Matrix4f view,
      double x,
      double y,
      double z,
      float cy,
      float width,
      float alpha,
      float hurt,
      float impact,
      float size,
      float time,
      int primary,
      int secondary,
      boolean variant2
   ) {
      float scale = width * 1.1F * size * (1.0F - 0.12F * easeOutCubic(impact));
      float rot = time * (variant2 ? 80.0F : 45.0F);
      int c1 = tint(primary, alpha, hurt);
      int c2 = tint(secondary, alpha * 0.95F, hurt);
      beginTextured(variant2 ? TEX_MARKER : TEX_RHOMB, true);
      BufferBuilder buf = Tesselator.getInstance().begin(PrimitiveTopology.QUADS, DefaultVertexFormat.POSITION_TEX_COLOR);
      quadBillboard(buf, view, x, y + cy, z, scale, rot, c1);
      if (variant2) {
         quadBillboard(buf, view, x, y + cy, z, scale * 0.72F, -rot * 1.3F, c2);
      }
      flush(buf);
   }

   private static void renderBillboard(
      Matrix4f view, double x, double y, double z, float cy, float scale, float alpha, float rot, Identifier texture, int primary, int secondary
   ) {
      int c1 = ColorUtils.method6439(primary, Mth.clamp(alpha, 0.0F, 1.0F));
      int c2 = ColorUtils.method6439(secondary, Mth.clamp(alpha * 0.95F, 0.0F, 1.0F));
      beginTextured(texture, true);
      BufferBuilder buf = Tesselator.getInstance().begin(PrimitiveTopology.QUADS, DefaultVertexFormat.POSITION_TEX_COLOR);
      // gradient-ish: same color is fine for billboard
      quadBillboard(buf, view, x, y + cy, z, scale, rot, ColorUtils.method6439(c1, 1.0F));
      flush(buf);
   }

   private static void renderChain(
      Matrix4f view,
      double x,
      double y,
      double z,
      float height,
      float width,
      float alpha,
      float hurt,
      float impact,
      float size,
      float speed,
      float time,
      int primary,
      int secondary
   ) {
      float anim = time * 20.0F * speed;
      float impactE = easeOutCubic(impact);
      float baseRadius = width * 1.35F * size * (1.0F - impactE * 0.18F);
      float bandHeight = Math.max(0.9F, height * 0.54F * size);
      float cy = height * 0.52F;
      int start = tint(primary, alpha, hurt);
      int end = tint(secondary, alpha * 0.92F, hurt);

      beginTextured(TEX_CHAIN, true);
      BufferBuilder buf = Tesselator.getInstance().begin(PrimitiveTopology.QUADS, DefaultVertexFormat.POSITION_TEX_COLOR);
      renderChainBand(buf, view, x, y + cy, z, baseRadius * 0.9F, bandHeight * (1.0F - impactE * 0.08F), anim * 5.0F, start, end, 64);
      renderChainBand(buf, view, x, y + cy, z, baseRadius * 0.98F, bandHeight * 0.8F * (1.0F - impactE * 0.12F), -anim * 4.6F, end, start, 64);
      flush(buf);
   }

   private static void renderChainBand(
      BufferBuilder buf, Matrix4f view, double x, double y, double z, float radius, float bandHeight, float spin, int c0, int c1, int segments
   ) {
      float bottomY = -bandHeight * 0.5F;
      float topY = bandHeight * 0.5F;
      for (int i = 0; i < segments; i++) {
         float p0 = (float) i / segments;
         float p1 = (float) (i + 1) / segments;
         float a0 = (p0 * (float) (Math.PI * 2.0) + spin * (float) (Math.PI / 180.0));
         float a1 = (p1 * (float) (Math.PI * 2.0) + spin * (float) (Math.PI / 180.0));
         float x0 = Mth.cos(a0) * radius;
         float z0 = Mth.sin(a0) * radius;
         float x1 = Mth.cos(a1) * radius;
         float z1 = Mth.sin(a1) * radius;
         int col0 = ColorUtils.method6439(c0, 1.0F);
         int col1 = ColorUtils.method6439(c1, 1.0F);
         // two triangles as quad strip segment (vertical band)
         worldQuad(buf, view, x + x0, y + bottomY, z + z0, x + x0, y + topY, z + z0, x + x1, y + topY, z + z1, x + x1, y + bottomY, z + z1, p0, 0, p0, 1, p1, 1, p1, 0, col0, col0, col1, col1);
      }
   }

   private static void renderVortexLayers(
      Matrix4f view, double x, double y, double z, float cy, float width, float alpha, float hurt, float size, float speed, float time, int primary, Identifier tex
   ) {
      ensureSeed(null);
      beginTextured(tex, true);
      BufferBuilder buf = Tesselator.getInstance().begin(PrimitiveTopology.QUADS, DefaultVertexFormat.POSITION_TEX_COLOR);
      float scale = width * 2.2F * size;
      for (int i = 0; i < 3; i++) {
         float yaw = time * 60.0F * speed * ROT_SPEED[i] + YAW_BASE[i];
         float pitch = Mth.sin(time * PITCH_SPEED[i] * speed + PITCH_PHASE[i]) * 22.0F;
         int c = ColorUtils.method6439(tint(primary, alpha * (1.0F - i * 0.12F), hurt), 1.0F);
         orientedQuad(buf, view, x, y + cy, z, scale * (1.0F - i * 0.04F), yaw, pitch, c);
      }
      flush(buf);
   }

   private static void renderCrystal(
      Matrix4f view,
      double x,
      double y,
      double z,
      float height,
      float width,
      float alpha,
      float hurt,
      float impact,
      float size,
      float speed,
      float time,
      int primary,
      int secondary
   ) {
      float cy = height * 0.5F;
      float r = width * 0.9F * size * (1.0F + 0.08F * Mth.sin(time * 4.0F * speed));
      int c0 = tint(primary, alpha, hurt);
      int c1 = tint(secondary, alpha * 0.85F, hurt);
      beginTextured(TEX_SOFT, true);
      BufferBuilder buf = Tesselator.getInstance().begin(PrimitiveTopology.QUADS, DefaultVertexFormat.POSITION_TEX_COLOR);
      for (int i = 0; i < 6; i++) {
         float yaw = i * 60.0F + time * 35.0F * speed;
         float pitch = 25.0F + Mth.sin(time * 2.0F + i) * 10.0F;
         orientedQuad(buf, view, x, y + cy, z, r, yaw, pitch, i % 2 == 0 ? c0 : c1);
      }
      flush(buf);
   }

   private static void renderCircle(
      Matrix4f view,
      double x,
      double y,
      double z,
      float height,
      float width,
      float alpha,
      float hurt,
      float impact,
      float size,
      float speed,
      float time,
      int primary,
      int secondary,
      boolean style2
   ) {
      float radius = width * 1.15F * size;
      float cy = height * 0.08F;
      int segments = style2 ? 48 : 36;
      int c0 = tint(primary, alpha, hurt);
      int c1 = tint(secondary, alpha, hurt);
      float spin = time * 50.0F * speed;
      beginTextured(TEX_SOFT, true);
      BufferBuilder buf = Tesselator.getInstance().begin(PrimitiveTopology.QUADS, DefaultVertexFormat.POSITION_TEX_COLOR);
      for (int i = 0; i < segments; i++) {
         float p0 = (float) i / segments;
         float p1 = (float) (i + 1) / segments;
         float a0 = p0 * (float) (Math.PI * 2.0) + spin * (float) (Math.PI / 180.0);
         float a1 = p1 * (float) (Math.PI * 2.0) + spin * (float) (Math.PI / 180.0);
         float x0 = Mth.cos(a0) * radius;
         float z0 = Mth.sin(a0) * radius;
         float x1 = Mth.cos(a1) * radius;
         float z1 = Mth.sin(a1) * radius;
         float h = 0.04F + 0.02F * Mth.sin(time * 3.0F + i);
         int col = ColorUtils.method6439((i & 1) == 0 ? c0 : c1, 1.0F);
         worldQuad(buf, view, x + x0, y + cy - h, z + z0, x + x0, y + cy + h, z + z0, x + x1, y + cy + h, z + z1, x + x1, y + cy - h, z + z1, 0, 0, 0, 1, 1, 1, 1, 0, col, col, col, col);
      }
      // impact pulse
      if (impact > 0.01F) {
         float pr = radius * (1.0F + impact * 0.35F);
         int pc = ColorUtils.method6439(0xFFFF5555, alpha * impact);
         for (int i = 0; i < segments; i++) {
            float p0 = (float) i / segments;
            float p1 = (float) (i + 1) / segments;
            float a0 = p0 * (float) (Math.PI * 2.0);
            float a1 = p1 * (float) (Math.PI * 2.0);
            float x0 = Mth.cos(a0) * pr;
            float z0 = Mth.sin(a0) * pr;
            float x1 = Mth.cos(a1) * pr;
            float z1 = Mth.sin(a1) * pr;
            worldQuad(buf, view, x + x0, y + cy - 0.02F, z + z0, x + x0, y + cy + 0.02F, z + z0, x + x1, y + cy + 0.02F, z + z1, x + x1, y + cy - 0.02F, z + z1, 0, 0, 0, 1, 1, 1, 1, 0, pc, pc, pc, pc);
         }
      }
      flush(buf);
   }

   private static void renderLightning(
      Matrix4f view,
      double x,
      double y,
      double z,
      float height,
      float width,
      float alpha,
      float hurt,
      float impact,
      float size,
      float speed,
      float time,
      int primary,
      int secondary,
      boolean style2
   ) {
      int bolts = style2 ? 5 : 3;
      float cy = height * 0.5F;
      beginTextured(TEX_SOFT, true);
      BufferBuilder buf = Tesselator.getInstance().begin(PrimitiveTopology.QUADS, DefaultVertexFormat.POSITION_TEX_COLOR);
      RANDOM.setSeed((long) (time * 10.0F) ^ (long) (x * 1000));
      for (int b = 0; b < bolts; b++) {
         float angle = b * (float) (Math.PI * 2.0 / bolts) + time * 1.7F * speed;
         float len = height * (0.7F + 0.25F * size);
         float thick = 0.035F * size;
         int col = ColorUtils.method6439(b % 2 == 0 ? tint(primary, alpha, hurt) : tint(secondary, alpha, hurt), 1.0F);
         float px = 0;
         float py = -len * 0.5F;
         float pz = 0;
         int segs = 8;
         for (int s = 0; s < segs; s++) {
            float nx = Mth.cos(angle) * (len / segs) + (RANDOM.nextFloat() - 0.5F) * 0.15F;
            float ny = len / segs;
            float nz = Mth.sin(angle) * (len / segs) + (RANDOM.nextFloat() - 0.5F) * 0.15F;
            float x0 = px;
            float y0 = py;
            float z0 = pz;
            px += nx;
            py += ny;
            pz += nz;
            // thin camera-facing segment approximated as small billboards along the bolt
            float mx = (x0 + px) * 0.5F;
            float my = (y0 + py) * 0.5F;
            float mz = (z0 + pz) * 0.5F;
            quadBillboard(buf, view, x + mx, y + cy + my, z + mz, thick * (1.2F - s * 0.05F), time * 90.0F, col);
         }
      }
      if (impact > 0.05F) {
         int glow = ColorUtils.method6439(0xFFFF6666, alpha * impact * 0.7F);
         quadBillboard(buf, view, x, y + cy, z, width * size * (0.8F + impact), 0.0F, glow);
      }
      flush(buf);
   }

   // ---- helpers ----

   private static void beginTextured(Identifier texture, boolean additive) {
      RenderState.method1898("core/position_tex_color");
      RenderState.method1890(0, texture);
      if (additive) {
         RenderState.method1875(BlendFactor.SRC_ALPHA, BlendFactor.ONE, BlendFactor.ZERO, BlendFactor.ONE);
      } else {
         RenderState.method1875(BlendFactor.SRC_ALPHA, BlendFactor.ONE_MINUS_SRC_ALPHA, BlendFactor.ZERO, BlendFactor.ONE);
      }
   }

   private static void flush(BufferBuilder buf) {
      ImmediateRenderer.method8015(buf.buildOrThrow());
   }

   private static void quadBillboard(BufferBuilder buf, Matrix4f view, double x, double y, double z, float scale, float rotDeg, int color) {
      TMP.set(view)
         .translate((float) x, (float) y, (float) z)
         .rotateY(CAM_YAW + (float) Math.PI)
         .rotateX(-CAM_PITCH)
         .rotateZ(rotDeg * (float) (Math.PI / 180.0));
      float hs = scale;
      buf.addVertex(TMP, -hs, -hs, 0.0F).setUv(0.0F, 0.0F).setColor(color);
      buf.addVertex(TMP, -hs, hs, 0.0F).setUv(0.0F, 1.0F).setColor(color);
      buf.addVertex(TMP, hs, hs, 0.0F).setUv(1.0F, 1.0F).setColor(color);
      buf.addVertex(TMP, hs, -hs, 0.0F).setUv(1.0F, 0.0F).setColor(color);
   }

   private static void orientedQuad(BufferBuilder buf, Matrix4f view, double x, double y, double z, float scale, float yawDeg, float pitchDeg, int color) {
      TMP.set(view)
         .translate((float) x, (float) y, (float) z)
         .rotateY(yawDeg * (float) (Math.PI / 180.0))
         .rotateX(pitchDeg * (float) (Math.PI / 180.0));
      buf.addVertex(TMP, -scale, 0.0F, -scale).setUv(0.0F, 0.0F).setColor(color);
      buf.addVertex(TMP, -scale, 0.0F, scale).setUv(0.0F, 1.0F).setColor(color);
      buf.addVertex(TMP, scale, 0.0F, scale).setUv(1.0F, 1.0F).setColor(color);
      buf.addVertex(TMP, scale, 0.0F, -scale).setUv(1.0F, 0.0F).setColor(color);
   }

   private static void worldQuad(
      BufferBuilder buf,
      Matrix4f view,
      double x0,
      double y0,
      double z0,
      double x1,
      double y1,
      double z1,
      double x2,
      double y2,
      double z2,
      double x3,
      double y3,
      double z3,
      float u0,
      float v0,
      float u1,
      float v1,
      float u2,
      float v2,
      float u3,
      float v3,
      int c0,
      int c1,
      int c2,
      int c3
   ) {
      buf.addVertex(view, (float) x0, (float) y0, (float) z0).setUv(u0, v0).setColor(c0);
      buf.addVertex(view, (float) x1, (float) y1, (float) z1).setUv(u1, v1).setColor(c1);
      buf.addVertex(view, (float) x2, (float) y2, (float) z2).setUv(u2, v2).setColor(c2);
      buf.addVertex(view, (float) x3, (float) y3, (float) z3).setUv(u3, v3).setColor(c3);
   }

   private static int tint(int rgb, float alpha, float hurt) {
      int c = rgb;
      if (hurt > 0.01F) {
         int r = c >> 16 & 0xFF;
         int g = c >> 8 & 0xFF;
         int b = c & 0xFF;
         r = Mth.lerpInt(hurt, r, 255);
         g = Mth.lerpInt(hurt, g, 60);
         b = Mth.lerpInt(hurt, b, 60);
         c = r << 16 | g << 8 | b;
      }
      return ColorUtils.method6439(c | 0xFF000000, Mth.clamp(alpha, 0.0F, 1.0F));
   }

   private static float easeOutCubic(float value) {
      float clamped = Mth.clamp(value, 0.0F, 1.0F);
      float inv = 1.0F - clamped;
      return 1.0F - inv * inv * inv;
   }

   private static void ensureSeed(LivingEntity target) {
      if (seededFor != target) {
         seededFor = target;
         for (int i = 0; i < 3; i++) {
            ROT_SPEED[i] = 0.7F + RANDOM.nextFloat() * 0.8F;
            PITCH_SPEED[i] = 0.6F + RANDOM.nextFloat() * 1.2F;
            PITCH_PHASE[i] = RANDOM.nextFloat() * (float) (Math.PI * 2.0);
            YAW_BASE[i] = RANDOM.nextFloat() * 360.0F;
         }
      }
   }

   private static Identifier idVisual(String name) {
      Identifier id = Daamky.method1501("visuals/targetesp/" + name + ".png");
      TextureFilterUtils.smooth(id);
      return id;
   }

   private static Identifier idOld(String file, Identifier fallback) {
      try {
         Identifier id = Daamky.method1501("OldTargetESP/" + file);
         TextureFilterUtils.smooth(id);
         return id;
      } catch (Throwable t) {
         return fallback;
      }
   }
}
