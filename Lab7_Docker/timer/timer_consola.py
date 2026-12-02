"""
Lucrarea de laborator nr. 1 - mecanism de planificare a proceselor cu Timer,
rulata intr-un container Docker.

Versiunea originala are interfata grafica Tkinter, care nu poate rula intr-un
container fara server grafic. Aici interfata a fost refacuta ca pagina web, cu
aceleasi controale: interval fix, moment exact, perioada repetitiva, jurnal si
butonul de oprire. Logica de planificare este neschimbata - aceleasi clase
Timer, TimerTask si RepeatingTimer.

Pagina: http://localhost:8083

Roman Mihai, IA-241
"""

import datetime
import json
import threading
import time
from http.server import BaseHTTPRequestHandler, HTTPServer
from urllib.parse import urlparse, parse_qs

JURNAL = []
MAX_LINII = 200


def acum():
    return datetime.datetime.now().strftime("%H:%M:%S")


def log(text):
    linie = f"[{acum()}] {text}"
    print(linie, flush=True)
    JURNAL.append(linie)
    if len(JURNAL) > MAX_LINII:
        del JURNAL[0]


# ---------------------------------------------------------------- planificare

class TimerTask:
    """Sarcina care poate fi planificata si anulata."""

    def __init__(self):
        self._cancelled = threading.Event()

    def run(self):
        raise NotImplementedError

    def cancel(self):
        self._cancelled.set()

    @property
    def cancelled(self):
        return self._cancelled.is_set()


class Timer:
    """Notifica aplicatia ca a expirat un interval de timp prestabilit."""

    def __init__(self, name="timer"):
        self.name = name
        self._stop = threading.Event()

    def schedule(self, task, when, period=None):
        self._start(self._fixed_delay_loop, task, self._delay(when), period)

    def schedule_at_fixed_rate(self, task, when, period):
        self._start(self._fixed_rate_loop, task, self._delay(when), period)

    def cancel(self):
        self._stop.set()

    @staticmethod
    def _delay(when):
        if isinstance(when, datetime.datetime):
            return max(0.0, (when - datetime.datetime.now()).total_seconds())
        return float(when)

    def _start(self, loop, *args):
        threading.Thread(target=loop, args=args, name=self.name, daemon=True).start()

    def _wait(self, seconds):
        return self._stop.wait(max(0.0, seconds))

    def _fixed_delay_loop(self, task, delay, period):
        if self._wait(delay) or task.cancelled:
            return
        while True:
            task.run()
            if period is None or task.cancelled:
                return
            if self._wait(period) or task.cancelled:
                return

    def _fixed_rate_loop(self, task, delay, period):
        next_run = time.monotonic() + delay
        while True:
            if self._wait(next_run - time.monotonic()) or task.cancelled:
                return
            task.run()
            next_run += period


class RepeatingTimer:
    """Timer care se replanifica singur dupa fiecare executie."""

    def __init__(self, interval, action):
        self.interval = interval
        self.action = action
        self._running = False
        self._thread = None

    def _run(self):
        self.action()
        if self._running:
            self._thread = threading.Timer(self.interval, self._run)
            self._thread.daemon = True
            self._thread.start()

    def start(self):
        self._running = True
        self._run()

    def cancel(self):
        self._running = False
        if self._thread:
            self._thread.cancel()


class CallbackTask(TimerTask):
    def __init__(self, callback):
        super().__init__()
        self.callback = callback

    def run(self):
        self.callback()


# ---------------------------------------------------------------- aplicatia

class Aplicatie:
    """Echivalentul clasei App din varianta cu Tkinter."""

    def __init__(self):
        self.interval_timer = None
        self.alarm_timer = None
        self.repeating_timer = None

    def porneste_interval(self, secunde):
        try:
            secunde = float(secunde)
        except (TypeError, ValueError):
            log("[Interval] valoare invalida")
            return
        self.interval_timer = Timer("interval")
        self.interval_timer.schedule(
            CallbackTask(lambda: log(f"[Interval] Au trecut {secunde:g} secunde")), secunde)
        log(f"[Interval] Timer pornit pentru {secunde:g} secunde")

    def programeaza_alarma(self, text):
        text = (text or "").strip()
        try:
            if text:
                parti = [int(p) for p in text.split(":")]
                ora, minut, secunda = (parti + [0, 0])[:3]
                acum_dt = datetime.datetime.now()
                tinta = acum_dt.replace(hour=ora, minute=minut, second=secunda, microsecond=0)
                if tinta <= acum_dt:
                    tinta += datetime.timedelta(days=1)
            else:
                tinta = datetime.datetime.now() + datetime.timedelta(seconds=10)
        except ValueError:
            log("[Moment exact] format invalid, foloseste HH:MM:SS")
            return
        self.alarm_timer = Timer("alarma")
        self.alarm_timer.schedule(
            CallbackTask(lambda: log("[Moment exact] S-a atins timpul tinta")), tinta)
        log(f"[Moment exact] Alarma programata la {tinta:%H:%M:%S}")

    def comuta_beep(self, perioada):
        if self.repeating_timer is None:
            try:
                interval = float(perioada)
            except (TypeError, ValueError):
                log("[Periodic] valoare invalida")
                return
            self.repeating_timer = RepeatingTimer(interval, lambda: log("[Periodic] beep"))
            self.repeating_timer.start()
            log(f"[Periodic] Beep pornit la fiecare {interval:g} secunde")
        else:
            self.repeating_timer.cancel()
            self.repeating_timer = None
            log("[Periodic] Beep oprit")

    def opreste_tot(self):
        if self.interval_timer:
            self.interval_timer.cancel()
            self.interval_timer = None
        if self.alarm_timer:
            self.alarm_timer.cancel()
            self.alarm_timer = None
        if self.repeating_timer:
            self.repeating_timer.cancel()
            self.repeating_timer = None
        log("Toate timerele au fost oprite")

    @property
    def beep_pornit(self):
        return self.repeating_timer is not None


app = Aplicatie()


# ---------------------------------------------------------------- pagina web

PAGINA = """<!DOCTYPE html>
<html lang="ro">
<head>
<meta charset="utf-8">
<title>Planificare Timere</title>
<style>
  :root { --fundal:#23242b; --panou:#2b2d36; --accent:#e0a458;
          --text:#e6e4e1; --slab:#9b9792; --margine:#3a3c46; }
  * { box-sizing:border-box; margin:0; padding:0; }
  body { background:var(--fundal); color:var(--text); padding:40px 16px;
         font-family:"Segoe UI",system-ui,sans-serif; line-height:1.6; }
  .cadru { max-width:620px; margin:0 auto; }
  h1 { font-size:23px; font-weight:600; }
  .sub { color:var(--slab); font-family:Consolas,monospace; font-size:13px;
         margin-bottom:26px; }
  .rand { display:flex; align-items:center; gap:10px; margin-bottom:16px; }
  .eticheta { font-weight:600; font-size:14.5px; min-width:230px; }
  input { background:var(--panou); border:1px solid var(--margine); border-radius:3px;
          color:var(--text); padding:6px 9px; width:88px;
          font-family:Consolas,monospace; font-size:14px; }
  input:focus { outline:none; border-color:var(--accent); }
  .unitate { color:var(--slab); font-size:14px; min-width:62px; }
  button { background:var(--accent); border:none; border-radius:3px; color:#23242b;
           padding:7px 16px; font-size:14px; font-weight:600; cursor:pointer; }
  button:hover { filter:brightness(1.1); }
  button.secundar { background:transparent; border:1px solid var(--margine);
                    color:var(--slab); }
  hr { border:none; border-top:1px solid var(--margine); margin:24px 0; }
  .titlu-jurnal { font-weight:600; font-size:14.5px; margin-bottom:8px; }
  #jurnal { background:var(--panou); border-radius:4px; padding:14px; height:300px;
            overflow-y:auto; font-family:Consolas,monospace; font-size:13.5px;
            color:var(--accent); line-height:1.75; white-space:pre-wrap; }
  .jos { margin-top:18px; display:flex; justify-content:space-between;
         align-items:center; }
  a { color:var(--accent); font-family:Consolas,monospace; font-size:13px; }
</style>
</head>
<body>
<div class="cadru">

  <h1>Planificare Timere</h1>
  <p class="sub">laboratorul 1 &middot; container lab7-timer</p>

  <div class="rand">
    <span class="eticheta">1. Interval fix</span>
    <input id="interval" value="5">
    <span class="unitate">secunde</span>
    <button onclick="cere('/interval?secunde=' + val('interval'))">Start</button>
  </div>

  <div class="rand">
    <span class="eticheta">2. Moment exact (HH:MM:SS)</span>
    <input id="alarma" placeholder="14:30:00" style="width:110px">
    <span class="unitate"></span>
    <button onclick="cere('/alarma?ora=' + val('alarma'))">Programeaza</button>
  </div>

  <div class="rand">
    <span class="eticheta">3. Perioada (repetitiv)</span>
    <input id="perioada" value="2">
    <span class="unitate">secunde</span>
    <button id="btn-beep" onclick="cere('/beep?perioada=' + val('perioada'))">Start beep</button>
  </div>

  <hr>

  <p class="titlu-jurnal">Jurnal:</p>
  <div id="jurnal">se incarca...</div>

  <div class="jos">
    <button class="secundar" onclick="cere('/stop')">Opreste tot</button>
    <a href="http://localhost:8080">&larr; inapoi la CV</a>
  </div>

</div>

<script>
  function val(id) { return encodeURIComponent(document.getElementById(id).value); }

  function cere(cale) {
    fetch(cale).then(actualizeaza);
  }

  function actualizeaza() {
    fetch('/jurnal')
      .then(r => r.json())
      .then(d => {
        const cutie = document.getElementById('jurnal');
        const jos = cutie.scrollHeight - cutie.scrollTop - cutie.clientHeight < 30;
        cutie.textContent = d.linii.join('\\n');
        if (jos) cutie.scrollTop = cutie.scrollHeight;
        document.getElementById('btn-beep').textContent =
            d.beep ? 'Stop beep' : 'Start beep';
      });
  }

  actualizeaza();
  setInterval(actualizeaza, 1000);
</script>
</body>
</html>"""


class Server(BaseHTTPRequestHandler):

    def do_GET(self):
        adresa = urlparse(self.path)
        param = parse_qs(adresa.query)
        cale = adresa.path

        if cale == "/":
            return self._raspunde(PAGINA, "text/html; charset=utf-8")

        if cale == "/jurnal":
            date = json.dumps({"linii": JURNAL, "beep": app.beep_pornit})
            return self._raspunde(date, "application/json; charset=utf-8")

        if cale == "/interval":
            app.porneste_interval(param.get("secunde", [""])[0])
        elif cale == "/alarma":
            app.programeaza_alarma(param.get("ora", [""])[0])
        elif cale == "/beep":
            app.comuta_beep(param.get("perioada", [""])[0])
        elif cale == "/stop":
            app.opreste_tot()
        else:
            self.send_error(404)
            return

        self._raspunde("ok", "text/plain; charset=utf-8")

    def _raspunde(self, text, tip):
        corp = text.encode("utf-8")
        self.send_response(200)
        self.send_header("Content-Type", tip)
        self.send_header("Content-Length", str(len(corp)))
        self.end_headers()
        self.wfile.write(corp)

    def log_message(self, *args):
        """Nu scriem cererile HTTP in jurnal, ca sa nu acopere mesajele timerelor."""
        pass


def main():
    print("=" * 62)
    print(" Laboratorul 1 - planificarea proceselor cu Timer")
    print(" Interfata web: http://localhost:8083")
    print("=" * 62, flush=True)
    log("Aplicatie pornita. Foloseste butoanele pentru a planifica timere.")
    HTTPServer(("0.0.0.0", 80), Server).serve_forever()


if __name__ == "__main__":
    main()
