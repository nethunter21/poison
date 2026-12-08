package gg.poison.legacy.music;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileInputStream;
import java.io.InputStream;
import java.io.RandomAccessFile;
import java.net.HttpURLConnection;
import java.net.URL;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Song tags, .lrc parsing and automatic synced lyrics from LRCLIB (free, any language).
 * Plain Java 8, no game classes: the same file is used by every POISON client version.
 */
public final class Lyrics {
    /** One timed lyric line. */
    public static final class Line {
        public final double time; public final String text;
        Line(double time, String text) { this.time = time; this.text = text; }
    }

    /** Title / artist / duration of a song file. */
    public static final class Meta {
        public String title = "", artist = ""; public double duration;
    }

    // ------------------------------------------------------------------ .lrc
    private static final Pattern TAG = Pattern.compile("\\[(\\d+):(\\d+(?:[.:]\\d+)?)\\]");

    public static List<Line> parse(InputStream in) {
        List<Line> out = new ArrayList<Line>();
        if (in == null) return out;
        try {
            String all = new String(readAll(in), StandardCharsets.UTF_8);
            if (all.startsWith("﻿")) all = all.substring(1);
            for (String raw : all.split("\r?\n")) {
                Matcher m = TAG.matcher(raw);
                List<Double> times = new ArrayList<Double>();
                int end = 0;
                while (m.find()) { times.add(Integer.parseInt(m.group(1)) * 60 + Double.parseDouble(m.group(2).replace(':', '.'))); end = m.end(); }
                if (times.isEmpty()) continue;
                String text = raw.substring(end).replaceAll("<\\d+:\\d+(?:\\.\\d+)?>", "").trim(); // strip word-level tags
                for (Double t : times) out.add(new Line(t, text));
            }
        } catch (Exception ignored) { }
        Collections.sort(out, new Comparator<Line>() { public int compare(Line a, Line b) { return Double.compare(a.time, b.time); } });
        return out;
    }

    public static File lrcFor(File song) { return new File(song.getParentFile(), song.getName().replaceFirst("\\.[^.]+$", "") + ".lrc"); }

    // ------------------------------------------------------------------ tags
    public static Meta meta(File f) {
        Meta m = new Meta();
        String name = f.getName().replaceFirst("\\.[^.]+$", "")
            .replaceFirst("^\\d{1,3}[\\s._-]+", "")
            .replaceAll("(?i)[(\\[][^)\\]]*(official|video|audio|lyric|visuali[sz]er|hd|hq|4k|remaster|explicit|clip)[^)\\]]*[)\\]]", "")
            .replace('_', ' ').replaceAll("\\s+", " ").trim();
        Matcher dash = Pattern.compile("^(.+?)\\s+[-–—]\\s+(.+)$").matcher(name);
        if (dash.find()) { m.artist = dash.group(1).trim(); m.title = dash.group(2).trim(); } else m.title = name;
        String low = f.getName().toLowerCase();
        try {
            if (low.endsWith(".ogg")) readOgg(f, m);
            else if (low.endsWith(".wav")) readWav(f, m);
        } catch (Exception ignored) { }
        return m;
    }

    private static void readOgg(File f, Meta m) throws Exception {
        RandomAccessFile raf = new RandomAccessFile(f, "r");
        try {
            int headLen = (int) Math.min(raf.length(), 256 * 1024);
            byte[] head = new byte[headLen];
            raf.readFully(head);
            int id = indexOf(head, "\u0001vorbis".getBytes(StandardCharsets.ISO_8859_1), 0);
            long rate = id >= 0 ? le32(head, id + 12) : 0;
            int cm = indexOf(head, "\u0003vorbis".getBytes(StandardCharsets.ISO_8859_1), 0);
            if (cm >= 0) {
                int p = cm + 7;
                p += 4 + (int) le32(head, p);
                long n = le32(head, p); p += 4;
                for (int i = 0; i < n && p + 4 < head.length; i++) {
                    int len = (int) le32(head, p); p += 4;
                    if (len < 0 || p + len > head.length) break;
                    String c = new String(head, p, len, StandardCharsets.UTF_8); p += len;
                    int eq = c.indexOf('=');
                    if (eq <= 0) continue;
                    String k = c.substring(0, eq).toUpperCase(), v = c.substring(eq + 1).trim();
                    if (k.equals("TITLE") && !v.isEmpty()) m.title = v;
                    if (k.equals("ARTIST") && !v.isEmpty()) m.artist = v;
                }
            }
            int tailLen = (int) Math.min(raf.length(), 65536);
            byte[] tail = new byte[tailLen];
            raf.seek(raf.length() - tailLen);
            raf.readFully(tail);
            int last = lastIndexOf(tail, "OggS".getBytes(StandardCharsets.ISO_8859_1));
            if (rate > 0 && last >= 0 && last + 14 <= tail.length) {
                long gran = le32(tail, last + 6) | (le32(tail, last + 10) << 32);
                m.duration = gran / (double) rate;
            }
        } finally { raf.close(); }
    }

    private static void readWav(File f, Meta m) throws Exception {
        javax.sound.sampled.AudioInputStream ais = javax.sound.sampled.AudioSystem.getAudioInputStream(f);
        try { m.duration = ais.getFrameLength() / ais.getFormat().getFrameRate(); } finally { ais.close(); }
    }

    private static long le32(byte[] b, int p) {
        return (b[p] & 0xFFL) | ((b[p + 1] & 0xFFL) << 8) | ((b[p + 2] & 0xFFL) << 16) | ((b[p + 3] & 0xFFL) << 24);
    }
    private static int indexOf(byte[] h, byte[] n, int from) {
        outer:
        for (int i = from; i <= h.length - n.length; i++) { for (int j = 0; j < n.length; j++) if (h[i + j] != n[j]) continue outer; return i; }
        return -1;
    }
    private static int lastIndexOf(byte[] h, byte[] n) {
        outer:
        for (int i = h.length - n.length; i >= 0; i--) { for (int j = 0; j < n.length; j++) if (h[i + j] != n[j]) continue outer; return i; }
        return -1;
    }

    // ------------------------------------------------------------------ LRCLIB
    private static JsonElement get(String path) throws Exception {
        HttpURLConnection c = (HttpURLConnection) new URL("https://lrclib.net/api" + path).openConnection();
        c.setConnectTimeout(8000);
        c.setReadTimeout(12000);
        c.setRequestProperty("User-Agent", "POISON-Client/1.6");
        c.setRequestProperty("Lrclib-Client", "POISON-Client/1.6");
        int code = c.getResponseCode();
        if (code == 404) return null;
        if (code != 200) throw new IllegalStateException("lyrics service answered " + code);
        return new JsonParser().parse(new String(readAll(c.getInputStream()), StandardCharsets.UTF_8));
    }
    private static String q(String k, String v) throws Exception { return k + "=" + URLEncoder.encode(v, "UTF-8"); }
    private static String str(JsonObject o, String k) { return o.has(k) && !o.get(k).isJsonNull() ? o.get(k).getAsString() : null; }

    private static JsonObject best(JsonElement list, double duration) {
        if (list == null || !list.isJsonArray()) return null;
        JsonObject best = null;
        double bestScore = Double.MAX_VALUE;
        for (JsonElement e : (JsonArray) list) {
            JsonObject o = e.getAsJsonObject();
            boolean instr = o.has("instrumental") && o.get("instrumental").getAsBoolean();
            double d = o.has("duration") && !o.get("duration").isJsonNull() ? o.get("duration").getAsDouble() : 0;
            double score = (str(o, "syncedLyrics") != null ? 0 : 100) + (duration > 0 && d > 0 ? Math.abs(d - duration) : 30) + (instr ? 500 : 0);
            if (score < bestScore) { bestScore = score; best = o; }
        }
        return best;
    }

    /**
     * Looks the song up and writes &lt;song&gt;.lrc next to it. Unsynced lyrics are spread over the
     * song so they still scroll. Returns true when a lyrics file was written. Blocking: call off-thread.
     */
    public static boolean fetch(File song, Meta m) {
        try {
            JsonObject hit = null;
            if (!m.artist.isEmpty() && m.duration > 0) {
                JsonElement e = get("/get?" + q("artist_name", m.artist) + "&" + q("track_name", m.title) + "&duration=" + Math.round(m.duration));
                if (e != null && e.isJsonObject()) hit = e.getAsJsonObject();
            }
            if (hit == null || (str(hit, "syncedLyrics") == null && str(hit, "plainLyrics") == null)) {
                JsonObject s = best(get("/search?" + q("track_name", m.title) + (m.artist.isEmpty() ? "" : "&" + q("artist_name", m.artist))), m.duration);
                if (s != null) hit = s;
            }
            if (hit == null || (str(hit, "syncedLyrics") == null && str(hit, "plainLyrics") == null)) {
                JsonObject s = best(get("/search?" + q("q", (m.artist + " " + m.title).trim())), m.duration);
                if (s != null) hit = s;
            }
            if (hit == null) return false;
            String synced = str(hit, "syncedLyrics"), plain = str(hit, "plainLyrics");
            if (synced == null && plain == null) return false;
            StringBuilder sb = new StringBuilder();
            sb.append("[ti:").append(m.title).append("]\n[ar:").append(m.artist).append("]\n");
            if (synced != null) sb.append(synced).append('\n');
            else {
                sb.append("[re:POISON auto-spread]\n");
                String[] lines = plain.split("\r?\n");
                List<String> keep = new ArrayList<String>();
                for (String l : lines) if (!l.trim().isEmpty()) keep.add(l.trim());
                double d = m.duration > 0 ? m.duration : keep.size() * 3.5;
                for (int i = 0; i < keep.size(); i++) {
                    double t = d * 0.06 + d * 0.88 * i / keep.size();
                    sb.append(String.format(java.util.Locale.ROOT, "[%02d:%05.2f]", (int) (t / 60), t % 60)).append(keep.get(i)).append('\n');
                }
            }
            java.nio.file.Files.write(lrcFor(song).toPath(), sb.toString().getBytes(StandardCharsets.UTF_8));
            return true;
        } catch (Exception e) {
            return false;
        }
    }

    static byte[] readAll(InputStream in) throws Exception {
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        byte[] b = new byte[8192];
        int n;
        try { while ((n = in.read(b)) > 0) out.write(b, 0, n); } finally { in.close(); }
        return out.toByteArray();
    }

    static List<Line> load(File lrc) {
        try { return lrc.exists() ? parse(new FileInputStream(lrc)) : new ArrayList<Line>(); } catch (Exception e) { return new ArrayList<Line>(); }
    }

    private Lyrics() {}
}
