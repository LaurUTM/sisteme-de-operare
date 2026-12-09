# 🛡️ Paznicul — lucru individual la Sisteme de operare

**Student:** Cucerescu Liviu, IA-241
**Laboratoare combinate:** Lab 1 (Timer) + Lab 5 (Firewall) + Lab 7 (Docker)

---

## 1. Ce face, pe scurt

Sunt **2 pagini**:

| Adresa | Cine o folosește | Ce face |
|---|---|---|
| **http://localhost:8091** | **Admin-ul** | Panou de administrare: vede starea portului, utilizatorul și parola curente, regulile din firewall și jurnalul. **Doar el poate deschide portul 8080**, din secțiunea Firewall. |
| **http://localhost:8080** | **Utilizatorul** | Pagina de **autentificare**. Se deschide **doar** după ce admin-ul a adăugat regula în firewall. |

Cum merge:
1. La început portul **8080 e închis** de firewall, deci pagina de login **nu se deschide**.
2. **Utilizatorul și parola se schimbă automat la fiecare 30 de secunde** (timer-ul). Admin-ul le vede în panou și i le dă utilizatorului.
3. Admin-ul apasă **„Adaugă regula ACCEPT 8080”** în secțiunea Firewall și pagina de login se deschide.
4. Utilizatorul se loghează:
   - cu date **corecte** primește **„Bravo, te-ai logat! Totul e OK.”**;
   - cu date **greșite**, **portul pică automat**, admin-ul **nu-l poate redeschide 30 de secunde**, iar utilizatorul și parola se schimbă imediat.
5. Când utilizatorul apasă **„Ieșire”**, ca să intre din nou are nevoie de **datele noi**, fiindcă cele vechi au expirat între timp.
6. **Fiecare logare** (reușită sau eșuată) și fiecare schimbare a firewall-ului se **salvează în jurnal** (`date/autentificari.log`). Jurnalul rămâne și după repornire.

## 2. Cum se leagă cele 3 laboratoare

| Laborator | Rolul în proiect | Fișierul |
|---|---|---|
| **Lab 1 – Timer** | Schimbă utilizatorul și parola **la fiecare 30 s** (`scheduleAtFixedRate`) și anunță **sfârșitul blocării de 30 s** (`schedule`, o singură dată) | `Ceas.java`, `Credentiale.java` |
| **Lab 5 – Firewall** | Închide și deschide portul 8080 cu `iptables`; îl închide automat la o parolă greșită | `Firewall.java` |
| **Lab 7 – Docker** | 2 containere legate printr-o rețea, plus un volum pentru loguri | `docker-compose.yml`, `Dockerfile`-urile |

În plus: `Login.java` e pagina de autentificare, `Jurnal.java` scrie logurile, iar `Main.java` le pornește pe toate.

## 3. Arhitectura

```
 ADMIN: http://localhost:8091                    UTILIZATOR: http://localhost:8080
        │                                                 │
        ▼                                                 ▼
┌──────────────────┐                        ══════╣ FIREWALL (iptables) ╠══════
│ container "web"  │                          închis  → conexiune refuzată
│ nginx            │                          deschis → trece
│ panoul de admin  │                                      │
└────────┬─────────┘                                      │
         │ /api/... → port 9090                           │ port 8080
         ▼                                                ▼
┌───────────────────────────────────────────────────────────────────────┐
│                     container "paznic" (Java)                          │
│  API admin (9090)      Login (8080)      Ceas ──(30 s)──▶ Credentiale  │
└──────────────────────────────────┬────────────────────────────────────┘
                                   │ volum
                                   ▼
                  folderul ./date  →  parole.txt, autentificari.log
```

- **Portul 9090**: API-ul panoului de admin, mereu deschis (prin nginx pe 8091).
- **Portul 8080**: pagina de login, **păzită de firewall**. Când e închis, conexiunea e **refuzată de kernel** și nici nu ajunge la Java. Browserul arată „conexiunea a fost resetată”.

## 4. Cum lucrează, pas cu pas

### Pasul 1 – La pornire (`Main.java`)
1. Pregătește jurnalul (`date/autentificari.log`) și fișierul cu credențiale (`date/parole.txt`).
2. `Firewall.initializeaza()` **închide portul 8080**:
   ```
   iptables -A INPUT -p tcp --dport 8080 -j REJECT --reject-with tcp-reset
   ```
3. Pornește ceasul, care generează imediat primele credențiale și apoi altele noi la fiecare 30 s.
4. Pornește cele 2 servere: 9090 (admin) și 8080 (login).

### Pasul 2 – Timer-ul (Lab 1)
`Ceas.java` folosește `java.util.Timer` în 2 feluri, la fel ca în lab 1:
```java
timer.scheduleAtFixedRate(task, 0, 30_000);  // REPETITIV: credențiale noi la fiecare 30 s
timer.schedule(task, 30_000);                // O SINGURĂ DATĂ: după 30 s se termină blocarea
```
- Sarcinile rulează pe un **thread separat**, deci programul răspunde paginilor în timp ce timer-ul lucrează.
- `Credentiale.schimba()` generează ceva de felul `user562 / g3dk9cLnaM` (cu `SecureRandom`) și scrie valorile în `date/parole.txt`.
- În panou vezi numărătoarea inversă până la următoarea schimbare.

### Pasul 3 – Firewall-ul (Lab 5)
Regulile se citesc **de sus în jos**, iar **prima care se potrivește decide**:

| Starea | Regulile din INPUT | Rezultat |
|---|---|---|
| **Închis** (la început) | `1 REJECT tcp 8080` | pagina de login nu se deschide |
| **Deschis** (admin-ul a adăugat regula) | `1 ACCEPT tcp 8080`<br>`2 REJECT tcp 8080` | prima e ACCEPT → pagina se deschide |

```
iptables -I INPUT 1 -p tcp --dport 8080 -j ACCEPT   ← deschide (-I INPUT 1 = pune regula PRIMA)
iptables -C INPUT -p tcp --dport 8080 -j ACCEPT     ← verifică (cod 0 = există)
iptables -D INPUT -p tcp --dport 8080 -j ACCEPT     ← închide (rămâne doar REJECT)
iptables -L INPUT -n --line-numbers                 ← listează regulile (tabelul din panou)
```
- **REJECT** refuză imediat. **DROP** ar ignora pachetul, iar browserul ar aștepta până expiră.
- Java rulează comenzile cu `ProcessBuilder`, ca și cum le-ai scrie în terminal.
- Regulile se pun **în interiorul containerului**, fiindcă fiecare container are rețeaua lui. Pe calculator nu se schimbă nimic. Dreptul necesar e `cap_add: NET_ADMIN`.

### Pasul 4 – Logarea (`Login.java`)
| Ce se întâmplă | Rezultat |
|---|---|
| Portul închis | `localhost:8080` nu se deschide (conexiune refuzată) |
| Admin-ul adaugă regula | `localhost:8080` arată formularul |
| Date corecte | **„Bravo, te-ai logat ca user562! Totul e OK.”**; în jurnal: `LOGIN_OK` |
| Date greșite | 1. mesaj „Utilizator sau parolă greșită”<br>2. **portul pică** (se șterge regula ACCEPT)<br>3. **blocare 30 s**: butonul din admin e gri, iar cererea e refuzată<br>4. **credențiale noi imediat**<br>5. în jurnal: `LOGIN_ESUAT` și `FIREWALL` |
| „Ieșire” | revii la formular și ai nevoie de credențialele noi |

- La o parolă greșită, programul **întâi trimite răspunsul, apoi închide portul**. Altfel mesajul n-ar mai ajunge în browser.

### Pasul 5 – Jurnalul (`Jurnal.java`)
Fiecare eveniment e o linie în `date/autentificari.log`:
```
2026-12-01 20:11:09 | LOGIN_OK    | user724 | 172.18.0.1
2026-12-01 20:11:09 | LOGIN_ESUAT | admin   | 172.18.0.1
2026-12-01 20:11:09 | FIREWALL    | portul 8080 a picat, blocat 30 s
```
Tipuri: `SISTEM`, `FIREWALL`, `LOGIN_OK`, `LOGIN_ESUAT`, `BLOCARE`. Fișierul e pe calculator (prin volum), deci logurile **rămân** și după `docker compose down`. Panoul arată ultimele 50 de evenimente.

### Pasul 6 – Docker (Lab 7)
- `paznic/Dockerfile` are **2 etape**: compilează cu JDK, apoi pune doar `.class`-urile într-o imagine mai mică (JRE + `iptables` + `tzdata` pentru ora corectă).
- `web/Dockerfile` pune panoul de admin în nginx.
- `docker-compose.yml`: containerul **paznic** publică **8080** (login), iar **web** publică **8091** (admin). Amândouă sunt în rețeaua `retea`. Folderul `./date` e montat în paznic.

## 5. Structura folderului

```
lucru individual/
├── README.md
├── docker-compose.yml      ← cele 2 containere, porturile 8080 și 8091
├── date/                   ← se creează singur: parole.txt + autentificari.log
├── paznic/                 ← containerul Java
│   ├── Dockerfile
│   └── src/
│       ├── Main.java        ← pornește tot + API-ul admin (9090)
│       ├── Ceas.java        ← Lab 1: timer repetitiv + o singură dată
│       ├── Credentiale.java ← utilizator + parolă random, salvate în parole.txt
│       ├── Firewall.java    ← Lab 5: iptables (REJECT / ACCEPT), blocarea de 30 s
│       ├── Login.java       ← pagina de login (8080)
│       └── Jurnal.java      ← logurile în autentificari.log
└── web/                    ← containerul nginx (panoul de admin)
    ├── Dockerfile
    ├── nginx.conf           ← /api/ → paznic:9090
    ├── index.html
    └── style.css
```

## 6. Cum îl pornești

```bash
cd ~/Desktop/"facultate anul 3/Sisteme de operare/lucru individual"
docker compose up --build -d
```
- Admin: **http://localhost:8091**
- Login: **http://localhost:8080** (merge doar după ce adaugi regula din admin)

Logurile: `docker compose logs -f paznic` sau `cat date/autentificari.log` · Oprire: `docker compose down`

## 7. Demonstrația pentru profesor (3 minute)

Deschizi **2 taburi**: admin (8091) și login (8080).

1. **Portul închis:** tabul 8080 dă eroare. În admin, starea e **Închis**, iar în tabelul Firewall e doar `REJECT 8080`.
2. **Timer-ul:** în „Acces utilizator” se vede că utilizatorul și parola se schimbă la fiecare 30 s, iar bara „Credențiale noi în” scade.
3. **Admin-ul deschide portul:** Firewall → „Adaugă regula ACCEPT 8080”. În tabel apare `ACCEPT` deasupra lui `REJECT`, iar starea devine **Deschis**. Dai refresh la tabul 8080 și apare formularul.
4. **Login corect** cu datele curente din panou (ai până la 30 s) → **„Bravo, te-ai logat!”**. În jurnal apare `LOGIN_OK`.
5. **„Ieșire”** și încerci din nou cu aceleași date: nu mai merg, au expirat.
6. **Login greșit** → mesaj roșu. Refresh la 8080: pagina nu se mai deschide, fiindcă portul a picat. În admin vezi:
   - starea **Blocat**, cu numărătoare de 30 s; butonul „Adaugă regula” e gri și apare bara roșie de avertizare;
   - în jurnal: `LOGIN_ESUAT` + `FIREWALL portul 8080 a picat`.
7. După 30 s apare în jurnal `BLOCARE` și poți adăuga regula din nou.
8. (opțional) `cat date/autentificari.log` în terminal: logurile sunt salvate pe disc. `docker ps` arată cele 2 containere.

## 8. Întrebări posibile și răspunsuri scurte

**Cum e blocat portul 8080?**
Cu o regulă `REJECT` în `iptables`. Kernelul refuză conexiunea și nici nu ajunge la program.

**Cum se deschide?**
`iptables -I INPUT 1 ... -j ACCEPT` pune o regulă ACCEPT **înaintea** lui REJECT. Prima regulă care se potrivește decide.

**REJECT vs DROP?**
REJECT răspunde imediat cu „refuzat”. DROP aruncă pachetul în tăcere, iar clientul așteaptă.

**De ce se schimbă parola la 30 s?**
E ca un cod de unică folosință (ca SMS-ul de la bancă): chiar dacă cineva vede parola, după 30 s nu mai e bună.

**De ce blocare 30 s după o greșeală?**
Ca nimeni să nu poată încerca mii de parole la rând (brute-force). Așa face și fail2ban pe serverele reale.

**Cum e folosit timer-ul?**
`scheduleAtFixedRate` repetă schimbarea credențialelor la 30 s, iar `schedule` rulează o singură dată, după 30 s, ca să anunțe sfârșitul blocării.

**De ce 2 porturi în Java (9090 și 8080)?**
Panoul de admin trebuie să meargă mereu (9090). Firewall-ul păzește doar pagina de login (8080).

**De ce `synchronized` în `Credentiale` și `Jurnal`?**
Le folosesc în același timp thread-ul timer-ului și thread-urile serverelor. `synchronized` lasă un singur thread odată.

**De ce `cap_add: NET_ADMIN`?**
Docker ia implicit dreptul de a modifica rețeaua. `NET_ADMIN` îl dă înapoi, ca `iptables` să poată lucra.

**Ce e volumul `./date:/data`?**
Legătura dintre folderul `date` de pe calculator și `/data` din container. Așa logurile și parola rămân pe disc.
