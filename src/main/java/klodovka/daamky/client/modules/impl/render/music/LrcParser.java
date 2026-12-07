package klodovka.daamky.client.modules.impl.render.music;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Simple LRC parser.
 * Supports tags like [mm:ss.xx] or [mm:ss.xxx] before the line text.
 */
public final class LrcParser {
   private static final Pattern TIME_TAG = Pattern.compile("\\[(\\d{1,2}):(\\d{2})(?:\\.(\\d{1,3}))?]");

   private LrcParser() {
   }

   public static List<LrcTrack> read(Path path) throws IOException {
      List<String> lines = Files.readAllLines(path, StandardCharsets.UTF_8);
      List<LrcTrack> tracks = new ArrayList<>();

      for (String raw : lines) {
         if (raw == null || raw.isBlank()) {
            continue;
         }
         String line = raw.trim();
         // Skip metadata tags like [ti:], [ar:], [al:], [by:], [offset:]
         if (line.length() > 4 && line.charAt(0) == '[' && Character.isLetter(line.charAt(1))) {
            continue;
         }

         Matcher matcher = TIME_TAG.matcher(line);
         List<Long> times = new ArrayList<>();
         int lastEnd = 0;
         while (matcher.find()) {
            lastEnd = matcher.end();
            int minutes = Integer.parseInt(matcher.group(1));
            int seconds = Integer.parseInt(matcher.group(2));
            String frac = matcher.group(3);
            int millis = 0;
            if (frac != null && !frac.isEmpty()) {
               if (frac.length() == 1) {
                  millis = Integer.parseInt(frac) * 100;
               } else if (frac.length() == 2) {
                  millis = Integer.parseInt(frac) * 10;
               } else {
                  millis = Integer.parseInt(frac.substring(0, Math.min(3, frac.length())));
               }
            }
            times.add(minutes * 60_000L + seconds * 1_000L + millis);
         }

         if (times.isEmpty()) {
            continue;
         }

         String text = line.substring(lastEnd).trim();
         if (text.isEmpty()) {
            continue;
         }

         for (Long time : times) {
            tracks.add(new LrcTrack(time, text));
         }
      }

      tracks.sort(Comparator.comparingLong(LrcTrack::timeMs));
      return tracks;
   }
}
