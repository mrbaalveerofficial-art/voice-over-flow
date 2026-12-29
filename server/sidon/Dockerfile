FROM pytorch/pytorch:2.8.0-cuda12.8-cudnn9-runtime
RUN apt-get update && apt-get install -y git ffmpeg && rm -rf /var/lib/apt/lists/*
RUN git clone https://github.com/sarulab-speech/Sidon /opt/Sidon
WORKDIR /opt/Sidon
RUN pip install uv && uv sync || pip install torchaudio huggingface_hub
COPY server.py /app/server.py
ENV SIDON_REPO=/opt/Sidon PORT=8080
EXPOSE 8080
CMD ["python3","/app/server.py"]
