"""Voice Over Flow process server (Bilal's system, from Claude's file, audited).

POST /process  multipart: audio, script, language(auto|hi|en)  header x-api-key
  -> {heard, score, ok, file, language, enhancer, timings}
GET  /file/{name}  header x-api-key -> enhanced+silence-cut WAV
GET  /health -> {ok, model, enhancer}

Pipeline: faster-whisper (default large-v3) transcribe raw ->
Roman-normalize both sides -> rapidfuzz score, ok >= 80 ->
Silero VAD (threshold 0.4, min silence 700ms, speech pad 250ms) ->
Sidon enhance (audiosronnx) with Own-DSP fallback -> cut silence ->
loudnorm. Original upload preserved in outputs/originals/.
API key only from env API_KEY. Never log it.
"""
import hmac
import os
import re
import shutil
import subprocess
import tempfile
import time
import unicodedata
import uuid

import numpy as np
import soundfile as sf
from fastapi import FastAPI, File, Form, Header, HTTPException, UploadFile
from fastapi.responses import FileResponse
from rapidfuzz import fuzz
from unidecode import unidecode

API_KEY = os.environ.get("API_KEY", "")
MODEL = os.environ.get("WHISPER_MODEL", "large-v3")
DEVICE = os.environ.get("WHISPER_DEVICE", "cpu")          # cpu | cuda
COMPUTE = os.environ.get("WHISPER_COMPUTE",
                         "float16" if DEVICE == "cuda" else "int8")
MAX_MB = int(os.environ.get("MAX_UPLOAD_MB", "50"))
OUT = os.environ.get("OUTPUT_DIR", "outputs")
ORIG = os.path.join(OUT, "originals")
os.makedirs(ORIG, exist_ok=True)

# Bilal's exact parameters — do not drift.
VAD_THRESHOLD = 0.4
VAD_MIN_SILENCE_MS = 700
VAD_SPEECH_PAD_MS = 250
OK_SCORE = 80

_asr = None
_vad = None
_enhancer = None
_enhancer_name = "not-loaded"


def load_models():
    global _asr, _vad, _enhancer, _enhancer_name
    if _asr is None:
        from faster_whisper import WhisperModel
        _asr = WhisperModel(MODEL, device=DEVICE, compute_type=COMPUTE)
    if _vad is None:
        from silero_vad import load_silero_vad
        _vad = load_silero_vad(onnx=True)  # ONNX: no torch.jit dependency
    if _enhancer is None and _enhancer_name == "not-loaded":
        # NOTE (audit): audiosronnx has NO "sidon" engine (Claude's file
        # was wrong: known engines are lavasr/novasr). Real Sidon is the
        # sarulab-speech PyTorch model; until that is deployed on the GPU
        # server, LavaSR denoise runs and is labelled honestly.
        try:
            from audiosronnx import load_sr
            _enhancer = load_sr("lavasr", denoise=True)
            _enhancer_name = "lavasr-denoise (sidon not in audiosronnx)"
        except Exception as e:  # honest fallback, never fake Sidon
            _enhancer = None
            _enhancer_name = "own-dsp (enhancer load failed: %s)" % type(e).__name__
    return _asr, _vad


app = FastAPI(title="Voice Over Flow process server")


def check_key(x_api_key: str):
    if not API_KEY or not hmac.compare_digest(x_api_key or "", API_KEY):
        raise HTTPException(401, "galat key")


def ffmpeg(*args):
    subprocess.run(["ffmpeg", "-y", "-loglevel", "error", *args],
                   check=True, timeout=300)


_FOLD = {
    "hain": "hai", "nahin": "nahi", "kyon": "kyun", "kyunki": "kyunki",
    "or": "aur", "gya": "gaya", "ogi": "oggy", "oji": "oggy",
    "sabskraib": "subscribe", "chainal": "channel",
}


def roman(text: str) -> str:
    """One script (Roman) for both sides: Devanagari/Urdu -> Roman via
    unidecode, lowercase, punctuation stripped, Hinglish folded."""
    t = unicodedata.normalize("NFC", text or "")
    t = unidecode(t).lower()
    t = re.sub(r"[^a-z0-9 ]+", " ", t)
    words = [_FOLD.get(w, w) for w in t.split()]
    return " ".join(words)


def score(script: str, heard: str) -> float:
    a, b = roman(script), roman(heard)
    if not a or not b:
        return 0.0
    return round(max(fuzz.ratio(a, b), fuzz.token_sort_ratio(a, b)), 1)


@app.get("/health")
def health():
    import datetime
    return {"ok": True, "service": "voice-over-flow-process",
            "time": datetime.datetime.now(datetime.timezone.utc).isoformat(),
            "model": MODEL, "device": DEVICE,
            "enhancer": _enhancer_name,
            "vad": {"threshold": VAD_THRESHOLD,
                    "min_silence_ms": VAD_MIN_SILENCE_MS,
                    "speech_pad_ms": VAD_SPEECH_PAD_MS},
            "ok_score": OK_SCORE}


@app.post("/process")
def process(audio: UploadFile = File(...), script: str = Form(...),
            language: str = Form("auto"), x_api_key: str = Header("")):
    check_key(x_api_key)
    t0 = time.time()
    asr, vad = load_models()
    name = uuid.uuid4().hex + ".wav"
    lang = None if (language or "auto").lower() in ("auto", "") else language
    with tempfile.TemporaryDirectory() as d:
        raw = os.path.join(d, "raw")
        mono = os.path.join(d, "16k.wav")
        enh = os.path.join(d, "enh.wav")
        cut = os.path.join(d, "cut.wav")
        size = 0
        with open(raw, "wb") as f:
            while True:
                chunk = audio.file.read(1 << 20)
                if not chunk:
                    break
                size += len(chunk)
                if size > MAX_MB * 1024 * 1024:
                    raise HTTPException(413, "file bahut badi hai")
                f.write(chunk)
        if size < 1000:
            raise HTTPException(400, "audio khaali hai")
        shutil.copyfile(raw, os.path.join(ORIG, name))  # original safe
        ffmpeg("-i", raw, "-ac", "1", "-ar", "16000", mono)

        # 1. Words check on raw voice (auto language: Hindi/English/Hinglish)
        t_asr = time.time()
        _audio, _sr = sf.read(mono, dtype="float32")
        if _audio.ndim > 1:
            _audio = _audio[:, 0]
        segs, info = asr.transcribe(_audio, language=lang, beam_size=5,
                                    vad_filter=False)
        heard = " ".join(s.text.strip() for s in segs).strip()
        asr_s = round(time.time() - t_asr, 2)
        match = score(script, heard)

        # 2. Speech parts — Silero VAD, Bilal's exact parameters
        from silero_vad import get_speech_timestamps
        import torch
        _wav = torch.from_numpy(_audio.copy())
        parts = get_speech_timestamps(
            _wav, vad, sampling_rate=16000,
            threshold=VAD_THRESHOLD,
            min_silence_duration_ms=VAD_MIN_SILENCE_MS,
            speech_pad_ms=VAD_SPEECH_PAD_MS, return_seconds=True)
        if not parts:
            return {"heard": heard, "score": match, "ok": False,
                    "error": "awaaz nahi mili", "file": None,
                    "language": getattr(info, "language", None),
                    "enhancer": _enhancer_name,
                    "timings": {"asr_s": asr_s,
                                "total_s": round(time.time() - t0, 2)}}

        # 3. Enhance (Sidon; Own-DSP fallback), then cut silence
        t_enh = time.time()
        used = _enhancer_name
        if _enhancer is not None:
            try:
                _enhancer.upscale_file(mono, enh)
            except Exception:
                used = "own-dsp (enhancer run failed)"
                _enhancer_fallback(mono, enh)
        else:
            _enhancer_fallback(mono, enh)
        enh_s = round(time.time() - t_enh, 2)
        data, sr = sf.read(enh, dtype="float32")
        if data.ndim > 1:
            data = data[:, 0]
        # VAD times are on 16k mono; scale if enhancer changed rate.
        fade = int(sr * 0.01)
        pieces = []
        for p in parts:
            x = data[int(p["start"] * sr):int(p["end"] * sr)].copy()
            if len(x) == 0:
                continue
            n = min(fade, len(x) // 2)
            if n:
                ramp = np.linspace(0, 1, n, dtype="float32")
                x[:n] *= ramp
                x[-n:] *= ramp[::-1]
            pieces.append(x)
        if not pieces:
            raise HTTPException(422, "bolne wala hissa nahi mila")
        sf.write(cut, np.concatenate(pieces), sr)

        # 4. Loudness barabar
        ffmpeg("-i", cut, "-af", "highpass=f=70,loudnorm=I=-16:TP=-1.5",
               "-ar", "48000", os.path.join(OUT, name))
    return {"heard": heard, "score": match, "ok": match >= OK_SCORE,
            "file": name, "language": getattr(info, "language", None),
            "enhancer": used,
            "timings": {"asr_s": asr_s, "enhance_s": enh_s,
                        "total_s": round(time.time() - t0, 2)}}


def _enhancer_fallback(mono, enh):
    ffmpeg("-i", mono, "-af",
           "highpass=f=70,afftdn=nf=-25,equalizer=f=3000:t=q:w=1:g=3,"
           "loudnorm=I=-16:TP=-1.5", "-ar", "48000", enh)


@app.get("/file/{name}")
def get_file(name: str, x_api_key: str = Header("")):
    check_key(x_api_key)
    if not re.fullmatch(r"[0-9a-f]{32}\.wav", name or ""):
        raise HTTPException(404)
    path = os.path.join(OUT, name)
    if not os.path.isfile(path):
        raise HTTPException(404)
    return FileResponse(path, media_type="audio/wav")
