# Voice Over Flow — Process Server

Bilal ka apna server: Whisper large-v3 (shabd jaanch) + Silero VAD
(threshold 0.4, 700ms se chhoti chuppi nahi kategi, 250ms padding) +
Sidon enhance + fuzzy match (80% = sahi).

> Audit note: audiosronnx mein 'sidon' engine nahi hai (lavasr/novasr
> hain) — Claude ki file galat thi. Abhi LavaSR denoise chalta hai aur
> jawab mein enhancer ka asal naam aata hai. Asli Sidon (sarulab-speech
> PyTorch) GPU server par alag se lagega. Original file hamesha safe.

## Deploy (apne GPU/CPU server par, apne account mein)

1. Server lo (GPU wala best; CPU bhi chalega, slow hoga).
2. Docker se chalao:

```
docker build -t vof-server .
docker run -d --gpus all -p 8000:8000 \
  -e API_KEY=apna-secret-password \
  -e WHISPER_DEVICE=cuda \
  -v vof-data:/data vof-server
```

CPU server ho to `--gpus all` hatao aur `WHISPER_DEVICE=cpu` rakho.
Chhota model chahiye to `-e WHISPER_MODEL=medium` (ya small).

3. HTTPS lagao (Caddy/Nginx + domain). App mein sirf HTTPS URL dalo.
4. App mein: Owner Control → Studio Enhance → Server URL + wahi API key
   jo upar `API_KEY` mein di. Key app code mein nahi hai, sirf owner
   ke phone mein rehti hai.
5. Check: browser mein `https://tumhara-server/health` kholo —
   `{"ok": true, ...}` aana chahiye.

## API

- `POST /process` — multipart `audio`, `script`, `language=auto`,
  header `x-api-key`. Jawab: `{heard, score, ok, file, ...}`.
- `GET /file/{name}` — header `x-api-key`. Enhanced+cut WAV.
- `GET /health` — model/enhancer status.

Server band/fail/slow ho to app khud phone wale Whisper + apne Studio
system par aa jati hai. Recording kabhi nahi rukti.
