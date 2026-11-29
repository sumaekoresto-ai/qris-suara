package id.naskun.qrissuara;

/** Mengubah angka menjadi kata-kata bahasa Indonesia. Contoh: 25500 -> "dua puluh lima ribu lima ratus". */
public final class Terbilang {
    private static final String[] S = {"", "satu", "dua", "tiga", "empat", "lima",
            "enam", "tujuh", "delapan", "sembilan", "sepuluh", "sebelas"};

    private Terbilang() {}

    public static String of(long n) {
        if (n == 0) return "nol";
        if (n < 0) return "minus " + of(-n);
        return t(n).trim();
    }

    private static String sp(String s) {
        return s.isEmpty() ? "" : " " + s;
    }

    private static String t(long n) {
        if (n < 12) return S[(int) n];
        if (n < 20) return t(n - 10) + " belas";
        if (n < 100) return t(n / 10) + " puluh" + sp(t(n % 10));
        if (n < 200) return "seratus" + sp(t(n - 100));
        if (n < 1000) return t(n / 100) + " ratus" + sp(t(n % 100));
        if (n < 2000) return "seribu" + sp(t(n - 1000));
        if (n < 1_000_000L) return t(n / 1000) + " ribu" + sp(t(n % 1000));
        if (n < 1_000_000_000L) return t(n / 1_000_000L) + " juta" + sp(t(n % 1_000_000L));
        if (n < 1_000_000_000_000L) return t(n / 1_000_000_000L) + " miliar" + sp(t(n % 1_000_000_000L));
        return t(n / 1_000_000_000_000L) + " triliun" + sp(t(n % 1_000_000_000_000L));
    }
}
