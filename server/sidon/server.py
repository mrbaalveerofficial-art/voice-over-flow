"""Voice Over Flow Sidon enhance server.
POST /enhance  raw WAV body -> enhanced WAV (Sidon restoration)
GET  /health   -> {"ok":true,"sidon":bool}
Real mode runs sarulab-speech/Sidon infer.py (MIT code, checkpoint
sarulab-speech/sidon-v0.1) on GPU. Set SIDON_REPO to the cloned repo
and SIDON_MODEL to the checkpoint dir. SIDON_MOCK=1 returns input
unchanged — ONLY for connector testing, never production quality.
Deployment needs a GPU server in Bilal's own account; no live Sidon
server is claimed until deployed there.
"""
import hmac, json, os, subprocess, sys, tempfile
from http.server import BaseHTTPRequestHandler, ThreadingHTTPServer

MOCK = os.environ.get("SIDON_MOCK") == "1"
REPO = os.environ.get("SIDON_REPO", "/opt/Sidon")
MODEL = os.environ.get("SIDON_MODEL", "")
API_KEY = os.environ.get("API_KEY", "")
MAX_BYTES = int(os.environ.get("MAX_UPLOAD_MB", "50")) * 1024 * 1024

class H(BaseHTTPRequestHandler):
    protocol_version = "HTTP/1.1"
    def log_message(self, *a): pass
    def _send_json(self, obj, code=200):
        body = json.dumps(obj).encode("utf-8")
        self.send_response(code)
        self.send_header("Content-Type", "application/json")
        self.send_header("Content-Length", str(len(body)))
        self.end_headers()
        self.wfile.write(body)
    def do_GET(self):
        if self.path == "/health":
            self._send_json({"ok": bool(API_KEY) or MOCK, "sidon": bool(API_KEY) and not MOCK, "mock": MOCK, "auth": bool(API_KEY)})
        else:
            self._send_json({"error": "not_found"}, 404)
    def do_POST(self):
        self.close_connection = True
        if not API_KEY and not MOCK:
            self._send_json({"error": "not_configured"}, 503); return
        if self.path != "/enhance":
            self._send_json({"error": "not_found"}, 404); return
        if API_KEY:
            got = self.headers.get("x-api-key", "")
            if not hmac.compare_digest(got, API_KEY):
                self._send_json({"error": "unauthorized"}, 401); return
        raw_len = self.headers.get("Content-Length", "")
        try:
            n = int(raw_len)
        except (TypeError, ValueError):
            self._send_json({"error": "invalid_content_length"}, 400); return
        if n < 1000:
            self._send_json({"error": "audio_too_short"}, 400); return
        if n > MAX_BYTES:
            self._send_json({"error": "payload_too_large"}, 413); return
        data = self.rfile.read(n)
        if len(data) != n or data[:4] != b"RIFF" or data[8:12] != b"WAVE":
            self._send_json({"error": "invalid_wav"}, 400); return
        try:
            out = data if MOCK else self.run_sidon(data)
        except Exception as e:
            print("Sidon enhance failed:", type(e).__name__, file=sys.stderr)
            self._send_json({"error": "enhance_failed"}, 500); return
        self.send_response(200)
        self.send_header("Content-Type", "audio/wav")
        self.send_header("Content-Length", str(len(out)))
        if MOCK:
            self.send_header("X-Sidon-Mock", "1")
        self.end_headers()
        self.wfile.write(out)
    def run_sidon(self, data):
        with tempfile.TemporaryDirectory() as d:
            inp, outp = os.path.join(d, "in.wav"), os.path.join(d, "out.wav")
            with open(inp, "wb") as f:
                f.write(data)
            cmd = ["python3", os.path.join(REPO, "infer.py"),
                   "--input", inp, "--output", outp]
            if MODEL:
                cmd += ["--model", MODEL]
            subprocess.run(cmd, check=True, timeout=600, cwd=REPO)
            with open(outp, "rb") as f:
                return f.read()

if __name__ == "__main__":
    port = int(os.environ.get("PORT", "8080"))
    print(f"Sidon server on :{port} mock={MOCK} auth={bool(API_KEY)}")
    ThreadingHTTPServer(("0.0.0.0", port), H).serve_forever()
