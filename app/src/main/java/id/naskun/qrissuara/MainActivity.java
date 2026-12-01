package id.naskun.qrissuara;

import android.app.Activity;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.content.pm.ApplicationInfo;
import android.content.pm.PackageManager;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.provider.Settings;
import android.service.notification.NotificationListenerService;
import android.text.Editable;
import android.text.InputType;
import android.text.TextWatcher;
import android.view.Gravity;
import android.view.View;
import android.widget.Button;
import android.widget.CheckBox;
import android.widget.CompoundButton;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

import java.io.File;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.io.OutputStream;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.Collections;
import java.util.Date;
import java.util.List;
import java.util.Locale;

public class MainActivity extends Activity {
    private static final int REQ_PICK = 11;
    private static final int GREEN = Color.rgb(22, 163, 74);

    private final Handler main = new Handler(Looper.getMainLooper());
    private LinearLayout root;
    private TextView accessStatus, voiceStatus, todayTotal;
    private Button accessBtn;
    private ImageView qrisImg;
    private TextView qrisEmpty;
    private LinearLayout appsBox, historyBox;

    private final PaymentListener.Callback cb = new PaymentListener.Callback() {
        @Override public void onPayment(long amount, String pkg) {
            main.post(new Runnable() { @Override public void run() { refresh(); } });
        }
    };

    @Override
    protected void onCreate(Bundle b) {
        super.onCreate(b);
        Speaker.get(this);
        ScrollView sv = new ScrollView(this);
        sv.setBackgroundColor(Color.rgb(243, 244, 246));
        root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        int pad = dp(16);
        root.setPadding(pad, pad, pad, dp(40));
        sv.addView(root);
        build();
        setContentView(sv);
    }

    // ---------- Tampilan ----------

    private void build() {
        TextView h = text("QRIS Suara", 26, true);
        h.setTextColor(GREEN);
        root.addView(h);
        root.addView(text("Bacakan otomatis setiap pembayaran QRIS yang masuk.", 14, false));

        // 1. Akses notifikasi
        LinearLayout c1 = card("1. Izin baca notifikasi");
        accessStatus = text("", 15, true);
        c1.addView(accessStatus);
        accessBtn = button("Buka Pengaturan Izin", new View.OnClickListener() {
            @Override public void onClick(View v) { openNotificationAccess(); }
        });
        c1.addView(accessBtn);
        c1.addView(small("Cari \"QRIS Suara\" lalu aktifkan. Kalau tombolnya abu-abu / muncul tulisan "
                + "\"Setelan dibatasi\": buka Info Aplikasi QRIS Suara → titik tiga (⋮) di pojok kanan atas → "
                + "\"Izinkan setelan terbatas\", lalu ulangi."));
        c1.addView(button("Matikan Penghemat Baterai untuk aplikasi ini", new View.OnClickListener() {
            @Override public void onClick(View v) { openBatterySettings(); }
        }));
        c1.addView(small("Supaya suara tetap jalan walau HP lama tidak disentuh."));

        // 2. Gambar QRIS
        LinearLayout c2 = card("2. Gambar QRIS kamu");
        qrisImg = new ImageView(this);
        qrisImg.setAdjustViewBounds(true);
        qrisImg.setMaxHeight(dp(360));
        qrisImg.setScaleType(ImageView.ScaleType.FIT_CENTER);
        c2.addView(qrisImg, new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT));
        qrisEmpty = small("Belum ada gambar. Pilih foto/screenshot QRIS dari galeri.");
        c2.addView(qrisEmpty);
        c2.addView(button("Pilih Gambar QRIS dari Galeri", new View.OnClickListener() {
            @Override public void onClick(View v) { pickImage(); }
        }));
        c2.addView(small("Nama toko (tampil di layar kasir):"));
        c2.addView(edit(Store.shopName(this), "contoh: Warung Nasi Kuning", false, new Saver() {
            @Override public void save(String s) { Store.setShopName(MainActivity.this, s); }
        }));
        Button display = button("Buka Layar Kasir (QRIS Layar Penuh)", new View.OnClickListener() {
            @Override public void onClick(View v) {
                startActivity(new Intent(MainActivity.this, DisplayActivity.class));
            }
        });
        tint(display, GREEN);
        c2.addView(display);

        // 3. Suara
        LinearLayout c3 = card("3. Suara");
        voiceStatus = small("");
        c3.addView(voiceStatus);
        c3.addView(small("Kalimat pembuka (nominal otomatis ditambahkan di belakang):"));
        c3.addView(edit(Store.prefix(this), "Pembayaran QRIS diterima, sebesar", false, new Saver() {
            @Override public void save(String s) { Store.setPrefix(MainActivity.this, s); }
        }));
        c3.addView(check("Bunyi \"ting\" sebelum suara", Store.beep(this), new CompoundButton.OnCheckedChangeListener() {
            @Override public void onCheckedChanged(CompoundButton b, boolean on) { Store.setBeep(MainActivity.this, on); }
        }));
        c3.addView(check("Naikkan volume ke maksimal otomatis", Store.maxVolume(this), new CompoundButton.OnCheckedChangeListener() {
            @Override public void onCheckedChanged(CompoundButton b, boolean on) { Store.setMaxVolume(MainActivity.this, on); }
        }));
        final EditText testAmount = edit("25000", "nominal tes", true, null);
        c3.addView(testAmount);
        c3.addView(button("🔊 Tes Suara", new View.OnClickListener() {
            @Override public void onClick(View v) {
                long a = 25000;
                try { a = Long.parseLong(testAmount.getText().toString().trim()); } catch (Exception ignored) { }
                Speaker.get(MainActivity.this).announce(a);
            }
        }));
        c3.addView(button("Pengaturan Suara Google (Text-to-Speech)", new View.OnClickListener() {
            @Override public void onClick(View v) {
                try { startActivity(new Intent("com.android.settings.TTS_SETTINGS")); }
                catch (Exception e) { startActivity(new Intent(Settings.ACTION_SETTINGS)); }
            }
        }));

        // 4. Sumber notifikasi
        LinearLayout c4 = card("4. Aplikasi pembayaran yang didengarkan");
        c4.addView(check("Semua aplikasi pembayaran (otomatis)", Store.allApps(this), new CompoundButton.OnCheckedChangeListener() {
            @Override public void onCheckedChanged(CompoundButton b, boolean on) {
                Store.setAllApps(MainActivity.this, on);
                refreshApps();
            }
        }));
        appsBox = new LinearLayout(this);
        appsBox.setOrientation(LinearLayout.VERTICAL);
        c4.addView(appsBox);

        // 5. HP kedua
        LinearLayout c6 = card("5. Suara juga di HP kedua");
        c6.addView(small("Untuk HP yang TIDAK login aplikasi bank (mis. Vivo). HP utama (yang login bank) "
                + "mengirim info pembayaran lewat internet ke HP kedua."));
        c6.addView(check("HP ini HP UTAMA: kirim setiap pembayaran ke HP kedua", Store.relayOn(this),
                new CompoundButton.OnCheckedChangeListener() {
                    @Override public void onCheckedChanged(CompoundButton b, boolean on) { Store.setRelayOn(MainActivity.this, on); }
                }));
        c6.addView(small("Nama topik (rahasia, samakan di HP kedua):"));
        final EditText topic = edit(Store.relayTopic(this), "qris-xxxxxxxxxxxx", false, new Saver() {
            @Override public void save(String s) { Store.setRelayTopic(MainActivity.this, s); }
        });
        c6.addView(topic);
        c6.addView(button("Salin Nama Topik", new View.OnClickListener() {
            @Override public void onClick(View v) {
                android.content.ClipboardManager cm =
                        (android.content.ClipboardManager) getSystemService(Context.CLIPBOARD_SERVICE);
                cm.setPrimaryClip(android.content.ClipData.newPlainText("topik", Store.relayTopic(MainActivity.this)));
                Toast.makeText(MainActivity.this, "Nama topik disalin", Toast.LENGTH_SHORT).show();
            }
        }));
        c6.addView(button("📤 Tes Kirim ke HP Kedua (Rp1.000)", new View.OnClickListener() {
            @Override public void onClick(View v) {
                Toast.makeText(MainActivity.this, "Mengirim…", Toast.LENGTH_SHORT).show();
                Relay.send(MainActivity.this, 1000, new Relay.Result() {
                    @Override public void done(final boolean ok, final String info) {
                        main.post(new Runnable() { @Override public void run() {
                            Toast.makeText(MainActivity.this, (ok ? "✅ " : "❌ ") + info, Toast.LENGTH_LONG).show();
                        } });
                    }
                });
            }
        }));
        c6.addView(small("Cara pasang di HP kedua:\n"
                + "1) Instal aplikasi \"ntfy\" dari Play Store → tekan + → isi nama topik yang sama → Subscribe.\n"
                + "2) Instal QRIS Suara juga di HP kedua, beri izin baca notifikasi (centang di atas JANGAN dinyalakan di HP kedua).\n"
                + "3) Di HP kedua, matikan penghemat baterai untuk ntfy dan QRIS Suara."));

        // 5. Riwayat
        LinearLayout c5 = card("Riwayat pembayaran");
        todayTotal = text("", 17, true);
        todayTotal.setTextColor(GREEN);
        c5.addView(todayTotal);
        historyBox = new LinearLayout(this);
        historyBox.setOrientation(LinearLayout.VERTICAL);
        c5.addView(historyBox);
        c5.addView(button("Hapus Riwayat", new View.OnClickListener() {
            @Override public void onClick(View v) {
                Store.clearHistory(MainActivity.this);
                refresh();
            }
        }));
    }

    @Override
    protected void onResume() {
        super.onResume();
        PaymentListener.callback = cb;
        if (hasNotificationAccess() && Build.VERSION.SDK_INT >= 24) {
            try {
                NotificationListenerService.requestRebind(new ComponentName(this, PaymentListener.class));
            } catch (Exception ignored) { }
        }
        refresh();
        // status suara Indonesia baru siap setelah mesin TTS selesai dimuat
        main.postDelayed(new Runnable() { @Override public void run() { refreshVoice(); } }, 1500);
    }

    @Override
    protected void onPause() {
        super.onPause();
        if (PaymentListener.callback == cb) PaymentListener.callback = null;
    }

    private void refresh() {
        boolean ok = hasNotificationAccess();
        accessStatus.setText(ok ? "✅ Aktif — aplikasi siap mendengarkan pembayaran"
                : "❌ Belum aktif — suara tidak akan bunyi");
        accessStatus.setTextColor(ok ? GREEN : Color.rgb(220, 38, 38));
        accessBtn.setText(ok ? "Pengaturan Izin" : "Izinkan Baca Notifikasi");
        if (!ok) tint(accessBtn, Color.rgb(220, 38, 38)); else tint(accessBtn, Color.DKGRAY);

        boolean hasImg = loadQris(this, qrisImg);
        qrisEmpty.setVisibility(hasImg ? View.GONE : View.VISIBLE);

        refreshVoice();
        refreshApps();
        refreshHistory();
    }

    private void refreshVoice() {
        Speaker sp = Speaker.get(this);
        Boolean id = sp.isIndonesianAvailable();
        if (sp.isFailed()) voiceStatus.setText("❌ Mesin suara gagal dimuat. Pastikan aplikasi \"Speech Services by Google\" "
                    + "terpasang & aktif (cek di Play Store), lalu pilih sebagai mesin di \"Pengaturan Suara Google\".");
        else if (id == null) voiceStatus.setText("Menyiapkan mesin suara…");
        else if (id) voiceStatus.setText("✅ Suara bahasa Indonesia tersedia");
        else voiceStatus.setText("⚠️ Suara bahasa Indonesia belum terpasang. Buka \"Pengaturan Suara Google\" di bawah, "
                    + "pilih mesin Google, lalu unduh data suara Bahasa Indonesia.");
    }

    private void refreshApps() {
        appsBox.removeAllViews();
        if (Store.allApps(this)) {
            appsBox.addView(small("Semua notifikasi uang masuk berisi \"Rp\" akan dibacakan, kecuali dari "
                    + "aplikasi chat (WhatsApp, Telegram, dll). Matikan centang di atas kalau mau pilih aplikasi sendiri."));
            return;
        }
        List<String> seen = new ArrayList<>(Store.seen(this));
        Collections.sort(seen);
        if (seen.isEmpty()) {
            appsBox.addView(small("Belum ada aplikasi terdeteksi. Aplikasi akan muncul di sini setelah ada "
                    + "notifikasi berisi \"Rp\" (minta teman bayar Rp1 lewat QRIS untuk memancingnya)."));
            return;
        }
        appsBox.addView(small("Centang aplikasi pembayaran kamu:"));
        java.util.Set<String> selected = Store.selected(this);
        for (final String pkg : seen) {
            appsBox.addView(check(appLabel(this, pkg) + "\n" + pkg, selected.contains(pkg),
                    new CompoundButton.OnCheckedChangeListener() {
                        @Override public void onCheckedChanged(CompoundButton b, boolean on) {
                            Store.setSelected(MainActivity.this, pkg, on);
                        }
                    }));
        }
    }

    private void refreshHistory() {
        historyBox.removeAllViews();
        List<String[]> hist = Store.history(this);
        Calendar c = Calendar.getInstance();
        c.set(Calendar.HOUR_OF_DAY, 0); c.set(Calendar.MINUTE, 0); c.set(Calendar.SECOND, 0); c.set(Calendar.MILLISECOND, 0);
        long startToday = c.getTimeInMillis();
        long total = 0; int count = 0;
        SimpleDateFormat fmt = new SimpleDateFormat("dd/MM HH:mm", new Locale("id", "ID"));
        int shown = 0;
        for (String[] h : hist) {
            long t, amt;
            try { t = Long.parseLong(h[0]); amt = Long.parseLong(h[1]); } catch (Exception e) { continue; }
            if (t >= startToday) { total += amt; count++; }
            if (shown < 30) {
                historyBox.addView(small(fmt.format(new Date(t)) + "  ·  " + AmountParser.formatRupiah(amt)
                        + "  ·  " + appLabel(this, h[2])));
                shown++;
            }
        }
        todayTotal.setText("Hari ini: " + AmountParser.formatRupiah(total) + " (" + count + " transaksi)");
        if (hist.isEmpty()) historyBox.addView(small("Belum ada pembayaran tercatat."));
    }

    // ---------- Aksi ----------

    private boolean hasNotificationAccess() {
        String flat = Settings.Secure.getString(getContentResolver(), "enabled_notification_listeners");
        return flat != null && flat.contains(new ComponentName(this, PaymentListener.class).flattenToString());
    }

    private void openNotificationAccess() {
        try {
            startActivity(new Intent("android.settings.ACTION_NOTIFICATION_LISTENER_SETTINGS"));
        } catch (Exception e) {
            startActivity(new Intent(Settings.ACTION_SETTINGS));
        }
    }

    private void openBatterySettings() {
        try {
            startActivity(new Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS));
        } catch (Exception e) {
            Intent i = new Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.parse("package:" + getPackageName()));
            startActivity(i);
        }
        Toast.makeText(this, "Cari QRIS Suara → pilih \"Jangan optimalkan\" / \"Tidak dibatasi\"", Toast.LENGTH_LONG).show();
    }

    private void pickImage() {
        Intent i = new Intent(Intent.ACTION_OPEN_DOCUMENT);
        i.addCategory(Intent.CATEGORY_OPENABLE);
        i.setType("image/*");
        try {
            startActivityForResult(i, REQ_PICK);
        } catch (Exception e) {
            Intent g = new Intent(Intent.ACTION_GET_CONTENT);
            g.setType("image/*");
            startActivityForResult(g, REQ_PICK);
        }
    }

    @Override
    protected void onActivityResult(int req, int res, Intent data) {
        super.onActivityResult(req, res, data);
        if (req != REQ_PICK || res != RESULT_OK || data == null || data.getData() == null) return;
        try {
            InputStream in = getContentResolver().openInputStream(data.getData());
            OutputStream out = new FileOutputStream(Store.qrisFile(this));
            byte[] buf = new byte[8192];
            int n;
            while ((n = in.read(buf)) > 0) out.write(buf, 0, n);
            in.close();
            out.close();
            Toast.makeText(this, "Gambar QRIS tersimpan", Toast.LENGTH_SHORT).show();
        } catch (Exception e) {
            Toast.makeText(this, "Gagal menyimpan gambar: " + e.getMessage(), Toast.LENGTH_LONG).show();
        }
        refresh();
    }

    // ---------- Bantuan ----------

    /** Tampilkan gambar QRIS tersimpan. @return true kalau ada gambar. */
    static boolean loadQris(Context c, ImageView iv) {
        File f = Store.qrisFile(c);
        if (!f.exists()) { iv.setImageDrawable(null); return false; }
        BitmapFactory.Options o = new BitmapFactory.Options();
        o.inJustDecodeBounds = true;
        BitmapFactory.decodeFile(f.getAbsolutePath(), o);
        int sample = 1;
        while (o.outWidth / (sample * 2) >= 1200 || o.outHeight / (sample * 2) >= 1600) sample *= 2;
        o = new BitmapFactory.Options();
        o.inSampleSize = sample;
        Bitmap bm = BitmapFactory.decodeFile(f.getAbsolutePath(), o);
        iv.setImageBitmap(bm);
        return bm != null;
    }

    static String appLabel(Context c, String pkg) {
        try {
            PackageManager pm = c.getPackageManager();
            ApplicationInfo ai = pm.getApplicationInfo(pkg, 0);
            return pm.getApplicationLabel(ai).toString();
        } catch (Exception e) {
            return pkg;
        }
    }

    private interface Saver { void save(String s); }

    private LinearLayout card(String title) {
        LinearLayout c = new LinearLayout(this);
        c.setOrientation(LinearLayout.VERTICAL);
        int p = dp(14);
        c.setPadding(p, p, p, p);
        GradientDrawable bg = new GradientDrawable();
        bg.setColor(Color.WHITE);
        bg.setCornerRadius(dp(14));
        c.setBackground(bg);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        lp.topMargin = dp(14);
        root.addView(c, lp);
        c.addView(text(title, 18, true));
        return c;
    }

    private TextView text(String s, int sp, boolean bold) {
        TextView t = new TextView(this);
        t.setText(s);
        t.setTextSize(sp);
        t.setTextColor(Color.rgb(17, 24, 39));
        if (bold) t.setTypeface(Typeface.DEFAULT_BOLD);
        t.setPadding(0, dp(4), 0, dp(4));
        return t;
    }

    private TextView small(String s) {
        TextView t = text(s, 13, false);
        t.setTextColor(Color.rgb(75, 85, 99));
        return t;
    }

    private Button button(String label, View.OnClickListener l) {
        Button b = new Button(this);
        b.setText(label);
        b.setAllCaps(false);
        b.setOnClickListener(l);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        lp.topMargin = dp(6);
        b.setLayoutParams(lp);
        return b;
    }

    private void tint(Button b, int color) {
        GradientDrawable bg = new GradientDrawable();
        bg.setColor(color);
        bg.setCornerRadius(dp(10));
        b.setBackground(bg);
        b.setTextColor(Color.WHITE);
        b.setPadding(dp(12), dp(12), dp(12), dp(12));
    }

    private CheckBox check(String label, boolean on, CompoundButton.OnCheckedChangeListener l) {
        CheckBox cb = new CheckBox(this);
        cb.setText(label);
        cb.setTextSize(14);
        cb.setChecked(on);
        cb.setOnCheckedChangeListener(l);
        return cb;
    }

    private EditText edit(String value, String hint, boolean number, final Saver saver) {
        EditText e = new EditText(this);
        e.setText(value);
        e.setHint(hint);
        e.setSingleLine(true);
        e.setGravity(Gravity.START);
        if (number) e.setInputType(InputType.TYPE_CLASS_NUMBER);
        if (saver != null) {
            e.addTextChangedListener(new TextWatcher() {
                @Override public void beforeTextChanged(CharSequence s, int a, int b, int c) { }
                @Override public void onTextChanged(CharSequence s, int a, int b, int c) { }
                @Override public void afterTextChanged(Editable s) { saver.save(s.toString()); }
            });
        }
        return e;
    }

    private int dp(int v) {
        return Math.round(v * getResources().getDisplayMetrics().density);
    }
}
