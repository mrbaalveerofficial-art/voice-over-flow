# Voice Over Flow — Sidon enhance server
Sidon = sarulab-speech open speech restoration (MIT code; checkpoint
sarulab-speech/sidon-v0.1 MIT). 16kHz in, restored studio speech out.
## Deploy (GPU server in Bilal's account)
docker build -t vof-sidon . && docker run --gpus all -p 8080:8080 vof-sidon
Then in app: Owner Control -> Studio Enhance -> Sidon server URL.
## API
GET /health -> {"ok":true,...}
POST /enhance (raw WAV) -> enhanced WAV
App falls back to Own Studio automatically if server absent/fails.
Original audio preserved on phone. SIDON_MOCK=1 is test-only.
