# Laboratorul 7 — Crearea containerelor. Virtualizare în Docker

**Roman Mihai, IA-241** · Varianta dificilă

Pagina de CV este compusă din trei containere independente, la care se adaugă un
al patrulea care rulează sarcina de la laboratorul 1.

## Arhitectura

| Container | Rol | Imagine de bază | Port |
|---|---|---|---|
| `lab7-web` | pagina HTML a CV-ului | `nginx:alpine` | 8080 |
| `lab7-imagini` | fișierele SVG | `nginx:alpine` | 8081 |
| `lab7-css` | foaia de stil | `nginx:alpine` | 8082 |
| `lab7-timer` | laboratorul 1, planificare cu Timer | `python:3.12-alpine` | — |

Pagina servită de `lab7-web` își ia stilul de la `lab7-css` și imaginile de la
`lab7-imagini`, prin adresele `http://localhost:8082` și `http://localhost:8081`.
Dacă unul dintre containere e oprit, pagina se încarcă fără stil sau fără imagini —
dovada că cele trei surse sunt independente.

## Pornire

```bash
docker compose up -d --build
```

Apoi deschizi în browser: **http://localhost:8080**

Jurnalul containerului cu timere:

```bash
docker logs -f lab7-timer
```

## Oprire

```bash
docker compose down
```

## Structura proiectului

```
Lab7_Docker/
├── docker-compose.yml      orchestrarea celor patru containere
├── web/
│   ├── Dockerfile
│   └── index.html          pagina CV
├── imagini/
│   ├── Dockerfile
│   └── img/                avatar.svg + 5 pictograme
├── css/
│   ├── Dockerfile
│   └── style.css
└── timer/
    ├── Dockerfile
    └── timer_consola.py    laboratorul 1, varianta de consolă
```

## Observații

Varianta originală a laboratorului 1 are interfață grafică Tkinter, care nu poate
rula într-un container fără server grafic. În `timer_consola.py` logica de
planificare este păstrată identic — aceleași clase `Timer`, `TimerTask` și
`RepeatingTimer` — iar rezultatele sunt afișate în consolă, vizibile prin
`docker logs`.

Toate imaginile sunt construite pe baza variantelor `alpine`, care ocupă de câteva
ori mai puțin decât cele obișnuite: 102 MB pentru containerele nginx și 74 MB
pentru cel cu Python.
