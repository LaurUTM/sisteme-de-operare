"""Laboratorul 5: monitorizare baterie pentru Windows, rulată pe sistemul gazdă."""

from __future__ import annotations

import logging
import os
import re
import subprocess
import sys
import time
from pathlib import Path


BASE_DIR = Path(__file__).resolve().parent
PROCESS_FILE = BASE_DIR / "background-processes.txt"
LOG_DIR = BASE_DIR / "logs"
LOG_FILE = LOG_DIR / "battery-monitor.log"
CRITICAL_COUNT_FILE = LOG_DIR / "critical-discharge-count.txt"
BATTERY_LIMIT = 40
CRITICAL_BATTERY_LIMIT = 20
LOW_BRIGHTNESS = 30
POLL_SECONDS = 30
SAVER_PLAN_NAME = "Laborator 5 - Economisire baterie"

LOG_DIR.mkdir(parents=True, exist_ok=True)
logging.basicConfig(
    filename=LOG_FILE,
    level=logging.INFO,
    format="%(asctime)s %(levelname)s %(message)s",
    encoding="utf-8",
)


def powershell(script: str) -> str:
    result = subprocess.run(
        ["powershell.exe", "-NoProfile", "-NonInteractive", "-ExecutionPolicy", "Bypass", "-Command", script],
        capture_output=True,
        text=True,
        encoding="utf-8",
        errors="replace",
        timeout=15,
        check=False,
    )
    if result.returncode:
        raise RuntimeError(result.stderr.strip() or f"PowerShell a returnat codul {result.returncode}")
    return result.stdout.strip()


def read_battery_level() -> int | None:
    script = """$b = Get-CimInstance Win32_Battery -ErrorAction SilentlyContinue | Select-Object -First 1
if ($null -eq $b) { 'NO_BATTERY' } else { [int]$b.EstimatedChargeRemaining }"""
    try:
        value = powershell(script)
        return int(value) if value.isdecimal() and 0 <= int(value) <= 100 else None
    except (RuntimeError, OSError, subprocess.SubprocessError, ValueError) as exc:
        logging.warning("Nu s-a putut citi nivelul bateriei: %s", exc)
        return None


def get_brightness() -> int | None:
    script = """$m = Get-CimInstance -Namespace root/WMI -ClassName WmiMonitorBrightness -ErrorAction SilentlyContinue | Select-Object -First 1
if ($null -eq $m) { 'UNSUPPORTED' } else { [int]$m.CurrentBrightness }"""
    try:
        value = powershell(script)
        return int(value) if value.isdecimal() else None
    except (RuntimeError, OSError, subprocess.SubprocessError, ValueError) as exc:
        logging.warning("Nu s-a putut citi luminozitatea: %s", exc)
        return None


def set_brightness(value: int) -> bool:
    value = max(0, min(100, value))
    script = f"""$methods = Get-CimInstance -Namespace root/WMI -ClassName WmiMonitorBrightnessMethods -ErrorAction SilentlyContinue
if ($methods) {{
  $methods | ForEach-Object {{ Invoke-CimMethod -InputObject $_ -MethodName WmiSetBrightness -Arguments @{{Timeout=1; Brightness={value}}} | Out-Null }}
  'OK'
}} else {{ 'UNSUPPORTED' }}"""
    try:
        return powershell(script) == "OK"
    except (RuntimeError, OSError, subprocess.SubprocessError) as exc:
        logging.warning("Windows nu a permis setarea luminozității: %s", exc)
        return False


def powercfg(*args: str) -> str:
    result = subprocess.run(
        ["powercfg.exe", *args],
        capture_output=True,
        text=True,
        encoding="utf-8",
        errors="replace",
        timeout=15,
        check=False,
    )
    if result.returncode:
        raise RuntimeError(result.stderr.strip() or f"powercfg a returnat codul {result.returncode}")
    return result.stdout.strip()


def apply_power_saver_plan() -> tuple[str, str] | None:
    guid_pattern = r"[0-9a-fA-F]{8}-(?:[0-9a-fA-F]{4}-){3}[0-9a-fA-F]{12}"
    try:
        active_output = powercfg("/getactivescheme")
        match = re.search(guid_pattern, active_output)
        if not match:
            raise RuntimeError("Nu am putut identifica planul de alimentare activ.")
        original_plan = match.group(0)

        duplicate_output = powercfg("/duplicatescheme", original_plan)
        match = re.search(guid_pattern, duplicate_output)
        if not match:
            raise RuntimeError("Windows nu a returnat ID-ul planului temporar.")
        saver_plan = match.group(0)

        try:
            powercfg("/changename", saver_plan, SAVER_PLAN_NAME)
            powercfg("/setdcvalueindex", saver_plan, "SUB_PROCESSOR", "PROCTHROTTLEMIN", "5")
            powercfg("/setdcvalueindex", saver_plan, "SUB_PROCESSOR", "PROCTHROTTLEMAX", "60")
            powercfg("/setactive", saver_plan)
        except (RuntimeError, OSError, subprocess.SubprocessError):
            try:
                powercfg("/delete", saver_plan)
            except (RuntimeError, OSError, subprocess.SubprocessError):
                pass
            raise

        logging.info("Plan temporar activat; procesorul este limitat la 60%% pe baterie.")
        return original_plan, saver_plan
    except (RuntimeError, OSError, subprocess.SubprocessError) as exc:
        logging.warning("Nu s-a putut activa planul temporar de economisire: %s", exc)
        return None


def read_critical_count() -> int:
    try:
        return max(0, int(CRITICAL_COUNT_FILE.read_text(encoding="utf-8").strip()))
    except (OSError, ValueError):
        return 0


def write_critical_count(count: int) -> None:
    CRITICAL_COUNT_FILE.write_text(f"{count}\n", encoding="utf-8")


def selected_processes() -> list[str]:
    if not PROCESS_FILE.exists():
        return []
    names = []
    for raw in PROCESS_FILE.read_text(encoding="utf-8").splitlines():
        name = raw.strip()
        if name and not name.startswith("#"):
            if all(ch.isalnum() or ch in "_.-" for ch in name):
                names.append(name)
            else:
                logging.warning("Nume de proces ignorat (caractere nepermise): %s", name)
    return names


def lower_process_priorities() -> dict[int, str]:
    previous: dict[int, str] = {}
    for name in selected_processes():
        # Process names are restricted above to safe characters before insertion in this script.
        script = f"""Get-Process -Name '{name}' -ErrorAction SilentlyContinue | ForEach-Object {{
  $old = $_.PriorityClass.ToString()
  try {{ $_.PriorityClass = 'BelowNormal'; Write-Output (\"$($_.Id)|$old|OK\") }}
  catch {{ Write-Output (\"$($_.Id)|$old|FAIL\") }}
}}"""
        try:
            for row in powershell(script).splitlines():
                pid, old_priority, result = row.strip().split("|", 2)
                if result == "OK":
                    previous[int(pid)] = old_priority
                    logging.info("Prioritate BelowNormal setată pentru %s (PID %s).", name, pid)
                else:
                    logging.warning("Nu s-a putut schimba prioritatea pentru %s (PID %s).", name, pid)
        except (RuntimeError, OSError, subprocess.SubprocessError, ValueError) as exc:
            logging.warning("Eroare la ajustarea procesului %s: %s", name, exc)
    return previous


def restore_process_priorities(previous: dict[int, str]) -> None:
    for pid, priority in previous.items():
        if priority not in {"RealTime", "High", "AboveNormal", "Normal", "BelowNormal", "Idle"}:
            continue
        script = f"$p = Get-Process -Id {pid} -ErrorAction SilentlyContinue; if ($p) {{ $p.PriorityClass = '{priority}' }}"
        try:
            powershell(script)
            logging.info("Prioritatea inițială %s restaurată pentru PID %s.", priority, pid)
        except (RuntimeError, OSError, subprocess.SubprocessError) as exc:
            logging.warning("Nu s-a putut restaura prioritatea PID %s: %s", pid, exc)


def notify(message: str) -> None:
    # Toast simplu prin PowerShell; monitorul rămâne utilizabil și dacă notificarea eșuează.
    safe_message = message.replace("'", "''")
    script = f"Add-Type -AssemblyName System.Windows.Forms; [System.Windows.Forms.MessageBox]::Show('{safe_message}', 'Laborator 5 - Economisire baterie') | Out-Null"
    try:
        subprocess.Popen(
            ["powershell.exe", "-NoProfile", "-Command", script],
            stdout=subprocess.DEVNULL,
            stderr=subprocess.DEVNULL,
        )
    except OSError:
        pass


def run_monitor() -> None:
    if os.name != "nt":
        print("Laboratorul 5 trebuie rulat direct în Windows, nu în containerul Linux.")
        raise SystemExit(1)

    print("Laboratorul 5 — economisire baterie Windows")
    print(f"La {BATTERY_LIMIT}% sau mai puțin: luminozitate {LOW_BRIGHTNESS}% și procesele alese la BelowNormal.")
    print(f"Procese configurate: {', '.join(selected_processes()) or '(lista este goală)'}")
    print(f"Jurnal: {LOG_FILE}")
    if input("Pornești monitorizarea? [d/N]: ").strip().lower() not in {"d", "da", "y", "yes"}:
        return

    old_brightness: int | None = None
    old_priorities: dict[int, str] = {}
    power_plan: tuple[str, str] | None = None
    saving_mode = False
    critical_count = read_critical_count()
    in_critical_discharge = False
    LOG_DIR.mkdir(parents=True, exist_ok=True)
    logging.info("Monitor pornit; prag baterie=%s%%.", BATTERY_LIMIT)
    print("Monitorizarea rulează. Apasă Ctrl+C pentru oprire și restaurarea setărilor.")

    try:
        while True:
            level = read_battery_level()
            if level is None:
                print("Bateria nu este disponibilă; reîncerc peste 30 secunde.")
            else:
                print(f"Baterie: {level}% | prag: {BATTERY_LIMIT}%")
                logging.info("Nivel baterie: %s%%.", level)
                if level < CRITICAL_BATTERY_LIMIT and not in_critical_discharge:
                    critical_count += 1
                    write_critical_count(critical_count)
                    logging.warning(
                        "Descărcare critică nr. %s: bateria a scăzut la %s%% (sub %s%%).",
                        critical_count,
                        level,
                        CRITICAL_BATTERY_LIMIT,
                    )
                    in_critical_discharge = True
                    notify(f"Descărcare critică nr. {critical_count}: bateria este la {level}%.")
                elif level >= CRITICAL_BATTERY_LIMIT:
                    in_critical_discharge = False

                if level <= BATTERY_LIMIT and not saving_mode:
                    saving_mode = True
                    power_plan = apply_power_saver_plan()
                    old_brightness = get_brightness()
                    if old_brightness is None:
                        logging.warning("Reglarea luminozității nu este disponibilă pe acest ecran/driver.")
                    elif set_brightness(LOW_BRIGHTNESS):
                        logging.info("Luminozitate setată la %s%% (inițial %s%%).", LOW_BRIGHTNESS, old_brightness)
                    else:
                        logging.warning("Nu s-a putut seta luminozitatea la %s%%.", LOW_BRIGHTNESS)
                    old_priorities = lower_process_priorities()
                    logging.info("Mod de economisire aplicat la %s%%.", level)
                    notify(f"Bateria este la {level}%. Modul de economisire a fost aplicat unde este disponibil.")
                elif level > BATTERY_LIMIT and saving_mode:
                    restore(old_brightness, old_priorities, power_plan)
                    old_brightness, old_priorities, power_plan, saving_mode = None, {}, None, False
                    logging.info("Mod de economisire încheiat la %s%%.", level)
                    notify("Bateria a trecut peste prag. Setările memorate au fost restaurate unde este posibil.")
            time.sleep(POLL_SECONDS)
    except KeyboardInterrupt:
        print("Oprire solicitată; restaurez setările memorate...")
    finally:
        if saving_mode:
            restore(old_brightness, old_priorities, power_plan)
        logging.info("Monitor oprit.")
        print("Monitor oprit.")


def restore(
    old_brightness: int | None,
    old_priorities: dict[int, str],
    power_plan: tuple[str, str] | None,
) -> None:
    if old_brightness is not None:
        if set_brightness(old_brightness):
            logging.info("Luminozitatea inițială %s%% a fost restaurată.", old_brightness)
        else:
            logging.warning("Nu s-a putut restaura luminozitatea inițială.")
    restore_process_priorities(old_priorities)
    if power_plan is not None:
        original_plan, saver_plan = power_plan
        try:
            powercfg("/setactive", original_plan)
            powercfg("/delete", saver_plan)
            logging.info("Planul de alimentare inițial a fost restaurat; planul temporar a fost șters.")
        except (RuntimeError, OSError, subprocess.SubprocessError) as exc:
            logging.warning("Nu s-a putut restaura complet planul de alimentare: %s", exc)


if __name__ == "__main__":
    try:
        run_monitor()
    except (OSError, subprocess.SubprocessError) as error:
        logging.exception("Monitorul s-a oprit din cauza unei erori: %s", error)
        print(f"Eroare: {error}", file=sys.stderr)
        raise SystemExit(1)
