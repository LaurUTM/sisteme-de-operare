FROM python:3.12-alpine
ENV PYTHONDONTWRITEBYTECODE=1 PYTHONUNBUFFERED=1
RUN apk add --no-cache tzdata
ENV TZ=Europe/Chisinau
WORKDIR /app
COPY --chown=10001:10001 server.py ./server.py
COPY --chown=10001:10001 legacy_tasks/ ./legacy_tasks/
USER 10001:10001
EXPOSE 3000
HEALTHCHECK --interval=10s --timeout=3s --start-period=5s --retries=5 CMD python -c "import urllib.request; urllib.request.urlopen('http://127.0.0.1:3000/api/health', timeout=2)"
CMD ["python", "server.py"]
