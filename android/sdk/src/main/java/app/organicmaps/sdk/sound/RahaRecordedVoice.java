package app.organicmaps.sdk.sound;

import android.content.Context;
import android.speech.tts.TextToSpeech;
import java.io.*;
import java.util.HashMap;
import java.util.Map;
import java.util.zip.ZipInputStream;
import java.util.zip.ZipEntry;
import java.nio.charset.StandardCharsets;

/** Exact phrase substitution; Android TTS retains queue, focus and stop semantics. */
final class RahaRecordedVoice {
  private static InputStream openBank(Context context) throws IOException {
    File target = new File(context.getCacheDir(), "raha_nav_583cd191b8a0a4d1.zip");
    if (!target.isFile() || target.length() != 19999967L) {
      File tmp = new File(target.getPath() + ".tmp");
      try (FileOutputStream out = new FileOutputStream(tmp)) {
        byte[] buffer = new byte[8192];
        for (int i = 0; i < 306; i++) {
          String part = String.format(java.util.Locale.ROOT, "raha_nav_parts/part%04d", i);
          try (InputStream in = context.getAssets().open(part)) {
            int n; while ((n = in.read(buffer)) != -1) out.write(buffer, 0, n);
          }
        }
      }
      if (tmp.length() != 19999967L || !tmp.renameTo(target)) {
        tmp.delete(); throw new IOException("Voice bank assembly failed");
      }
    }
    return new FileInputStream(target);
  }

  private static final Map<String,String> index = new HashMap<>();
  private static boolean loaded;
  private static String key(String s) {
    return s.replace('ي','ی').replace('ك','ک').replace('\u200c',' ')
        .replaceAll("[\\p{Punct}،؛؟]", " ").replaceAll("\\s+", " ").trim();
  }
  static synchronized void register(Context context, TextToSpeech tts, String text) {
    if (context == null || tts == null || text == null) return;
    try {
      if (!loaded) {
        try (ZipInputStream zip = new ZipInputStream(openBank(context))) {
          ZipEntry e;
          while ((e = zip.getNextEntry()) != null) {
            if (!e.getName().equals("index.tsv")) continue;
            BufferedReader reader = new BufferedReader(new InputStreamReader(zip, StandardCharsets.UTF_8));
            String line;
            while ((line = reader.readLine()) != null) {
              String[] parts = line.split("\\t", 2);
              if (parts.length == 2 && parts[1].matches("[0-9]+\\.wav")) index.put(key(parts[0]), parts[1]);
            }
            loaded = true;
            break;
          }
        }
      }
      String name = index.get(key(text));
      if (name == null) return;
      File dir = new File(context.getCacheDir(), "raha_voice_v1");
      if (!dir.isDirectory() && !dir.mkdirs()) return;
      File file = new File(dir, name);
      if (!file.isFile()) {
        try (ZipInputStream zip = new ZipInputStream(openBank(context))) {
          ZipEntry e;
          while ((e = zip.getNextEntry()) != null) {
            if (!name.equals(e.getName())) continue;
            File tmp = new File(dir, name + ".tmp");
            try (FileOutputStream out = new FileOutputStream(tmp)) {
              byte[] buffer = new byte[8192]; int n;
              while ((n = zip.read(buffer)) != -1) out.write(buffer,0,n);
            }
            if (!tmp.renameTo(file)) { tmp.delete(); return; }
            break;
          }
        }
      }
      if (file.isFile()) tts.addSpeech(text, file);
    } catch (IOException | RuntimeException ignored) {
      // Existing system speech remains the fallback.
    }
  }
}
