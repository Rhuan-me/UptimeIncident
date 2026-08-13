FROM python:3.11-slim

# Garante que os logs apareçam imediatamente no terminal/Docker
ENV PYTHONUNBUFFERED=1 \
    PYTHONDONTWRITEBYTECODE=1 \
    PYTHONPATH=/app

WORKDIR /app

# Copia e instala dependências
COPY requirements.txt .
RUN pip install --no-cache-dir -r requirements.txt

# Copia o código-fonte
COPY src/ ./src/

CMD ["python", "src/main.py"]