# Laboratorul 5 — Economisirea bateriei

Monitorul este scris în Python și rulează direct pe Windows. La o baterie de **40% sau mai puțin**, încearcă să activeze un plan temporar care limitează procesorul la 60% pe baterie, să seteze luminozitatea la **30%** și să schimbe prioritatea proceselor din `background-processes.txt` la `BelowNormal`. Când bateria trece peste 40% sau oprești programul cu Ctrl+C, încearcă să restaureze planul, luminozitatea și prioritățile memorate. Sub 20%, înregistrează o descărcare critică și actualizează contorul persistent din `logs/critical-discharge-count.txt`.

## Pornire

Este necesar Python 3.10 sau mai nou.

Din folderul proiectului, rulează `laborator5\run.bat` sau:

```powershell
py -3 .\laborator5\monitor_baterie.py
```

Programul cere confirmare înainte de monitorizare și verifică bateria la fiecare 30 de secunde. Jurnalul se salvează în `laborator5\logs\battery-monitor.log`.

## Configurarea proceselor

Editează `background-processes.txt`: scrie câte un nume de proces pe linie, fără `.exe`. Lista primită conținea `notepad`, inclus în configurația inițială. Lista poate fi modificată înainte de rulare.

## Legătura cu Docker Compose

Laboratoarele 1 și 7 rulează în containerele proiectului Docker Compose. Laboratorul 5 este inclus în același proiect, dar rulează ca program Python pe Windows: containerul Linux nu poate citi bateria Windows și nu poate apela interfața WMI pentru luminozitate. Unele ecrane sau drivere nu permit modificarea luminozității prin WMI; programul înregistrează această limitare în jurnal. Prioritățile proceselor sunt schimbate doar pentru procesele din lista configurată.
