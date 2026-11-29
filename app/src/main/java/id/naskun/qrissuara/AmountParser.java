package id.naskun.qrissuara;

import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** Membaca isi notifikasi: apakah ini uang masuk, dan berapa nominalnya. */
public final class AmountParser {

    private static final Pattern RP = Pattern.compile(
            "(?i)(?:rp|idr)\\s*\\.?\\s*([0-9]{1,3}(?:[.,][0-9]{3})+|[0-9]+)(?:[.,]([0-9]{1,2}))?(?![0-9])");

    private static final Pattern OUTGOING = Pattern.compile("(?:rp|idr)\\s*\\.?\\s*[0-9][0-9.,]*\\s+(?:ke|kepada|untuk)\\s");

    /** Kata yang menandakan uang MASUK. */
    private static final String[] INCOMING = {
            "diterima", "menerima", "terima", "masuk", "berhasil", "sukses", "received",
            "pembayaran", "transaksi dari", "telah membayar", "sudah membayar", "qris", "kredit", "credit"
    };

    /** Kata yang menandakan BUKAN pembayaran masuk (promo, uang keluar, OTP, dll). */
    private static final String[] EXCLUDE = {
            "promo", "voucher", "diskon", "cashback", "dikirim ke", "transfer ke", "kirim uang ke",
            "top up", "topup", "isi saldo", "tagihan", "otp", "kode verifikasi", "debit", "penarikan",
            "tarik tunai", "gagal", "dibatalkan", "refund", "pengembalian",
            "pembayaran ke", "bayar ke", "kamu membayar", "anda membayar", "pembelian"
    };

    /** Kata di depan angka yang berarti angka itu BUKAN nominal pembayaran. */
    private static final String[] SKIP_BEFORE = {"saldo", "sisa", "biaya", "fee", "admin", "mdr", "total hari"};

    private AmountParser() {}

    /** Nama pengirim chat yang dianggap bank resmi (bukan pelanggan biasa). */
    public static boolean isBankSender(String title) {
        if (title == null) return false;
        String t = title.toLowerCase(Locale.ROOT);
        return t.contains("bank") || t.contains("bca")
                || t.contains("mandiri") || t.contains("qris");
    }

    public static boolean isIncoming(String text) {
        if (text == null) return false;
        String s = text.toLowerCase(Locale.ROOT);
        for (String e : EXCLUDE) if (s.contains(e)) return false;
        if (OUTGOING.matcher(s).find()) return false; // "Rp 20.000 ke Toko X" = uang keluar
        for (String k : INCOMING) if (s.contains(k)) return true;
        return false;
    }

    /** @return nominal dalam rupiah (tanpa sen), atau -1 kalau tidak ketemu. */
    public static long parse(String text) {
        if (text == null) return -1;
        Matcher m = RP.matcher(text);
        String lower = text.toLowerCase(Locale.ROOT);
        long first = -1;
        while (m.find()) {
            long v = toLong(m.group(1));
            if (v <= 0) continue;
            if (first < 0) first = v;
            int from = Math.max(0, m.start() - 25);
            String before = lower.substring(from, m.start());
            boolean skip = false;
            for (String w : SKIP_BEFORE) if (before.contains(w)) { skip = true; break; }
            if (!skip) return v;
        }
        return first;
    }

    private static long toLong(String digits) {
        try {
            return Long.parseLong(digits.replace(".", "").replace(",", ""));
        } catch (NumberFormatException e) {
            return -1;
        }
    }

    public static String formatRupiah(long amount) {
        return "Rp " + String.format(Locale.US, "%,d", amount).replace(',', '.');
    }
}
