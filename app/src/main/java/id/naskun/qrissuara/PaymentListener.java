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

    /** Aplikasi chat/sosmed diabaikan di mode "semua aplikasi", supaya chat "transfer Rp..." tidak ikut dibacakan. */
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
            handle(sbn);
        } catch (Exception ignored) { }
    }

    private void handle(StatusBarNotification sbn) {
        String pkg = sbn.getPackageName();
        if (pkg == null || pkg.equals(getPackageName())) return;
        Notification n = sbn.getNotification();
        if (n == null) return;
        if ((n.flags & Notification.FLAG_GROUP_SUMMARY) != 0) return;

        String text = extractText(n);
        String lower = text.toLowerCase();
        if (!lower.contains("rp") && !lower.contains("idr")) return;

        Store.addSeen(this, pkg);

        if (Store.allApps(this)) {
            if (CHAT_APPS.contains(pkg)) return;
        } else if (!Store.selected(this).contains(pkg)) {
            return;
        }

        if (!AmountParser.isIncoming(text)) return;
        long amount = AmountParser.parse(text);
        if (amount <= 0) return;

        // Beberapa aplikasi mengirim notifikasi yang sama 2x; abaikan teks identik dalam 8 detik.
        long now = SystemClock.elapsedRealtime();
        String key = pkg + "|" + text;
        Long last = recent.get(key);
        if (last != null && now - last < 8000) return;
        recent.put(key, now);
        cleanup(now);

        Store.addHistory(this, amount, pkg);
        Speaker.get(this).announce(amount);
        Callback cb = callback;
        if (cb != null) cb.onPayment(amount, pkg);
    }

    private void cleanup(long now) {
        Iterator<Map.Entry<String, Long>> it = recent.entrySet().iterator();
        while (it.hasNext()) if (now - it.next().getValue() > 60000) it.remove();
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
