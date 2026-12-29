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
import os, subprocess, tempfile, json
from http.server import BaseHTTPRequestHandler, ThreadingHTTPServer

MOCK = os.environ.get("SIDON_MOCK") == "1"
REPO = os.environ.get("SIDON_REPO", "/opt/Sidon")
MODEL = os.environ.get("SIDON_MODEL", "")

class H(BaseHTTPRequestHandler):
    protocol_version = "HTTP/1.1"
    def log_message(self, *a): pass
    def do_GET(self):
        if self.path == "/health":
            body = json.dumps({"ok": True, "sidon": not MOCK,
                               "mock": MOCK}).encode()
            self.send_response(200); self.send_header("Content-Type","application/json")
            self.send_header("Content-Length", str(len(body))); self.end_headers()
            self.wfile.write(body)
        else:
            self.send_response(404); self.end_headers()
    def do_POST(self):
        if self.path != "/enhance":
            self.send_response(404); self.end_headers(); return
        n = int(self.headers.get("Content-Length", 0))
        data = self.rfile.read(n)
        if len(data) < 1000:
            self.send_response(400); self.end_headers(); return
        try:
            out = data if MOCK else self.run_sidon(data)
        except Exception as e:
            self.send_response(500); self.end_headers()
            self.wfile.write(str(e).encode()); return
        self.send_response(200)
        self.send_header("Content-Type", "audio/wav")
        self.send_header("Content-Length", str(len(out)))
        self.end_headers(); self.wfile.write(out)
    def run_sidon(self, data):
        with tempfile.TemporaryDirectory() as d:
            inp, outp = os.path.join(d,"in.wav"), os.path.join(d,"out.wav")
            open(inp,"wb").write(data)
            cmd = ["python3", os.path.join(REPO,"infer.py"),
                   "--input", inp, "--output", outp]
            if MODEL: cmd += ["--model", MODEL]
            subprocess.run(cmd, check=True, timeout=600, cwd=REPO)
            return open(outp,"rb").read()

if __name__ == "__main__":
    port = int(os.environ.get("PORT", "8080"))
    print(f"Sidon server on :{port} mock={MOCK}")
    ThreadingHTTPServer(("0.0.0.0", port), H).serve_forever()
