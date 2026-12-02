# Containerul 4 - laboratorul 1: planificarea proceselor cu Timer
FROM python:3.12-alpine

LABEL autor="Roman Mihai, IA-241"
LABEL descriere="Mecanismul de planificare cu Timer, laboratorul 1"

WORKDIR /app
COPY timer_consola.py .

EXPOSE 80

# -u dezactiveaza memorarea temporara, ca mesajele sa apara imediat in jurnal
CMD ["python", "-u", "timer_consola.py"]
