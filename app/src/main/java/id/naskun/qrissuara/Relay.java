package id.naskun.qrissuara;

import android.content.Context;

import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;

/**
 * Meneruskan info pembayaran ke HP kedua lewat ntfy.sh (gratis, tanpa akun).
 * HP kedua cukup memasang aplikasi "ntfy" dari Play Store, berlangganan topik yang sama,
 * lalu QRIS Suara di HP kedua membacakan notifikasi ntfy itu seperti notifikasi bank biasa.
 */
public final class Relay {
    /** Paket aplikasi ntfy: notifikasinya tidak boleh diteruskan lagi (supaya tidak berputar-putar). */
    public static final String NTFY_PKG = "io.heckel.ntfy";

    private Relay() {}

    public interface Result { void done(boolean ok, String info); }

    /** Kirim di latar belakang. Pesan berisi kata "diterima" + "Rp", jadi terbaca oleh QRIS Suara di HP kedua. */
    public static void send(Context c, long amount, final Result result) {
        final String topic = Store.relayTopic(c).trim();
        if (topic.isEmpty()) {
            if (result != null) result.done(false, "Nama topik masih kosong");
            return;
        }
        if (!topic.matches("[A-Za-z0-9_-]{1,64}")) {
            if (result != null) result.done(false, "Nama topik hanya boleh huruf, angka, - dan _");
            return;
        }
        final String shop = Store.shopName(c).trim();
        final String body = "Pembayaran QRIS diterima " + AmountParser.formatRupiah(amount);
        new Thread(new Runnable() {
            @Override public void run() {
                boolean ok = false;
                String info;
                // Coba sampai 3 kali kalau sinyal sedang jelek.
                for (int i = 0; i < 3 && !ok; i++) {
                    try {
                        ok = post(topic, shop, body);
                    } catch (Exception e) {
                        ok = false;
                    }
                    if (!ok) try { Thread.sleep(3000); } catch (InterruptedException ignored) { }
                }
                info = ok ? "Terkirim ke topik " + topic : "Gagal mengirim (cek internet HP ini)";
                if (result != null) result.done(ok, info);
            }
        }).start();
    }

    private static boolean post(String topic, String shop, String body) throws Exception {
        URL url = new URL("https://ntfy.sh/" + topic);
        HttpURLConnection con = (HttpURLConnection) url.openConnection();
        try {
            con.setConnectTimeout(10000);
            con.setReadTimeout(10000);
            con.setDoOutput(true);
            con.setRequestMethod("POST");
            con.setRequestProperty("Content-Type", "text/plain; charset=utf-8");
            con.setRequestProperty("Title", shop.isEmpty() ? "QRIS" : asciiOnly(shop) + " - QRIS");
            con.setRequestProperty("Priority", "high");
            con.setRequestProperty("Tags", "moneybag");
            OutputStream out = con.getOutputStream();
            out.write(body.getBytes("UTF-8"));
            out.close();
            int code = con.getResponseCode();
            return code >= 200 && code < 300;
        } finally {
            con.disconnect();
        }
    }

    /** Header HTTP hanya aman untuk huruf ASCII biasa. */
    private static String asciiOnly(String s) {
        StringBuilder sb = new StringBuilder();
        for (char ch : s.toCharArray()) if (ch >= 32 && ch < 127) sb.append(ch);
        return sb.toString().trim();
    }

    /** Nama topik acak supaya orang lain tidak bisa menebak dan ikut membaca. */
    public static String randomTopic() {
        String chars = "abcdefghjkmnpqrstuvwxyz23456789";
        java.security.SecureRandom r = new java.security.SecureRandom();
        StringBuilder sb = new StringBuilder("qris-");
        for (int i = 0; i < 12; i++) sb.append(chars.charAt(r.nextInt(chars.length())));
        return sb.toString();
    }
}
