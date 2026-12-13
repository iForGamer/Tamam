package com.tamam.app.util;

import android.content.Context;
import android.media.AudioAttributes;
import android.os.Handler;
import android.os.Looper;
import android.speech.tts.TextToSpeech;
import android.speech.tts.UtteranceProgressListener;

import java.util.concurrent.atomic.AtomicBoolean;

public final class Speaker {

    private static final long TIME_LIMIT = 8_000L;

    private Speaker() {
    }

    public static void speak(Context context, String text, Runnable onDone) {
        speak(context, text, false, onDone);
    }

    /** With always = true the text is spoken even if "Read reminders aloud" is off. */
    public static void speak(Context context, String text, boolean always, Runnable onDone) {
        if (!always && !new Prefs(context).isReadAloudEnabled()) {
            onDone.run();
            return;
        }
        Handler handler = new Handler(Looper.getMainLooper());
        AtomicBoolean finished = new AtomicBoolean(false);
        TextToSpeech[] engine = new TextToSpeech[1];
        Runnable finish = () -> {
            if (finished.compareAndSet(false, true)) {
                if (engine[0] != null) {
                    engine[0].shutdown();
                }
                onDone.run();
            }
        };
        handler.postDelayed(finish, TIME_LIMIT);
        engine[0] = new TextToSpeech(context.getApplicationContext(), status -> handler.post(() -> {
            if (finished.get() || status != TextToSpeech.SUCCESS
                    || engine[0].setLanguage(LocaleHelper.locale(context))
                    < TextToSpeech.LANG_AVAILABLE) {
                finish.run();
                return;
            }
            engine[0].setAudioAttributes(new AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_ALARM)
                    .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
                    .build());
            engine[0].setOnUtteranceProgressListener(new UtteranceProgressListener() {
                @Override
                public void onStart(String utteranceId) {
                }

                @Override
                public void onDone(String utteranceId) {
                    handler.post(finish);
                }

                @Override
                @SuppressWarnings("deprecation")
                public void onError(String utteranceId) {
                    handler.post(finish);
                }
            });
            engine[0].speak(text, TextToSpeech.QUEUE_FLUSH, null, "tamam");
        }));
    }
}
