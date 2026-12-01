package id.naskun.qrissuara;

import android.content.Context;
import android.content.SharedPreferences;

import java.io.File;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/** Penyimpanan pengaturan & riwayat pembayaran di HP. */
public final class Store {
    private Store() {}

    private static SharedPreferences p(Context c) {
        return c.getSharedPreferences("qris_suara", Context.MODE_PRIVATE);
    }

    public static File qrisFile(Context c) {
        return new File(c.getFilesDir(), "qris_image");
    }

    public static boolean allApps(Context c) { return p(c).getBoolean("all_apps", true); }
    public static void setAllApps(Context c, boolean v) { p(c).edit().putBoolean("all_apps", v).apply(); }

    public static Set<String> selected(Context c) {
        return new HashSet<>(p(c).getStringSet("selected", new HashSet<String>()));
    }
    public static void setSelected(Context c, String pkg, boolean on) {
        Set<String> s = selected(c);
        if (on) s.add(pkg); else s.remove(pkg);
        p(c).edit().putStringSet("selected", s).apply();
    }

    public static Set<String> seen(Context c) {
        return new HashSet<>(p(c).getStringSet("seen", new HashSet<String>()));
    }
    public static void addSeen(Context c, String pkg) {
        Set<String> s = seen(c);
        if (s.add(pkg)) p(c).edit().putStringSet("seen", s).apply();
    }

    public static String prefix(Context c) {
        return p(c).getString("prefix", "Pembayaran QRIS diterima, sebesar");
    }
    public static void setPrefix(Context c, String v) { p(c).edit().putString("prefix", v).apply(); }

    public static String shopName(Context c) { return p(c).getString("shop", ""); }
    public static void setShopName(Context c, String v) { p(c).edit().putString("shop", v).apply(); }

    public static boolean maxVolume(Context c) { return p(c).getBoolean("max_volume", true); }
    public static void setMaxVolume(Context c, boolean v) { p(c).edit().putBoolean("max_volume", v).apply(); }

    public static boolean beep(Context c) { return p(c).getBoolean("beep", true); }
    public static void setBeep(Context c, boolean v) { p(c).edit().putBoolean("beep", v).apply(); }

    /** Kirim info pembayaran ke HP kedua (lewat ntfy.sh). */
    public static boolean relayOn(Context c) { return p(c).getBoolean("relay_on", false); }
    public static void setRelayOn(Context c, boolean v) { p(c).edit().putBoolean("relay_on", v).apply(); }

    /** Nama topik ntfy; dibuat acak sekali saja lalu disimpan. */
    public static String relayTopic(Context c) {
        String t = p(c).getString("relay_topic", null);
        if (t == null) {
            t = Relay.randomTopic();
            p(c).edit().putString("relay_topic", t).apply();
        }
        return t;
    }
    public static void setRelayTopic(Context c, String v) { p(c).edit().putString("relay_topic", v.trim()).apply(); }

    /** Simpan riwayat: baris "waktu|nominal|paket", terbaru di atas, maksimal 200 baris. */
    public static synchronized void addHistory(Context c, long amount, String pkg) {
        String old = p(c).getString("history", "");
        StringBuilder sb = new StringBuilder();
        sb.append(System.currentTimeMillis()).append('|').append(amount).append('|').append(pkg);
        if (!old.isEmpty()) {
            String[] lines = old.split("\n");
            for (int i = 0; i < lines.length && i < 199; i++) sb.append('\n').append(lines[i]);
        }
        p(c).edit().putString("history", sb.toString()).apply();
    }

    public static List<String[]> history(Context c) {
        List<String[]> out = new ArrayList<>();
        String h = p(c).getString("history", "");
        if (h.isEmpty()) return out;
        for (String line : h.split("\n")) {
            String[] parts = line.split("\\|", 3);
            if (parts.length == 3) out.add(parts);
        }
        return out;
    }

    /** Catatan diagnosa: 30 kejadian terakhir (dibaca lewat kabel/adb untuk mencari masalah). */
    public static synchronized void addDebug(Context c, String msg) {
        String old = p(c).getString("debug", "");
        StringBuilder sb = new StringBuilder();
        sb.append(new java.text.SimpleDateFormat("HH:mm:ss", java.util.Locale.ROOT).format(new java.util.Date()))
                .append(' ').append(msg.replace('\n', ' '));
        if (!old.isEmpty()) {
            String[] lines = old.split("\n");
            for (int i = 0; i < lines.length && i < 29; i++) sb.append('\n').append(lines[i]);
        }
        p(c).edit().putString("debug", sb.toString()).apply();
    }

    public static void clearHistory(Context c) { p(c).edit().remove("history").apply(); }
}
