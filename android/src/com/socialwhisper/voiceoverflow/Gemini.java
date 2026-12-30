package com.socialwhisper.voiceoverflow;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.ArrayList;
import java.util.List;

/**
 * Self-contained Gemini API client for Voice Over Flow (pure Java, Android SDK
 * only, org.json for JSON). No third-party dependencies.
 *
 * <p>Usage: create one instance per in-flight call, call a method from a
 * BACKGROUND thread (every method blocks on network I/O), and call
 * {@link #cancel()} from any thread (e.g. the UI thread) to abort the call
 * currently running on this instance. Do not run two calls at the same time
 * on the same instance.
 *
 * <p>The API key is supplied by the caller on every call. It is never
 * hardcoded here and never logged. For storing the key on the device, see
 * {@link #obfuscate(String, String)} / {@link #deobfuscate(String, String)}.
 *
 * <p>Note: Base64 is handled by a small built-in codec instead of
 * {@code java.util.Base64} (Android API 26+) or {@code android.util.Base64},
 * so this class works on the app's minSdk 24 and stays desktop-testable.
 */
public final class Gemini {

    /** Default text/audio-understanding model (free-tier Flash). */
    public static final String DEFAULT_MODEL = "gemini-2.5-flash";

    /** Default text-to-speech model. */
    public static final String DEFAULT_TTS_MODEL = "gemini-2.5-flash-preview-tts";

    /** Default prebuilt TTS voice. */
    public static final String DEFAULT_TTS_VOICE = "Kore";

    /** Sample rate of the raw PCM returned by the TTS model: 24 kHz mono 16-bit. */
    public static final int DEFAULT_TTS_SAMPLE_RATE = 24000;

    /** Default connect timeout; the per-call timeout is the read timeout. */
    public static final int DEFAULT_CONNECT_TIMEOUT_MS = 15000;

    /** {@link GeminiException#getHttpCode()} value when a call was cancelled. */
    public static final int CODE_CANCELLED = -1;

    /** {@link GeminiException#getHttpCode()} value for local (non-HTTP) errors. */
    public static final int CODE_LOCAL = 0;

    private static final String ENDPOINT_BASE =
            "https://generativelanguage.googleapis.com/v1beta/models/";

    private volatile boolean cancelled;
    private volatile HttpURLConnection currentConnection;
    private volatile int connectTimeoutMs = DEFAULT_CONNECT_TIMEOUT_MS;

    public Gemini() {
    }

    /** Error thrown by every Gemini call. Carries the HTTP status code when there is one. */
    public static final class GeminiException extends Exception {
        private final int httpCode;

        public GeminiException(int httpCode, String message) {
            super(message);
            this.httpCode = httpCode;
        }

        public GeminiException(int httpCode, String message, Throwable cause) {
            super(message, cause);
            this.httpCode = httpCode;
        }

        /**
         * HTTP status code from the Gemini API, or {@link #CODE_CANCELLED}
         * (-1) if the call was cancelled, or {@link #CODE_LOCAL} (0) for a
         * local problem such as a missing key or an unparsable response.
         */
        public int getHttpCode() {
            return httpCode;
        }

        public boolean isCancelled() {
            return httpCode == CODE_CANCELLED;
        }
    }

    // ------------------------------------------------------------------
    // Cancellation / timeout configuration
    // ------------------------------------------------------------------

    /**
     * Cancels the call currently running on this instance, if any. Safe to
     * call from any thread. The blocked method then throws a
     * {@link GeminiException} with code {@link #CODE_CANCELLED}.
     */
    public void cancel() {
        cancelled = true;
        HttpURLConnection conn = currentConnection;
        if (conn != null) {
            conn.disconnect();
        }
    }

    public boolean isCancelled() {
        return cancelled;
    }

    /** Sets the connect timeout used by later calls (read timeout is per call). */
    public void setConnectTimeoutMs(int connectTimeoutMs) {
        if (connectTimeoutMs > 0) {
            this.connectTimeoutMs = connectTimeoutMs;
        }
    }

    public int getConnectTimeoutMs() {
        return connectTimeoutMs;
    }

    // ------------------------------------------------------------------
    // Public API (blocking — call from a background thread)
    // ------------------------------------------------------------------

    /**
     * Blind transcription of a WAV recording: the model is told to write down
     * exactly what is spoken, Hindi/English as spoken, and to output only the
     * transcript. The target/expected line is deliberately never sent, so the
     * transcript is an honest record of what was actually said.
     *
     * @param model model name, or null/empty for {@link #DEFAULT_MODEL}
     * @return the transcript text (trimmed; may be empty if nothing was heard)
     */
    public String transcribeAudio(String apiKey, String model, byte[] wavBytes, int timeoutMs)
            throws GeminiException {
        if (wavBytes == null || wavBytes.length == 0) {
            throw new GeminiException(CODE_LOCAL, "No audio to transcribe.");
        }
        String response = postGenerateContent(
                apiKey, modelOrDefault(model, DEFAULT_MODEL),
                buildTranscribeRequestJson(wavBytes), timeoutMs);
        return parseTextResponse(response).trim();
    }

    /**
     * Director report for a script: hook, payoff, CTA, loop, flow, pace, hard
     * words and a line-by-line delivery plan, written in the requested
     * language (Hindi in Devanagari when {@code languageName} is Hindi).
     * Plain text, no markdown tables.
     *
     * @param model        model name, or null/empty for {@link #DEFAULT_MODEL}
     * @param languageName e.g. "Hindi" or "English"; null/empty means Hindi
     */
    public String analyzeScript(String apiKey, String model, String script,
                                String languageName, int timeoutMs) throws GeminiException {
        if (script == null || script.trim().isEmpty()) {
            throw new GeminiException(CODE_LOCAL, "Script is empty.");
        }
        String response = postGenerateContent(
                apiKey, modelOrDefault(model, DEFAULT_MODEL),
                buildTextRequestJson(buildAnalyzePrompt(script, languageName), 0.5), timeoutMs);
        return parseTextResponse(response).trim();
    }

    /**
     * Splits a script into recording lines of 9-15 words (minimum 9, maximum
     * 20) at sentence/clause boundaries, covering the script word for word.
     *
     * @param model model name, or null/empty for {@link #DEFAULT_MODEL}
     * @return the recording lines, in order
     */
    public List<String> splitScript(String apiKey, String model, String script, int timeoutMs)
            throws GeminiException {
        if (script == null || script.trim().isEmpty()) {
            throw new GeminiException(CODE_LOCAL, "Script is empty.");
        }
        String response = postGenerateContent(
                apiKey, modelOrDefault(model, DEFAULT_MODEL),
                buildTextRequestJson(buildSplitPrompt(script), 0.0), timeoutMs);
        List<String> lines = parseSplitResponse(response);
        if (lines.isEmpty()) {
            throw new GeminiException(CODE_LOCAL, "Gemini returned no recording lines.");
        }
        return lines;
    }

    /**
     * Text-to-speech: reads {@code text} aloud in a natural Hindi voice.
     *
     * @param ttsModel  TTS model name, or null/empty for {@link #DEFAULT_TTS_MODEL}
     * @param voiceName prebuilt voice name, or null/empty for {@link #DEFAULT_TTS_VOICE}
     * @return raw PCM bytes (24 kHz, mono, 16-bit little-endian). Wrap with
     *         {@link #pcmToWav(byte[], int)} to get a playable WAV file.
     */
    public byte[] synthesizeSpeech(String apiKey, String ttsModel, String text,
                                   String voiceName, int timeoutMs) throws GeminiException {
        if (text == null || text.trim().isEmpty()) {
            throw new GeminiException(CODE_LOCAL, "No text to speak.");
        }
        String response = postGenerateContent(
                apiKey, modelOrDefault(ttsModel, DEFAULT_TTS_MODEL),
                buildTtsRequestJson(text, voiceName), timeoutMs);
        String base64Audio = parseAudioResponse(response);
        try {
            // The decoder tolerates any line breaks inside the base64 payload.
            return decodeBase64(base64Audio);
        } catch (IllegalArgumentException e) {
            throw new GeminiException(CODE_LOCAL, "Gemini returned invalid audio data.", e);
        }
    }

    /**
     * Checks that an API key works by making one tiny request.
     *
     * @param model model name, or null/empty for {@link #DEFAULT_MODEL}
     * @return true if the model replied with OK
     * @throws GeminiException on any HTTP or network error (e.g. a bad key)
     */
    public boolean testKey(String apiKey, String model, int timeoutMs) throws GeminiException {
        String response = postGenerateContent(
                apiKey, modelOrDefault(model, DEFAULT_MODEL),
                buildTextRequestJson("Reply with OK", 0.0), timeoutMs);
        return parseTextResponse(response).toUpperCase().contains("OK");
    }

    // ------------------------------------------------------------------
    // HTTP transport
    // ------------------------------------------------------------------

    /**
     * POSTs a generateContent request and returns the raw response body.
     * Throws {@link GeminiException} with the HTTP code and the message
     * parsed from the API's error JSON on any non-2xx response.
     */
    private String postGenerateContent(String apiKey, String model, String requestJson,
                                       int timeoutMs) throws GeminiException {
        if (apiKey == null || apiKey.trim().isEmpty()) {
            throw new GeminiException(CODE_LOCAL, "Gemini API key is missing.");
        }
        checkCancelled();
        String cleanModel = model.trim();
        if (cleanModel.startsWith("models/")) {
            cleanModel = cleanModel.substring("models/".length());
        }
        if (!cleanModel.matches("[A-Za-z0-9._-]+")) {
            throw new GeminiException(CODE_LOCAL, "Invalid Gemini model name.");
        }
        int readTimeout = timeoutMs > 0 ? timeoutMs : 60000;

        HttpURLConnection conn = null;
        try {
            URL url = new URL(ENDPOINT_BASE + cleanModel + ":generateContent");
            conn = (HttpURLConnection) url.openConnection();
            currentConnection = conn;
            conn.setRequestMethod("POST");
            conn.setConnectTimeout(Math.min(connectTimeoutMs, readTimeout));
            conn.setReadTimeout(readTimeout);
            conn.setDoOutput(true);
            conn.setRequestProperty("Content-Type", "application/json; charset=utf-8");
            conn.setRequestProperty("Accept", "application/json");
            conn.setRequestProperty("x-goog-api-key", apiKey.trim());

            byte[] body = requestJson.getBytes(StandardCharsets.UTF_8);
            conn.setFixedLengthStreamingMode(body.length);
            try (OutputStream out = conn.getOutputStream()) {
                out.write(body);
                out.flush();
            }
            checkCancelled();

            int code = conn.getResponseCode();
            checkCancelled();
            if (code < 200 || code >= 300) {
                String errorBody = readStreamQuietly(conn.getErrorStream());
                throw new GeminiException(code, parseError(errorBody, code));
            }
            String responseBody = readStream(conn.getInputStream());
            checkCancelled();
            return responseBody;
        } catch (GeminiException e) {
            throw e;
        } catch (IOException e) {
            if (cancelled) {
                throw new GeminiException(CODE_CANCELLED, "Gemini call cancelled.", e);
            }
            String detail = e.getMessage();
            throw new GeminiException(CODE_LOCAL,
                    "Could not reach Gemini" + (detail != null ? ": " + detail : "."), e);
        } finally {
            currentConnection = null;
            if (conn != null) {
                conn.disconnect();
            }
        }
    }

    private void checkCancelled() throws GeminiException {
        if (cancelled) {
            throw new GeminiException(CODE_CANCELLED, "Gemini call cancelled.");
        }
    }

    private String readStream(InputStream in) throws IOException, GeminiException {
        if (in == null) {
            return "";
        }
        StringBuilder sb = new StringBuilder();
        char[] buffer = new char[8192];
        try (BufferedReader reader = new BufferedReader(
                new InputStreamReader(in, StandardCharsets.UTF_8))) {
            int read;
            while ((read = reader.read(buffer)) != -1) {
                checkCancelled();
                if (sb.length() + read > 24 * 1024 * 1024) {
                    throw new GeminiException(CODE_LOCAL, "Gemini response exceeded size limit.");
                }
                sb.append(buffer, 0, read);
            }
        }
        return sb.toString();
    }

    private static String readStreamQuietly(InputStream in) {
        if (in == null) {
            return "";
        }
        try {
            StringBuilder sb = new StringBuilder();
            char[] buffer = new char[4096];
            try (BufferedReader reader = new BufferedReader(
                    new InputStreamReader(in, StandardCharsets.UTF_8))) {
                int read;
                while ((read = reader.read(buffer)) != -1) {
                    sb.append(buffer, 0, read);
                    if (sb.length() > 65536) {
                        break;
                    }
                }
            }
            return sb.toString();
        } catch (IOException e) {
            return "";
        }
    }

    private static String modelOrDefault(String model, String fallback) {
        return (model == null || model.trim().isEmpty()) ? fallback : model.trim();
    }

    // ------------------------------------------------------------------
    // Prompts
    // ------------------------------------------------------------------

    private static String buildAnalyzePrompt(String script, String languageName) {
        String language = (languageName == null || languageName.trim().isEmpty())
                ? "Hindi" : languageName.trim();
        StringBuilder prompt = new StringBuilder();
        prompt.append("You are an experienced voice-over director for short-form videos ")
                .append("(YouTube Shorts). Study the script below and write a director ")
                .append("report for the person who will record it in their own voice.\n\n");
        prompt.append("Cover exactly these sections, in this order, each with a short ")
                .append("plain-text heading on its own line:\n");
        prompt.append("1. Hook - is the opening line strong enough to stop the scroll ")
                .append("in the first 2 seconds? If not, say how to say it better.\n");
        prompt.append("2. Payoff - does the script deliver what the hook promises, ")
                .append("and where exactly is the payoff moment?\n");
        prompt.append("3. Call to action - is there one, is it reason-based ")
                .append("(tied to the viewer's opinion), and where should it sit?\n");
        prompt.append("4. Loop - does the ending connect back to the beginning ")
                .append("so the video can loop smoothly?\n");
        prompt.append("5. Flow - do the lines connect naturally, any awkward jump?\n");
        prompt.append("6. Pace - how fast or slow to speak overall, and where ")
                .append("to pause or speed up.\n");
        prompt.append("7. Hard words - list words that are difficult to pronounce, ")
                .append("with a simple way to say each one.\n");
        prompt.append("8. Line-by-line delivery plan - for every line of the script, ")
                .append("the emotion, energy, stress words and pause points.\n\n");
        prompt.append("Rules: write the whole report in ").append(language);
        if (language.equalsIgnoreCase("Hindi")) {
            prompt.append(" using Devanagari script");
        }
        prompt.append(". Plain text only: no markdown, no tables, no bold, no asterisks. ")
                .append("Be practical and specific to this script, not generic. ")
                .append("Keep it easy to follow while recording.\n\n");
        prompt.append("Script:\n---\n").append(script.trim()).append("\n---");
        return prompt.toString();
    }

    private static String buildSplitPrompt(String script) {
        return "Split the script below into recording lines for line-by-line voice-over "
                + "recording.\n\n"
                + "Rules:\n"
                + "- Every line must be between 9 and 20 words long; aim for 9 to 15 words.\n"
                + "- Break only at sentence or clause boundaries, never in the middle "
                + "of a thought.\n"
                + "- Cover the script word for word: do not add, remove, change, "
                + "reorder or repeat any word, and keep the original language and script.\n"
                + "- The last line may be shorter than 9 words only if the script "
                + "itself ends there.\n"
                + "- Output ONLY a JSON array of strings, one string per line. "
                + "No explanation, no numbering, no markdown, no code fences.\n\n"
                + "Script:\n---\n" + script.trim() + "\n---";
    }

    // ------------------------------------------------------------------
    // Static pure helpers: request building (desktop-testable, org.json only)
    // ------------------------------------------------------------------

    /**
     * Builds the generateContent request JSON for blind audio transcription.
     * The prompt asks for an exact transcript only; no target line is included.
     */
    public static String buildTranscribeRequestJson(byte[] wavBytes) throws GeminiException {
        if (wavBytes == null || wavBytes.length == 0) {
            throw new GeminiException(CODE_LOCAL, "No audio to transcribe.");
        }
        String prompt = "Transcribe exactly what is spoken in this audio, word for word. "
                + "The speech may be in Hindi, English, or a mix of both. "
                + "Write Hindi words in Devanagari script and English words in English "
                + "letters, exactly as spoken. "
                + "Output only the transcript text: no explanation, no labels, "
                + "no timestamps, no quotation marks. "
                + "If nothing intelligible is spoken, output nothing.";
        try {
            JSONObject inlineData = new JSONObject();
            inlineData.put("mime_type", "audio/wav");
            inlineData.put("data", encodeBase64(wavBytes));

            JSONArray parts = new JSONArray();
            parts.put(new JSONObject().put("text", prompt));
            parts.put(new JSONObject().put("inline_data", inlineData));

            JSONObject generationConfig = new JSONObject();
            generationConfig.put("temperature", 0);

            JSONObject root = new JSONObject();
            root.put("contents", new JSONArray().put(new JSONObject().put("parts", parts)));
            root.put("generationConfig", generationConfig);
            return root.toString();
        } catch (Exception e) {
            throw new GeminiException(CODE_LOCAL, "Could not build transcription request.", e);
        }
    }


    /** AI Assistant chat (v5.0): history is [role(user/model), text] pairs. */
    public String chat(String apiKey, String model, java.util.List<String[]> history,
                       String userText, String languageName, int timeoutMs)
            throws GeminiException {
        String response = postGenerateContent(apiKey, modelOrDefault(model, DEFAULT_MODEL),
                buildChatRequestJson(history, userText, languageName), timeoutMs);
        return parseTextResponse(response).trim();
    }
    public static String buildChatRequestJson(java.util.List<String[]> history,
                                              String userText, String languageName)
            throws GeminiException {
        if (userText == null || userText.trim().isEmpty())
            throw new GeminiException(CODE_LOCAL, "Message is empty.");
        try {
            String lang = (languageName == null || languageName.isEmpty()) ? "Hindi" : languageName;
            JSONObject root = new JSONObject();
            JSONObject sys = new JSONObject();
            sys.put("parts", new JSONArray().put(new JSONObject().put("text",
                "You are the Voice Over Flow AI Assistant by Social Whisper, inside a "
                + "voice-over recording app. Help with script hooks, titles, line "
                + "improvement, delivery advice and app how-to. Answer in " + lang
                + " (Hindi means Devanagari). Keep answers short, clear and spoken-friendly. "
                + "Numbers in spoken Hindi lines as Hindi words. Never ask for passwords or API keys.")));
            root.put("systemInstruction", sys);
            JSONArray contents = new JSONArray();
            if (history != null) {
                int from = Math.max(0, history.size() - 20);
                for (int i = from; i < history.size(); i++) {
                    String[] h = history.get(i);
                    if (h == null || h.length < 2 || h[1] == null || h[1].isEmpty()) continue;
                    JSONObject c = new JSONObject();
                    c.put("role", "model".equals(h[0]) ? "model" : "user");
                    c.put("parts", new JSONArray().put(new JSONObject().put("text", h[1])));
                    contents.put(c);
                }
            }
            JSONObject last = new JSONObject();
            last.put("role", "user");
            last.put("parts", new JSONArray().put(new JSONObject().put("text", userText.trim())));
            contents.put(last);
            root.put("contents", contents);
            JSONObject gen = new JSONObject(); gen.put("temperature", 0.7);
            root.put("generationConfig", gen);
            return root.toString();
        } catch (Exception e) { throw new GeminiException(CODE_LOCAL, "Could not build chat request.", e); }
    }

    /** Builds a plain text-prompt generateContent request JSON. */
    public static String buildTextRequestJson(String prompt) throws GeminiException {
        return buildTextRequestJson(prompt, null);
    }

    private static String buildTextRequestJson(String prompt, Double temperature)
            throws GeminiException {
        if (prompt == null || prompt.isEmpty()) {
            throw new GeminiException(CODE_LOCAL, "Prompt is empty.");
        }
        try {
            JSONArray parts = new JSONArray();
            parts.put(new JSONObject().put("text", prompt));

            JSONObject root = new JSONObject();
            root.put("contents", new JSONArray().put(new JSONObject().put("parts", parts)));
            if (temperature != null) {
                JSONObject generationConfig = new JSONObject();
                generationConfig.put("temperature", temperature.doubleValue());
                root.put("generationConfig", generationConfig);
            }
            return root.toString();
        } catch (Exception e) {
            throw new GeminiException(CODE_LOCAL, "Could not build text request.", e);
        }
    }

    /**
     * Builds the TTS generateContent request JSON. The prompt instructs a
     * natural Hindi reading of the text, word for word.
     *
     * @param voiceName prebuilt voice name, or null/empty for {@link #DEFAULT_TTS_VOICE}
     */
    public static String buildTtsRequestJson(String text, String voiceName)
            throws GeminiException {
        if (text == null || text.trim().isEmpty()) {
            throw new GeminiException(CODE_LOCAL, "No text to speak.");
        }
        String voice = (voiceName == null || voiceName.trim().isEmpty())
                ? DEFAULT_TTS_VOICE : voiceName.trim();
        String prompt = "Read the following text aloud in a natural, clear Hindi voice, "
                + "with natural pauses and expression, exactly as written. "
                + "Do not add, skip or change any words:\n\n" + text.trim();
        try {
            JSONArray parts = new JSONArray();
            parts.put(new JSONObject().put("text", prompt));

            JSONObject prebuiltVoiceConfig = new JSONObject();
            prebuiltVoiceConfig.put("voiceName", voice);
            JSONObject voiceConfig = new JSONObject();
            voiceConfig.put("prebuiltVoiceConfig", prebuiltVoiceConfig);
            JSONObject speechConfig = new JSONObject();
            speechConfig.put("voiceConfig", voiceConfig);

            JSONObject generationConfig = new JSONObject();
            generationConfig.put("responseModalities", new JSONArray().put("AUDIO"));
            generationConfig.put("speechConfig", speechConfig);

            JSONObject root = new JSONObject();
            root.put("contents", new JSONArray().put(new JSONObject().put("parts", parts)));
            root.put("generationConfig", generationConfig);
            return root.toString();
        } catch (Exception e) {
            throw new GeminiException(CODE_LOCAL, "Could not build speech request.", e);
        }
    }

    // ------------------------------------------------------------------
    // Static pure helpers: response parsing (desktop-testable, org.json only)
    // ------------------------------------------------------------------

    /**
     * Extracts the text from a generateContent response:
     * {@code candidates[0].content.parts[].text}, concatenated.
     */
    public static String parseTextResponse(String json) throws GeminiException {
        JSONObject root = parseJsonObject(json);
        JSONArray candidates = root.optJSONArray("candidates");
        if (candidates == null || candidates.length() == 0) {
            JSONObject feedback = root.optJSONObject("promptFeedback");
            String blockReason = feedback != null ? feedback.optString("blockReason", "") : "";
            if (!blockReason.isEmpty()) {
                throw new GeminiException(CODE_LOCAL,
                        "Gemini blocked this request (" + blockReason + ").");
            }
            throw new GeminiException(CODE_LOCAL, "Gemini returned no answer.");
        }
        JSONObject content = candidates.optJSONObject(0) != null
                ? candidates.optJSONObject(0).optJSONObject("content") : null;
        JSONArray parts = content != null ? content.optJSONArray("parts") : null;
        if (parts == null) {
            throw new GeminiException(CODE_LOCAL, "Gemini returned an empty answer.");
        }
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < parts.length(); i++) {
            JSONObject part = parts.optJSONObject(i);
            if (part != null && part.has("text")) {
                sb.append(part.optString("text", ""));
            }
        }
        return sb.toString();
    }

    /**
     * Parses a split-script response into recording lines. Robust to the
     * model wrapping the JSON array in markdown code fences or adding stray
     * text around it; also accepts a bare JSON array string directly.
     */
    public static List<String> parseSplitResponse(String json) throws GeminiException {
        String text;
        String trimmed = json == null ? "" : json.trim();
        if (trimmed.startsWith("[")) {
            text = trimmed;
        } else {
            text = parseTextResponse(json);
        }
        text = stripCodeFences(text).trim();

        int start = text.indexOf('[');
        int end = text.lastIndexOf(']');
        if (start < 0 || end <= start) {
            throw new GeminiException(CODE_LOCAL,
                    "Gemini did not return the recording lines as a JSON array.");
        }
        try {
            JSONArray array = new JSONArray(text.substring(start, end + 1));
            List<String> lines = new ArrayList<>();
            for (int i = 0; i < array.length(); i++) {
                String line = array.optString(i, "").trim();
                if (!line.isEmpty()) {
                    lines.add(line);
                }
            }
            return lines;
        } catch (Exception e) {
            throw new GeminiException(CODE_LOCAL,
                    "Could not read the recording lines returned by Gemini.", e);
        }
    }

    /**
     * Extracts the base64 audio from a TTS response:
     * {@code candidates[0].content.parts[].inlineData.data}.
     *
     * @return the base64 string of the raw PCM audio
     */
    public static String parseAudioResponse(String json) throws GeminiException {
        JSONObject root = parseJsonObject(json);
        JSONArray candidates = root.optJSONArray("candidates");
        if (candidates == null || candidates.length() == 0) {
            throw new GeminiException(CODE_LOCAL, "Gemini returned no audio.");
        }
        JSONObject content = candidates.optJSONObject(0) != null
                ? candidates.optJSONObject(0).optJSONObject("content") : null;
        JSONArray parts = content != null ? content.optJSONArray("parts") : null;
        if (parts != null) {
            for (int i = 0; i < parts.length(); i++) {
                JSONObject part = parts.optJSONObject(i);
                if (part == null) {
                    continue;
                }
                JSONObject inlineData = part.optJSONObject("inlineData");
                if (inlineData == null) {
                    inlineData = part.optJSONObject("inline_data");
                }
                if (inlineData != null) {
                    String data = inlineData.optString("data", "");
                    if (!data.isEmpty()) {
                        return data;
                    }
                }
            }
        }
        throw new GeminiException(CODE_LOCAL, "Gemini returned no audio.");
    }

    /**
     * Extracts a human-readable message from an API error body
     * ({@code {"error": {"message": ..., "status": ...}}}), falling back to
     * the HTTP code when the body has no usable message.
     */
    public static String parseError(String json, int code) {
        if (json != null && !json.trim().isEmpty()) {
            try {
                JSONObject root = new JSONObject(json);
                JSONObject error = root.optJSONObject("error");
                if (error != null) {
                    String message = error.optString("message", "").trim();
                    String status = error.optString("status", "").trim();
                    if (!message.isEmpty()) {
                        return "Gemini error " + code
                                + (status.isEmpty() ? "" : " (" + status + ")")
                                + ": " + message;
                    }
                }
            } catch (Exception ignored) {
                // Not JSON; fall through to the generic message below.
            }
        }
        return "Gemini request failed (HTTP " + code + ").";
    }

    private static JSONObject parseJsonObject(String json) throws GeminiException {
        if (json == null || json.trim().isEmpty()) {
            throw new GeminiException(CODE_LOCAL, "Gemini returned an empty response.");
        }
        try {
            return new JSONObject(json);
        } catch (Exception e) {
            throw new GeminiException(CODE_LOCAL, "Could not read Gemini's response.", e);
        }
    }

    private static String stripCodeFences(String text) {
        String result = text.trim();
        if (result.startsWith("```")) {
            int firstNewline = result.indexOf('\n');
            if (firstNewline >= 0) {
                result = result.substring(firstNewline + 1);
            } else {
                result = result.substring(3);
            }
        }
        if (result.endsWith("```")) {
            result = result.substring(0, result.length() - 3);
        }
        return result;
    }

    // ------------------------------------------------------------------
    // PCM -> WAV
    // ------------------------------------------------------------------

    /** Wraps raw PCM in a WAV header at the TTS default rate (24 kHz mono 16-bit). */
    public static byte[] pcmToWav(byte[] pcm) {
        return pcmToWav(pcm, DEFAULT_TTS_SAMPLE_RATE);
    }

    /**
     * Wraps raw PCM (mono, 16-bit little-endian) in a standard 44-byte WAV
     * header so it can be saved and played as a .wav file.
     */
    public static byte[] pcmToWav(byte[] pcm, int sampleRate) {
        if (pcm == null) {
            pcm = new byte[0];
        }
        int rate = sampleRate > 0 ? sampleRate : DEFAULT_TTS_SAMPLE_RATE;
        int channels = 1;
        int bitsPerSample = 16;
        int byteRate = rate * channels * bitsPerSample / 8;
        int blockAlign = channels * bitsPerSample / 8;

        byte[] wav = new byte[44 + pcm.length];
        writeAscii(wav, 0, "RIFF");
        writeIntLE(wav, 4, 36 + pcm.length);
        writeAscii(wav, 8, "WAVE");
        writeAscii(wav, 12, "fmt ");
        writeIntLE(wav, 16, 16);              // fmt chunk size
        writeShortLE(wav, 20, 1);             // audio format: PCM
        writeShortLE(wav, 22, channels);
        writeIntLE(wav, 24, rate);
        writeIntLE(wav, 28, byteRate);
        writeShortLE(wav, 32, blockAlign);
        writeShortLE(wav, 34, bitsPerSample);
        writeAscii(wav, 36, "data");
        writeIntLE(wav, 40, pcm.length);
        System.arraycopy(pcm, 0, wav, 44, pcm.length);
        return wav;
    }

    private static void writeAscii(byte[] out, int offset, String text) {
        for (int i = 0; i < text.length(); i++) {
            out[offset + i] = (byte) text.charAt(i);
        }
    }

    private static void writeIntLE(byte[] out, int offset, int value) {
        out[offset] = (byte) (value & 0xFF);
        out[offset + 1] = (byte) ((value >> 8) & 0xFF);
        out[offset + 2] = (byte) ((value >> 16) & 0xFF);
        out[offset + 3] = (byte) ((value >> 24) & 0xFF);
    }

    private static void writeShortLE(byte[] out, int offset, int value) {
        out[offset] = (byte) (value & 0xFF);
        out[offset + 1] = (byte) ((value >> 8) & 0xFF);
    }

    // ------------------------------------------------------------------
    // API key obfuscation for on-device storage
    // ------------------------------------------------------------------

    /**
     * Obfuscates an API key for storage on the device: XOR with a keystream
     * derived from SHA-256 of {@code deviceSeed}, then Base64.
     *
     * <p>IMPORTANT: this is obfuscation, NOT strong encryption. It only stops
     * the key sitting in plain text in a preferences file where anyone
     * glancing at it could copy it. Anyone with the stored value, the seed
     * and this code can recover the key. Use a device-specific seed (for
     * example the Android ID) so a copied preferences file is useless on
     * another phone. For real protection, use Android Keystore.
     *
     * @return "v1:" followed by Base64, or "" for a null/empty key
     */
    public static String obfuscate(String key, String deviceSeed) {
        if (key == null || key.isEmpty()) {
            return "";
        }
        byte[] data = key.getBytes(StandardCharsets.UTF_8);
        byte[] masked = xorWithSeed(data, deviceSeed);
        return "v1:" + encodeBase64(masked);
    }

    /**
     * Reverses {@link #obfuscate(String, String)}. Returns "" for null/empty
     * input or a value that is not valid obfuscated data. The same
     * {@code deviceSeed} used to obfuscate must be passed here.
     */
    public static String deobfuscate(String stored, String deviceSeed) {
        if (stored == null || stored.isEmpty()) {
            return "";
        }
        if (!stored.startsWith("v1:")) {
            return "";
        }
        String payload = stored.substring(3);
        try {
            byte[] masked = decodeBase64(payload);
            byte[] data = xorWithSeed(masked, deviceSeed);
            return new String(data, StandardCharsets.UTF_8);
        } catch (IllegalArgumentException e) {
            return "";
        }
    }

    private static byte[] xorWithSeed(byte[] data, String deviceSeed) {
        String seed = (deviceSeed == null || deviceSeed.isEmpty())
                ? "com.socialwhisper.voiceoverflow" : deviceSeed;
        byte[] seedBytes = seed.getBytes(StandardCharsets.UTF_8);
        byte[] out = new byte[data.length];
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            int offset = 0;
            int block = 0;
            while (offset < data.length) {
                digest.reset();
                digest.update(seedBytes);
                digest.update((byte) (block >>> 24));
                digest.update((byte) (block >>> 16));
                digest.update((byte) (block >>> 8));
                digest.update((byte) block);
                byte[] keystream = digest.digest();
                int count = Math.min(keystream.length, data.length - offset);
                for (int i = 0; i < count; i++) {
                    out[offset + i] = (byte) (data[offset + i] ^ keystream[i]);
                }
                offset += count;
                block++;
            }
        } catch (NoSuchAlgorithmException e) {
            // SHA-256 is guaranteed on Android and the JVM; this cannot happen.
            throw new IllegalStateException("SHA-256 unavailable", e);
        }
        return out;
    }

    // ------------------------------------------------------------------
    // Built-in Base64 codec (standard alphabet, with padding).
    // Pure Java so it works on minSdk 24 and on the desktop; the decoder
    // ignores whitespace and tolerates missing padding.
    // ------------------------------------------------------------------

    private static final char[] BASE64_ALPHABET =
            "ABCDEFGHIJKLMNOPQRSTUVWXYZabcdefghijklmnopqrstuvwxyz0123456789+/"
                    .toCharArray();

    static String encodeBase64(byte[] data) {
        StringBuilder sb = new StringBuilder(((data.length + 2) / 3) * 4);
        for (int i = 0; i < data.length; i += 3) {
            int remaining = data.length - i;
            int b0 = data[i] & 0xFF;
            int b1 = remaining > 1 ? data[i + 1] & 0xFF : 0;
            int b2 = remaining > 2 ? data[i + 2] & 0xFF : 0;
            sb.append(BASE64_ALPHABET[b0 >> 2]);
            sb.append(BASE64_ALPHABET[((b0 & 0x03) << 4) | (b1 >> 4)]);
            sb.append(remaining > 1 ? BASE64_ALPHABET[((b1 & 0x0F) << 2) | (b2 >> 6)] : '=');
            sb.append(remaining > 2 ? BASE64_ALPHABET[b2 & 0x3F] : '=');
        }
        return sb.toString();
    }

    static byte[] decodeBase64(String text) {
        if (text == null) {
            throw new IllegalArgumentException("Base64 text is null.");
        }
        // Collect the 6-bit values, skipping whitespace and stopping at padding.
        int[] values = new int[text.length()];
        int count = 0;
        for (int i = 0; i < text.length(); i++) {
            char c = text.charAt(i);
            if (c == '=' || c == ' ' || c == '\n' || c == '\r' || c == '\t') {
                if (c == '=') {
                    break;
                }
                continue;
            }
            int value = base64Value(c);
            if (value < 0) {
                throw new IllegalArgumentException("Invalid Base64 character: " + c);
            }
            values[count++] = value;
        }
        if (count % 4 == 1) {
            throw new IllegalArgumentException("Invalid Base64 length.");
        }
        int outLength = (count * 6) / 8;
        byte[] out = new byte[outLength];
        int buffer = 0;
        int bits = 0;
        int pos = 0;
        for (int i = 0; i < count; i++) {
            buffer = (buffer << 6) | values[i];
            bits += 6;
            if (bits >= 8) {
                bits -= 8;
                out[pos++] = (byte) ((buffer >> bits) & 0xFF);
            }
        }
        return out;
    }

    private static int base64Value(char c) {
        if (c >= 'A' && c <= 'Z') {
            return c - 'A';
        }
        if (c >= 'a' && c <= 'z') {
            return c - 'a' + 26;
        }
        if (c >= '0' && c <= '9') {
            return c - '0' + 52;
        }
        if (c == '+') {
            return 62;
        }
        if (c == '/') {
            return 63;
        }
        return -1;
    }
}
