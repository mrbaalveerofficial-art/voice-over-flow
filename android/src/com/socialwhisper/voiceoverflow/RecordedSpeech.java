package com.socialwhisper.voiceoverflow;

import android.content.Context;
import android.content.Intent;
import android.media.AudioFormat;
import android.os.Build;
import android.os.Bundle;
import android.os.ParcelFileDescriptor;
import android.speech.RecognitionListener;
import android.speech.RecognizerIntent;
import android.speech.SpeechRecognizer;
import java.io.File;
import java.io.IOException;
import java.util.List;
import java.util.function.Consumer;

/** Optional Android 13+ offline recognizer. Only runs after capture has stopped.
 * Supply a copy of the take through a pipe, never the expected words. */
final class RecordedSpeech implements RecognitionListener {
    private SpeechRecognizer recognizer;
    private ParcelFileDescriptor input;
    private Consumer<List<String>> callback;
    private volatile boolean closed;

    boolean start(Context context, File wav, String language, Consumer<List<String>> result) {
        if (Build.VERSION.SDK_INT < 33 || wav.length() > 60L * 32000) return false;
        try {
            if (!SpeechRecognizer.isOnDeviceRecognitionAvailable(context)) return false;
            recognizer = SpeechRecognizer.createOnDeviceSpeechRecognizer(context);
            recognizer.setRecognitionListener(this);
            callback = result;
            ParcelFileDescriptor[] pipe = ParcelFileDescriptor.createPipe();
            input = pipe[0];
            new Thread(() -> {
                try (ParcelFileDescriptor.AutoCloseOutputStream out =
                             new ParcelFileDescriptor.AutoCloseOutputStream(pipe[1])) {
                    if (!closed) out.write(AudioUtil.prepareForAsr(AudioUtil.readPcm16kMono(wav)));
                } catch (IOException ignored) { /* timeout or recognizer closed its end */ }
            }, "take-audio-copy").start();
            Intent request = new Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH)
                    .putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
                    .putExtra(RecognizerIntent.EXTRA_LANGUAGE, language + "-IN")
                    .putExtra(RecognizerIntent.EXTRA_PREFER_OFFLINE, true)
                    .putExtra(RecognizerIntent.EXTRA_AUDIO_SOURCE, input)
                    .putExtra(RecognizerIntent.EXTRA_AUDIO_SOURCE_CHANNEL_COUNT, 1)
                    .putExtra(RecognizerIntent.EXTRA_AUDIO_SOURCE_ENCODING, AudioFormat.ENCODING_PCM_16BIT)
                    .putExtra(RecognizerIntent.EXTRA_AUDIO_SOURCE_SAMPLING_RATE, 16000);
            recognizer.startListening(request);
            return true;
        } catch (IOException | RuntimeException unsupported) {
            close();
            return false;
        }
    }
    void close() {
        if (closed) return;
        closed = true;
        callback = null;
        if (input != null) try { input.close(); } catch (IOException ignored) {}
        if (recognizer != null) try { recognizer.destroy(); } catch (RuntimeException ignored) {}
    }
    @Override public void onResults(Bundle results) {
        if (closed) return;
        Consumer<List<String>> result = callback;
        close();
        result.accept(results == null ? null : results.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION));
    }
    @Override public void onError(int error) { onResults(null); }
    @Override public void onReadyForSpeech(Bundle params) {}
    @Override public void onBeginningOfSpeech() {}
    @Override public void onRmsChanged(float rms) {}
    @Override public void onBufferReceived(byte[] buffer) {}
    @Override public void onEndOfSpeech() {}
    @Override public void onPartialResults(Bundle partial) {}
    @Override public void onEvent(int event, Bundle params) {}
}
