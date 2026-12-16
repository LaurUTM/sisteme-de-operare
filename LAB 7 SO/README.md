# Laboratoarele 1, 5 și 7 - proiect mixt Windows și Docker

Proiectul reunește planificatorul de temporizatoare din laboratorul 1, monitorul bateriei din laboratorul 5 și CV-ul web din laboratorul 7. Docker Compose pornește serviciul de temporizatoare și Nginx; monitorul bateriei rulează separat, direct pe Windows, deoarece are nevoie de interfețele Windows pentru baterie, luminozitate și prioritățile proceselor.

## Cerințe pe Windows

- Docker Desktop pentru Windows cu engine Linux și Docker Compose v2.
- WSL 2 instalat și activat pentru backend-ul Linux Docker Desktop.

După ce Docker Desktop indică faptul că engine-ul rulează, deschideți PowerShell în acest dosar:

```powershell
docker compose up --build -d
docker compose ps
```

Accesați `http://localhost:8080`. Opriți aplicația cu `docker compose down`.

## Funcționalități din laboratorul 1

1. **Interval:** declanșează o singură execuție după N secunde.
2. **Timp exact:** declanșează o singură execuție la următoarea apariție a orei și minutului selectate.
3. **Perioadă:** rulează repetat la fiecare N secunde până la oprirea manuală.
4. **Timp exact + perioadă:** pornește la ora selectată, apoi rulează periodic până la oprire.
5. Un jurnal comun și numărul execuțiilor arată rezultatele timerelor pornite. Orele exacte folosesc fusul Europe/Chisinau, setat explicit pentru mediul laboratorului.

Interfața Tkinter originală primită de la echipă se păstrează în `laborator1/desktop_source/`. Am implementat o interfață browser cu aceleași comportamente ca să poată fi folosită împreună cu engine-ul Linux din Docker Desktop; ferestrele Tkinter nu sunt afișate automat într-un container Linux fără server grafic dedicat.

## Funcționalități din laboratorul 5

- Rulează `laborator5\run.bat` sau `py -3 .\laborator5\monitor_baterie.py` în Windows (Python 3.10+).
- La cel mult 40% baterie, încearcă să activeze un plan temporar cu CPU la maximum 60%, să reducă luminozitatea la 30% și să seteze procesele din `laborator5\background-processes.txt` la `BelowNormal`.
- Sub 20%, jurnalizează descărcarea critică și actualizează numărul persistent de episoade în `laborator5\logs\critical-discharge-count.txt`.
- Peste prag sau la oprirea cu Ctrl+C, încearcă să restaureze luminozitatea și prioritățile memorate. Jurnalul este în `laborator5\logs\battery-monitor.log`.
- Pagina web afișează ultimele 80 de linii ale jurnalului și îl reîncarcă la fiecare 5 secunde. Folderul jurnalului este montat în Nginx doar pentru citire.
- Browserul afișează secțiunea laboratorului 5, cu instrucțiunile de pornire. Monitorul nu este containerizat: Docker folosește containere Linux și nu poate regla direct setările Windows ale gazdei.
- Unele ecrane/driver-e nu oferă luminozitate prin WMI; în acest caz programul înregistrează limitarea în jurnal. Procesele sunt alese din lista text, implicit `notepad`.

## Componente și verificare

- `Dockerfile` construiește imaginea Nginx `lab7-cv-web:1.0`, care servește pagina CV, interfața timerelor și proxy-ul `/api/`.
- `api/Dockerfile` construiește imaginea Python proprie `lab7-timer-api:1.0`, bazată pe `python:3.12-alpine`; rulează ca utilizator fără privilegii.
- Clasele de timer din programul echipei sunt folosite de serviciul API din `api/legacy_tasks/`; programul complet furnizat rămâne arhivat în `laborator1/desktop_source/`.
- `docker-compose.yml` conectează serviciile în aceeași rețea bridge, publică doar portul web `8080` și verifică sănătatea API-ului.
- `GET /api/profile`, `GET /api/timers/status`, `POST /api/timers/start` și `POST /api/timers/{id}/stop` sunt endpointurile aplicației.

Comenzi utile după pornire:

```powershell
docker compose logs -f
docker compose exec cv-web nginx -t
docker compose down
```

Înlocuiți profilul demonstrativ din `api/server.py`, completați numele/grupa în raport și adăugați URL-ul depozitului GitHub și ramura proprie înainte de predare.
