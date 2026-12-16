# Laboratorul 5 – Sarcina 18

Program Java pentru Windows 11 care monitorizează bateria. La 20% sau mai puțin, creează (dacă e nevoie) un profil temporar derivat din planul Echilibrat, limitează procesorul la 60% pe baterie, reduce luminozitatea la 30% și coboară prioritatea proceselor alese în `background-processes.txt`. Când bateria trece peste 20%, încearcă să restaureze planul, luminozitatea și prioritățile memorate, apoi elimină profilul temporar.

Orice schimbare de stare este înregistrată în `logs/battery-monitor.log` cu ora și nivelul bateriei. Verificarea se repetă la fiecare 30 de secunde.

## Rulare în VS Code

1. Instalează extensia **Extension Pack for Java** în VS Code și verifică să fie disponibil un JDK 8 sau mai nou.
2. Pentru pornire fără terminal, dă dublu-click pe `start.vbs`. Acesta compilează proiectul în fundal, apoi deschide fereastra aplicației. Confirmă în fereastra afișată dacă dorești să înceapă monitorizarea.
3. Pentru pornire din VS Code, deschide `src/lab5/BatterySaverMonitor.java` și apasă **Run**. Confirmarea apare într-o fereastră grafică.
4. Compilarea manuală este disponibilă și din terminalul integrat (**Terminal → New Terminal**):

   ```powershell
   .\compile.bat
   .\run.bat
   ```

   Scripturile `.bat` sunt utile dacă preferi să compilezi și să rulezi din terminal.

## Limitarea proceselor

Deschide `background-processes.txt` și adaugă numele proceselor tale, câte unul pe linie, fără extensia `.exe`. Programul va modifica doar acele procese și va ține minte prioritatea curentă pentru restaurare. Lista este goală implicit; nu sunt afectate procese până nu le alegi.

## Permisiuni și limite

Nu sunt necesare biblioteci externe sau drepturi de administrator pentru compilare. Programul cere confirmare în terminal înainte de monitorizare și de aplicarea automată a setărilor. Planul de alimentare și prioritățile proceselor proprii pot fi controlate ca utilizator obișnuit. Reglarea luminozității prin WMI funcționează doar dacă ecranul/driverul expune interfața Windows `WmiMonitorBrightnessMethods`; unele monitoare externe nu o oferă. Programul jurnalizează când o acțiune nu este disponibilă.

Programul restaurează setările memorate când nivelul revine peste 20% și la oprirea normală cu Ctrl+C. Dacă Windows se închide brusc, setările pot rămâne în modul de economisire; pornește din nou programul și verifică planul de alimentare dacă este necesar.
