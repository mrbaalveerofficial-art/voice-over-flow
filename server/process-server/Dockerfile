# Voice Over Flow process server.
# GPU server (recommended): use an NVIDIA CUDA base + WHISPER_DEVICE=cuda.
# CPU server: python:3.12-slim works, large-v3 int8 is slower.
FROM python:3.12-slim
RUN apt-get update && apt-get install -y --no-install-recommends ffmpeg \
    && rm -rf /var/lib/apt/lists/*
WORKDIR /app
COPY requirements.txt .
RUN pip install --no-cache-dir -r requirements.txt
COPY server.py .
ENV WHISPER_MODEL=large-v3 WHISPER_DEVICE=cpu OUTPUT_DIR=/data/outputs
EXPOSE 8000
# API_KEY must be passed at run time: -e API_KEY=... (never bake it in)
CMD ["uvicorn", "server:app", "--host", "0.0.0.0", "--port", "8000"]
