# Laboratorul nr. 1 - Planificator cu timere (echipa 12)

Autor: Diordiev Stanislav, gr. IA-251 - ramura `grupa-12`.

Aplicatie Java (Swing) cu mai multe timere, realizata cu clasele
`java.util.Timer` si `java.util.TimerTask`:

| Fila | Clasa | Mod de reactie | Metoda |
|------|-------|----------------|--------|
| 1. Pauza | `TimerPauza` | dupa un anumit interval de timp | `schedule(task, delay)` |
| 2. Mesaje | `TimerMesaje` | la un anumit moment (ora exacta) | `schedule(task, Date)` |
| 3. Monitor | `TimerMonitor` | cu o perioada indicata | `scheduleAtFixedRate(task, 0, perioada)` |
| bara de jos | `TimerMain` | ceas actualizat la fiecare secunda | `scheduleAtFixedRate(task, 0, 1000)` |

## Rulare

```
javac -encoding UTF-8 -d out src\*.java
java -cp out TimerMain
```
sau dublu-clic pe `porneste_aplicatia.bat`.
