package id.naskun.qrissuara;

import android.app.Activity;
import android.graphics.Color;
import android.graphics.Typeface;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.view.Gravity;
import android.view.View;
import android.view.WindowManager;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

/** Layar kasir: QRIS tampil besar, layar tetap menyala, muncul tanda hijau saat pembayaran masuk. */
public class DisplayActivity extends Activity {
    private final Handler main = new Handler(Looper.getMainLooper());
    private TextView banner;
    private final Runnable hideBanner = new Runnable() {
        @Override public void run() { banner.setVisibility(View.GONE); }
    };
    private final PaymentListener.Callback cb = new PaymentListener.Callback() {
        @Override public void onPayment(final long amount, String pkg) {
            main.post(new Runnable() {
                @Override public void run() { showPaid(amount); }
            });
        }
    };

    @Override
    protected void onCreate(Bundle b) {
        super.onCreate(b);
        getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
        WindowManager.LayoutParams lp = getWindow().getAttributes();
        lp.screenBrightness = 1f;
        getWindow().setAttributes(lp);

        int pad = dp(20);
        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setGravity(Gravity.CENTER_HORIZONTAL);
        root.setBackgroundColor(Color.WHITE);
        root.setPadding(pad, pad * 2, pad, pad);

        String shop = Store.shopName(this);
        TextView title = new TextView(this);
        title.setText(shop.isEmpty() ? "Bayar pakai QRIS" : shop);
        title.setTextSize(28);
        title.setTypeface(Typeface.DEFAULT_BOLD);
        title.setTextColor(Color.BLACK);
        title.setGravity(Gravity.CENTER);
        root.addView(title);

        ImageView img = new ImageView(this);
        img.setAdjustViewBounds(true);
        img.setScaleType(ImageView.ScaleType.FIT_CENTER);
        LinearLayout.LayoutParams ilp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, 0, 1f);
        ilp.topMargin = dp(16);
        ilp.bottomMargin = dp(16);
        root.addView(img, ilp);
        MainActivity.loadQris(this, img);

        TextView hint = new TextView(this);
        hint.setText("Scan QRIS ini dengan e-wallet atau m-banking apa saja");
        hint.setTextSize(16);
        hint.setTextColor(Color.DKGRAY);
        hint.setGravity(Gravity.CENTER);
        root.addView(hint);

        banner = new TextView(this);
        banner.setTextSize(30);
        banner.setTypeface(Typeface.DEFAULT_BOLD);
        banner.setTextColor(Color.WHITE);
        banner.setBackgroundColor(Color.rgb(22, 163, 74));
        banner.setGravity(Gravity.CENTER);
        banner.setPadding(pad, pad, pad, pad);
        banner.setVisibility(View.GONE);
        LinearLayout.LayoutParams blp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        blp.topMargin = dp(16);
        root.addView(banner, blp);

        TextView exit = new TextView(this);
        exit.setText("Tekan tombol Kembali untuk keluar");
        exit.setTextSize(12);
        exit.setTextColor(Color.LTGRAY);
        exit.setGravity(Gravity.CENTER);
        exit.setPadding(0, dp(12), 0, 0);
        root.addView(exit);

        setContentView(root);
    }

    private void showPaid(long amount) {
        banner.setText("✓ Pembayaran diterima\n" + AmountParser.formatRupiah(amount));
        banner.setVisibility(View.VISIBLE);
        main.removeCallbacks(hideBanner);
        main.postDelayed(hideBanner, 8000);
    }

    @Override
    protected void onResume() {
        super.onResume();
        PaymentListener.callback = cb;
    }

    @Override
    protected void onPause() {
        super.onPause();
        if (PaymentListener.callback == cb) PaymentListener.callback = null;
    }

    private int dp(int v) {
        return Math.round(v * getResources().getDisplayMetrics().density);
    }
}
