# Optional processing service

The Android recording path runs locally. This standalone experiment uses faster-whisper, Silero VAD and optional LavaSR with an FFmpeg fallback. It accepts a complete audio file. More than half the script words must match in order. The original upload stays in the temporary work directory and the response identifies the output file.

## API

- `POST /process` — multipart `audio`, `script`, `language=auto`,
  header `x-api-key`. Jawab: `{heard, score, ok, file, ...}`.
- `GET /file/{name}` — header `x-api-key`. Enhanced+cut WAV.
- `GET /health` — model/enhancer status.
