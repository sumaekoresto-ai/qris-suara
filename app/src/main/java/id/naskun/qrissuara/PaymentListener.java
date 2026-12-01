package id.naskun.qrissuara;

import android.app.Notification;
import android.os.Bundle;
import android.os.SystemClock;
import android.service.notification.NotificationListenerService;
import android.service.notification.StatusBarNotification;

import java.util.Arrays;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.Map;
import java.util.Set;

/**
 * Mendengarkan notifikasi dari aplikasi pembayaran (DANA, GoPay/GoBiz, ShopeePay, aplikasi bank, dll).
 * Kalau ada notifikasi uang masuk berisi "Rp...", nominalnya dibacakan dengan suara.
 */
public class PaymentListener extends NotificationListenerService {

    public interface Callback { void onPayment(long amount, String pkg); }

    public static volatile Callback callback;

    /** Aplikasi chat/sosmed: hanya pesan dari pengirim bank (mis. "Bank Mega" di WhatsApp) yang dibacakan. */
    private static final Set<String> CHAT_APPS = new HashSet<>(Arrays.asList(
            "com.whatsapp", "com.whatsapp.w4b", "org.telegram.messenger", "com.instagram.android",
            "com.facebook.orca", "com.facebook.katana", "com.facebook.lite", "com.google.android.gm",
            "com.zhiliaoapp.musically", "com.ss.android.ugc.trill", "jp.naver.line.android",
            "com.twitter.android", "com.discord", "com.google.android.youtube"));

    private final Map<String, Long> recent = new HashMap<>();

    @Override
    public void onListenerConnected() {
        Speaker.get(this); // siapkan mesin suara lebih awal
    }

    @Override
    public void onNotificationPosted(StatusBarNotification sbn) {
        try {
            String r = handle(sbn);
            if (r != null) Store.addDebug(this, r);
        } catch (Throwable t) {
            Store.addDebug(this, "ERROR " + sbn.getPackageName() + ": " + t);
        }
    }

    /** @return catatan diagnosa (null = abaikan tanpa catatan). */
    private String handle(StatusBarNotification sbn) {
        String pkg = sbn.getPackageName();
        if (pkg == null || pkg.equals(getPackageName())) return null;
        Notification n = sbn.getNotification();
        if (n == null) return null;
        if ((n.flags & Notification.FLAG_GROUP_SUMMARY) != 0) return null;

        boolean chat = CHAT_APPS.contains(pkg);
        String text;
        if (chat) {
            // Bank seperti Bank Mega mengirim info uang masuk lewat WhatsApp.
            // Chat hanya dibaca kalau pengirimnya bank, dan hanya PESAN TERBARU
            // (bukan seluruh tumpukan pesan, supaya nominal lama tidak ikut terbaca).
            Bundle ex = n.extras;
            if (ex == null) return pkg + ": extras kosong";
            String title = str(ex.getCharSequence(Notification.EXTRA_TITLE))
                    + " " + str(ex.getCharSequence(Notification.EXTRA_CONVERSATION_TITLE));
            if (!AmountParser.isBankSender(title)) return pkg + ": chat bukan bank: " + cut(title);
            text = latestMessage(ex);
        } else {
            text = extractText(n);
        }
        String lower = text.toLowerCase();
        if (!lower.contains("rp") && !lower.contains("idr")) return chat ? pkg + ": tanpa Rp: " + cut(text) : null;

        Store.addSeen(this, pkg);

        if (!Store.allApps(this) && !Store.selected(this).contains(pkg)) return pkg + ": aplikasi tidak dicentang";

        if (!AmountParser.isIncoming(text)) return pkg + ": bukan uang masuk: " + cut(text);
        long amount = AmountParser.parse(text);
        if (amount <= 0) return pkg + ": nominal tidak terbaca: " + cut(text);

        // Notifikasi yang sama sering dikirim ulang (WhatsApp mengulang notifikasi chat
        // setiap ada pesan lain). Abaikan pesan identik: 30 menit untuk chat, 8 detik untuk lainnya.
        long now = SystemClock.elapsedRealtime();
        String key = pkg + "|" + text;
        Long last = recent.get(key);
        long window = chat ? 30 * 60000L : 8000L;
        if (last != null && now - last < window) return pkg + ": duplikat diabaikan";
        recent.put(key, now);
        cleanup(now);

        Store.addHistory(this, amount, pkg);
        Speaker.get(this).announce(amount);
        // Teruskan ke HP kedua. Notifikasi yang datang DARI ntfy tidak diteruskan lagi
        // (kalau dua HP sama-sama menyalakan "kirim", jangan sampai saling memantul).
        if (Store.relayOn(this) && !Relay.NTFY_PKG.equals(pkg)) {
            final android.content.Context app = getApplicationContext();
            Relay.send(app, amount, new Relay.Result() {
                @Override public void done(boolean ok, String info) { Store.addDebug(app, "relay: " + info); }
            });
        }
        Callback cb = callback;
        if (cb != null) cb.onPayment(amount, pkg);
        return pkg + ": DIBACAKAN " + amount + " | " + cut(text);
    }

    private static String cut(String t) {
        t = t.replace('\n', ' ');
        return t.length() > 120 ? t.substring(0, 120) : t;
    }

    /** Pesan paling baru dari notifikasi chat (WhatsApp memakai MessagingStyle). */
    private static String latestMessage(Bundle ex) {
        try {
            android.os.Parcelable[] msgs = ex.getParcelableArray(Notification.EXTRA_MESSAGES);
            if (msgs != null && msgs.length > 0) {
                Object lastMsg = msgs[msgs.length - 1];
                if (lastMsg instanceof Bundle) {
                    CharSequence t = ((Bundle) lastMsg).getCharSequence("text");
                    if (t != null && t.length() > 0) return t.toString();
                }
            }
        } catch (Exception ignored) { }
        return str(ex.getCharSequence(Notification.EXTRA_TEXT));
    }

    private static String str(CharSequence cs) {
        return cs == null ? "" : cs.toString();
    }

    private void cleanup(long now) {
        Iterator<Map.Entry<String, Long>> it = recent.entrySet().iterator();
        while (it.hasNext()) if (now - it.next().getValue() > 31 * 60000L) it.remove();
    }

    private static String extractText(Notification n) {
        StringBuilder sb = new StringBuilder();
        Bundle ex = n.extras;
        if (ex != null) {
            append(sb, ex.getCharSequence(Notification.EXTRA_TITLE));
            append(sb, ex.getCharSequence(Notification.EXTRA_TEXT));
            append(sb, ex.getCharSequence(Notification.EXTRA_BIG_TEXT));
            append(sb, ex.getCharSequence(Notification.EXTRA_SUB_TEXT));
            CharSequence[] lines = ex.getCharSequenceArray(Notification.EXTRA_TEXT_LINES);
            if (lines != null) for (CharSequence l : lines) append(sb, l);
        }
        append(sb, n.tickerText);
        return sb.toString();
    }

    private static void append(StringBuilder sb, CharSequence cs) {
        if (cs == null) return;
        String s = cs.toString().trim();
        if (s.isEmpty() || sb.indexOf(s) >= 0) return;
        if (sb.length() > 0) sb.append(" \n ");
        sb.append(s);
    }
}
