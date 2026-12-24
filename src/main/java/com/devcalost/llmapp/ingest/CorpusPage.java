package com.devcalost.llmapp.ingest;


import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * One help page from corpus/. Line 1 is "# Title"; line 3 is a comment such as
 * &lt;!-- category: billing | source: ... | url: ... | updated: 2026-03-15 --&gt;.
 */
public record CorpusPage(String file, String title, Map<String, String> meta, String body) {

  private static final Pattern META = Pattern.compile("<!--(.*?)-->");

  public static CorpusPage read(Path path) throws IOException {
    String text = Files.readString(path);
    String title = text.lines().findFirst().orElse("").replaceFirst("^#\\s*", "").strip();
    Map<String, String> meta = new HashMap<>();
    Matcher m = META.matcher(text);
    if (m.find()) {
      for (String part : m.group(1).split("\\|")) {
        String[] kv = part.split(":", 2);
        if (kv.length == 2) meta.put(kv[0].strip(), kv[1].strip());
      }
    }
    String body = META.matcher(text).replaceFirst("").strip();
    return new CorpusPage(path.getFileName().toString(), title, meta, body);
  }

  public String category() {
    return meta.getOrDefault("category", "unknown");
  }
}