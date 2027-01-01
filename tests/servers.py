"""Offline service checks. No model downloads, provider calls or production credentials."""
import importlib.util
import io
import os
from pathlib import Path
import secrets
import sys
import tempfile
import threading
from types import SimpleNamespace
from unittest.mock import patch
from urllib.request import Request, urlopen
import wave

def load(name):
    path = Path(__file__).resolve().parents[1] / 'server' / name / 'server.py'
    spec = importlib.util.spec_from_file_location(name, path)
    module = importlib.util.module_from_spec(spec)
    spec.loader.exec_module(module)
    return module

with tempfile.TemporaryDirectory() as folder:
    os.environ.update(OUTPUT_DIR=folder, API_KEY=secrets.token_hex(), SIDON_MOCK='1')
    api = load('process-server')
    assert api.score('a b c d','a b') == 50
    assert api.score('a b c d e','a b c') == 60
    assert api.score('आज हम घर चले','आज हम घर चले') == 100
    assert api.score('one one one','one') < 50
    def reject(code, function, *args):
        try:
            function(*args)
            raise AssertionError('Expected HTTP error')
        except api.HTTPException as exc:
            assert exc.status_code == code
    reject(401, api.check_key, '')
    reject(404, api.get_file, 'invalid', api.API_KEY)
    reject(400, api.process, SimpleNamespace(file=io.BytesIO()), 'test','hi',api.API_KEY)
    print('Server authorization, input and word checks passed')
    buf = io.BytesIO()
    with wave.open(buf,'wb') as wav:
        wav.setparams((1,2,16000,0,'NONE','NONE'))
        wav.writeframes(b'\x10\x00\xf0\xff'*16000)
    raw = buf.getvalue()
    asr = SimpleNamespace(transcribe=lambda *args,**kwargs: ([SimpleNamespace(text='a b c')],SimpleNamespace(language='en')))
    vad = SimpleNamespace(get_speech_timestamps=lambda *args,**kwargs: [{'start':0,'end':0.3}])
    with patch.dict(sys.modules,{'silero_vad':vad,'torch':SimpleNamespace(from_numpy=lambda data:data)}), \
         patch.object(api,'load_models',return_value=(asr,None)):
        result = api.process(SimpleNamespace(file=io.BytesIO(raw)),'a b c d e','en',api.API_KEY)
        assert result['ok'] and result['guardrail_fallback']
        with wave.open(str(Path(folder)/result['file'])) as output:
            assert output.getnframes() >= output.getframerate()*1.9
    print('FFmpeg export and duration fallback passed with stub ASR and VAD')
    sidon = load('sidon')
    with sidon.ThreadingHTTPServer(('127.0.0.1',0), sidon.H) as http:
        thread = threading.Thread(target=http.serve_forever,daemon=True)
        thread.start()
        try:
            req = Request('http://127.0.0.1:%d/enhance'%http.server_port,raw,{'x-api-key':sidon.API_KEY})
            with urlopen(req,timeout=5) as response:
                assert response.headers['X-Sidon-Mock']=='1' and response.read()==raw
        finally:
            http.shutdown()
    print('Local Sidon mock round trip passed')
