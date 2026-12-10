package com.quiddre.oldos;

import android.content.Context;
import android.speech.tts.TextToSpeech;

import java.util.Locale;

/** 老人不识字，图标靠听。长按图标就念出名字 */
public class TtsHelper implements TextToSpeech.OnInitListener {

    private TextToSpeech tts;
    private boolean ready;

    public TtsHelper(Context ctx) {
        try {
            tts = new TextToSpeech(ctx.getApplicationContext(), this);
        } catch (Exception e) {
            tts = null;
        }
    }

    @Override
    public void onInit(int status) {
        if (status != TextToSpeech.SUCCESS || tts == null) {
            ready = false;
            return;
        }
        try {
            tts.setLanguage(Locale.CHINA);
            tts.setSpeechRate(0.82f);
            ready = true;
        } catch (Exception e) {
            ready = false;
        }
    }

    public void speak(String text) {
        if (!ready || tts == null || text == null || text.length() == 0) {
            return;
        }
        try {
            tts.speak(text, TextToSpeech.QUEUE_FLUSH, null, "elderhome");
        } catch (Exception ignored) {
        }
    }

    public void shutdown() {
        if (tts != null) {
            try {
                tts.stop();
                tts.shutdown();
            } catch (Exception ignored) {
            }
            tts = null;
        }
        ready = false;
    }
}