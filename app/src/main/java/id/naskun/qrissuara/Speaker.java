package id.naskun.qrissuara;

import android.content.Context;
import android.media.AudioAttributes;
import android.media.AudioManager;
import android.media.ToneGenerator;
import android.os.Handler;
import android.os.Looper;
import android.speech.tts.TextToSpeech;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/** Mengucapkan "Pembayaran QRIS diterima, sebesar ... rupiah" dengan suara Google (Text-to-Speech). */
public final class Speaker implements TextToSpeech.OnInitListener {
    private static Speaker instance;

    private final Context ctx;
    private final Handler main = new Handler(Looper.getMainLooper());
    private final List<String> pending = new ArrayList<>();
    private TextToSpeech tts;
    private boolean ready;
    private boolean failed;
    private boolean indonesianOk;
    private int retries;

    public static synchronized Speaker get(Context c) {
        if (instance == null) instance = new Speaker(c.getApplicationContext());
        return instance;
    }

    private Speaker(Context c) {
        ctx = c;
        tts = new TextToSpeech(c, this);
    }

    @Override
    public void onInit(int status) {
        if (status != TextToSpeech.SUCCESS) {
            // Mesin suara gagal dimuat: coba lagi beberapa kali (misalnya mesin Google baru diperbarui).
            failed = true;
            if (retries < 3) {
                retries++;
                main.postDelayed(new Runnable() {
                    @Override public void run() { reinit(); }
                }, 3000);
            }
            return;
        }
        failed = false;
        int r = tts.setLanguage(new Locale("id", "ID"));
        indonesianOk = r != TextToSpeech.LANG_MISSING_DATA && r != TextToSpeech.LANG_NOT_SUPPORTED;
        tts.setAudioAttributes(new AudioAttributes.Builder()
                .setUsage(AudioAttributes.USAGE_MEDIA)
                .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
                .build());
        tts.setSpeechRate(0.95f);
        ready = true;
        List<String> todo = new ArrayList<>(pending);
        pending.clear();
        for (String s : todo) speakNow(s);
    }

    /** null = belum siap, true/false = suara Indonesia tersedia atau tidak. */
    public Boolean isIndonesianAvailable() {
        return ready ? indonesianOk : null;
    }

    /** true kalau mesin suara gagal dimuat (tidak ada mesin TTS / diblokir). */
    public boolean isFailed() {
        return failed && !ready;
    }

    /** Muat ulang mesin suara (dipanggil otomatis saat gagal, atau dari tombol Tes Suara). */
    public synchronized void reinit() {
        if (ready) return;
        try { if (tts != null) tts.shutdown(); } catch (Exception ignored) { }
        tts = new TextToSpeech(ctx, this);
    }

    public void announce(long amount) {
        String text = Store.prefix(ctx).trim() + " " + Terbilang.of(amount) + " rupiah";
        if (Store.maxVolume(ctx)) {
            try {
                AudioManager am = (AudioManager) ctx.getSystemService(Context.AUDIO_SERVICE);
                am.setStreamVolume(AudioManager.STREAM_MUSIC, am.getStreamMaxVolume(AudioManager.STREAM_MUSIC), 0);
            } catch (Exception ignored) {
                // Mode Jangan Ganggu bisa menolak perubahan volume; abaikan.
            }
        }
        final String say = text;
        if (Store.beep(ctx)) {
            try {
                final ToneGenerator tg = new ToneGenerator(AudioManager.STREAM_MUSIC, 100);
                tg.startTone(ToneGenerator.TONE_PROP_ACK, 350);
                main.postDelayed(new Runnable() {
                    @Override public void run() { tg.release(); }
                }, 1500);
            } catch (Exception ignored) { }
            main.postDelayed(new Runnable() {
                @Override public void run() { speak(say); }
            }, 500);
        } else {
            speak(say);
        }
    }

    private void speak(String text) {
        if (!ready) {
            pending.add(text);
            if (failed) { retries = 0; reinit(); }
            return;
        }
        speakNow(text);
    }

    private void speakNow(String text) {
        int r = tts.speak(text, TextToSpeech.QUEUE_ADD, null, "qris" + System.nanoTime());
        if (r == TextToSpeech.ERROR) {
            // Mesin suara mati di tengah jalan (dibunuh sistem): muat ulang lalu ucapkan lagi.
            ready = false;
            failed = true;
            pending.add(text);
            retries = 0;
            reinit();
        }
    }
}
