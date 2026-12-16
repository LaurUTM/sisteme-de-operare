"""Small HTTP API exposing the Lab 1 timer tasks to the browser UI."""
from collections import deque
from datetime import datetime
from http.server import BaseHTTPRequestHandler, ThreadingHTTPServer
import json
import threading
import uuid
from pathlib import Path
import sys

sys.path.insert(0, str(Path(__file__).parent / "legacy_tasks"))
from interval_task import IntervalTask
from exact_time_task import ExactTimeTask
from period_task import PeriodTask
from repeating_exact_task import RepeatingExactTask

HOST, PORT = "0.0.0.0", 3000
PROFILE = {
    "name": "Student",
    "headline": "Construiesc<br><span>idei digitale.</span>",
    "summary": "Student la informatică, pasionat de sisteme de operare, dezvoltare web și tehnologii cloud.",
    "email": "student@example.com",
    "imageAlt": "Ilustrație geometrică de profil",
}
lock = threading.RLock()
tasks = {}
events = deque(maxlen=100)


def now_text():
    return datetime.now().astimezone().strftime("%H:%M:%S")


def log_event(message):
    with lock:
        events.appendleft({"time": now_text(), "message": message})


def validate_time(data):
    hour, minute = int(data.get("hour", -1)), int(data.get("minute", -1))
    if not 0 <= hour <= 23 or not 0 <= minute <= 59:
        raise ValueError("Ora trebuie să fie 0-23, iar minutul 0-59.")
    return hour, minute


def validate_period(value):
    seconds = float(value)
    if not 0.1 <= seconds <= 86400:
        raise ValueError("Perioada trebuie să fie între 0,1 și 86400 secunde.")
    return seconds


def start_task(data):
    kind = data.get("kind")
    task_id = uuid.uuid4().hex[:8]
    record = {"id": task_id, "kind": kind, "created": now_text(), "count": 0,
              "active": True, "label": "", "task": None}

    def on_fire(message):
        with lock:
            current = tasks.get(task_id)
            if not current:
                return
            current["count"] += 1
            if kind in ("interval", "exact"):
                current["active"] = False
            count = current["count"]
            label = current["label"]
        log_event(f"{label}: {message} (execuția {count})")

    if kind == "interval":
        seconds = validate_period(data.get("seconds", 0))
        record["label"] = f"Interval · {seconds:g} s"
        instance = IntervalTask(seconds, on_fire, f"Au trecut {seconds:g} secunde de la start!")
    elif kind == "exact":
        hour, minute = validate_time(data)
        record["label"] = f"Timp exact · {hour:02d}:{minute:02d}"
        instance = ExactTimeTask(hour, minute, on_fire, 0, "Timerul a ajuns la ora programată.")
    elif kind == "period":
        seconds = validate_period(data.get("seconds", 0))
        record["label"] = f"Perioadă · la fiecare {seconds:g} s"
        instance = PeriodTask(seconds, on_fire, "Executare periodică")
    elif kind == "repeating":
        hour, minute = validate_time(data)
        seconds = validate_period(data.get("seconds", 0))
        record["label"] = f"Ora {hour:02d}:{minute:02d} + perioadă {seconds:g} s"
        instance = RepeatingExactTask(hour, minute, seconds, on_fire, 0, "Executare repetată")
    else:
        raise ValueError("Tip de temporizator necunoscut.")

    record["task"] = instance
    with lock:
        tasks[task_id] = record
    instance.start()
    log_event(f"Pornit: {record['label']}")
    return public_task(record)


def public_task(record):
    return {key: record[key] for key in ("id", "kind", "created", "count", "active", "label")}


def stop_task(task_id):
    with lock:
        record = tasks.get(task_id)
        if not record:
            return False
        if record["active"]:
            record["active"] = False
            record["task"].cancel()
            label = record["label"]
        else:
            return True
    log_event(f"Oprit: {label}")
    return True


class Handler(BaseHTTPRequestHandler):
    def send_json(self, status, value):
        body = json.dumps(value, ensure_ascii=False).encode("utf-8")
        self.send_response(status)
        self.send_header("Content-Type", "application/json; charset=utf-8")
        self.send_header("Content-Length", str(len(body)))
        self.send_header("Cache-Control", "no-store")
        self.end_headers()
        self.wfile.write(body)

    def do_GET(self):
        if self.path == "/api/health":
            return self.send_json(200, {"status": "ok"})
        if self.path == "/api/profile":
            return self.send_json(200, PROFILE)
        if self.path == "/api/timers/status":
            with lock:
                current = [public_task(row) for row in reversed(list(tasks.values()))]
                journal = list(events)
            return self.send_json(200, {"tasks": current, "events": journal})
        return self.send_json(404, {"error": "Rută inexistentă."})

    def do_POST(self):
        try:
            length = int(self.headers.get("Content-Length", "0"))
            if length > 4096:
                return self.send_json(413, {"error": "Cerere prea mare."})
            payload = json.loads(self.rfile.read(length) or b"{}")
            if self.path == "/api/timers/start":
                return self.send_json(201, {"task": start_task(payload)})
            prefix, suffix = "/api/timers/", "/stop"
            if self.path.startswith(prefix) and self.path.endswith(suffix):
                task_id = self.path[len(prefix):-len(suffix)]
                if stop_task(task_id):
                    return self.send_json(200, {"status": "stopped"})
                return self.send_json(404, {"error": "Temporizatorul nu a fost găsit."})
            return self.send_json(404, {"error": "Rută inexistentă."})
        except (ValueError, TypeError, json.JSONDecodeError) as exc:
            return self.send_json(400, {"error": str(exc)})

    def log_message(self, _format, *_args):
        pass


if __name__ == "__main__":
    log_event("Serviciul de temporizatoare a pornit.")
    ThreadingHTTPServer((HOST, PORT), Handler).serve_forever()
