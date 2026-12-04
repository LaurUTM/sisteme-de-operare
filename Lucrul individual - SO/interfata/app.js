const API = location.protocol === "file:" ? "http://localhost:8080" : "";

const ALGORITMI = {
    1: { nume: "Primul potrivit", cum: "prima zonă în care încape",
         descriere: "Mergi de la stânga la dreapta și pui procesul în prima zonă în care încape." },
    2: { nume: "Cel mai potrivit", cum: "cea mai mică zonă în care încape",
         descriere: "Dintre zonele în care încape procesul, alegi cea mai mică." },
    3: { nume: "Următorul potrivit", cum: "prima zonă în care încape",
         descriere: "Ca primul potrivit, dar cauți de la zona unde a fost pus procesul anterior. La capătul listei o iei de la început." },
    4: { nume: "Cel mai nepotrivit", cum: "cea mai mare zonă",
         descriere: "Pui procesul mereu în cea mai mare zonă din listă." }
};

const el = id => document.getElementById(id);
let alg = 1;
let date = null;
let pas = 0;
let zoneText = "";
let proceseText = "";
let automat = false;

function citesteNumere(text) {
    const bucati = text.split(/[,\s]+/).filter(b => b !== "");
    if (bucati.length === 0 || bucati.length > 30) return null;
    const numere = bucati.map(Number);
    if (numere.some(n => !Number.isInteger(n) || n < 1 || n > 9999)) return null;
    return numere;
}

function aleator(min, max) {
    return min + Math.floor(Math.random() * (max - min + 1));
}

function asteapta(ms) {
    return new Promise(r => setTimeout(r, ms));
}

const MIC_ZONE = [30, 15, 50, 20];
const MIC_PROCES = 18;
let micAlg = 1;
let micRulare = 0;

function deseneazaFileMici() {
    el("file-alg").innerHTML = "";
    for (const nr in ALGORITMI) {
        const b = document.createElement("button");
        b.textContent = ALGORITMI[nr].nume;
        if (Number(nr) === micAlg) b.classList.add("ales");
        b.addEventListener("click", () => { micAlg = Number(nr); deseneazaFileMici(); animaMic(); });
        el("file-alg").appendChild(b);
    }
    el("regula").textContent = ALGORITMI[micAlg].descriere;
}

function zoneMici(clase, valori, sub) {
    el("zone-mici").innerHTML = MIC_ZONE.map((z, j) =>
        '<div class="zm ' + (clase[j] || "") + '"><div class="e">z' + (j + 1) + '</div><div class="v">' + valori[j] +
        '</div><div class="s">' + (sub[j] || "") + "</div></div>").join("");
}

async function animaMic() {
    const rulare = ++micRulare;
    const clase = ["", "", "", ""];
    const sub = ["", "", "", ""];
    const valori = MIC_ZONE.slice();
    zoneMici(clase, valori, sub);
    let ordine = [0, 1, 2, 3];
    let start = "";
    if (micAlg === 3) {
        ordine = [1, 2, 3, 0];
        start = "Procesul anterior a fost pus în z2, deci căutarea începe de la z2. ";
    }
    el("comentariu").textContent = start + "Se verifică zonele…";
    let ales = -1;
    for (const j of ordine) {
        clase[j] = "verifica";
        zoneMici(clase, valori, sub);
        await asteapta(650);
        if (rulare !== micRulare) return;
        if (MIC_ZONE[j] < MIC_PROCES) {
            clase[j] = "mica";
            sub[j] = "prea mică";
        } else {
            clase[j] = "incape";
            sub[j] = "încape";
            if (micAlg === 1 || micAlg === 3) { ales = j; break; }
        }
        zoneMici(clase, valori, sub);
    }
    if (micAlg === 2) ales = [0, 2, 3].reduce((a, b) => MIC_ZONE[b] < MIC_ZONE[a] ? b : a);
    if (micAlg === 4) ales = [0, 1, 2, 3].reduce((a, b) => MIC_ZONE[b] > MIC_ZONE[a] ? b : a);
    await asteapta(400);
    if (rulare !== micRulare) return;
    clase[ales] = "aleasa";
    valori[ales] = MIC_ZONE[ales] - MIC_PROCES;
    sub[ales] = MIC_ZONE[ales] + " − 18 = " + valori[ales];
    zoneMici(clase, valori, sub);
    const motiv = {
        1: "z" + (ales + 1) + " este prima zonă în care încape, așa că algoritmul se oprește aici.",
        2: "Încape în z1 (30), z3 (50) și z4 (20). Cea mai mică dintre ele e z4, deci rămâne un rest mic, de doar 2.",
        3: start + "Prima zonă bună după z2 este z3, așa că procesul ajunge acolo.",
        4: "Cea mai mare zonă e z3 (50). Rămâne un rest mare, de 32, dar zona cea mare s-a micșorat."
    }[micAlg];
    el("comentariu").innerHTML = "<b>P(18) → z" + (ales + 1) + ".</b> " + motiv;
}

function deseneazaAlgoritmi() {
    el("algoritmi").innerHTML = "";
    for (const nr in ALGORITMI) {
        const buton = document.createElement("button");
        buton.textContent = ALGORITMI[nr].nume;
        if (Number(nr) === alg) buton.classList.add("ales");
        buton.addEventListener("click", () => {
            alg = Number(nr);
            deseneazaAlgoritmi();
            trimiteDate(false);
        });
        el("algoritmi").appendChild(buton);
    }
}

function marcheaza(id, mesaj) {
    el(id).classList.add("gresit");
    el("eroare").textContent = mesaj;
}

function aplica() {
    ["camp-zone", "camp-procese"].forEach(id => el(id).classList.remove("gresit"));
    const zone = citesteNumere(el("camp-zone").value);
    const procese = citesteNumere(el("camp-procese").value);
    if (!zone) return marcheaza("camp-zone", "Zonele trebuie să fie numere întregi pozitive (cel mult 30), separate prin virgulă.");
    if (!procese) return marcheaza("camp-procese", "Mărimile proceselor trebuie să fie numere întregi pozitive (cel mult 30), separate prin virgulă.");
    el("eroare").textContent = "";
    zoneText = zone.join(",");
    proceseText = procese.join(",");
    trimiteDate(true);
}

async function trimiteDate(deruleaza) {
    if (!zoneText) return;
    try {
        const raspuns = await fetch(API + "/api/start?alg=" + alg +
            "&zone=" + encodeURIComponent(zoneText) + "&procese=" + encodeURIComponent(proceseText));
        const json = await raspuns.json();
        if (json.eroare) {
            el("eroare").textContent = json.eroare;
            return;
        }
        date = json;
        pas = 0;
        automat = false;
        el("c4").classList.remove("blocat");
        deseneaza();
        if (deruleaza) setTimeout(() => el("c4").scrollIntoView({ behavior: "smooth" }), 60);
    } catch (e) {
        el("eroare").textContent = "Nu există legătură cu serverul Java. Verifică dacă este pornit.";
    }
}

async function control(actiune) {
    if (!date) return;
    try {
        const raspuns = await fetch(API + "/api/control?actiune=" + actiune + "&viteza=" + el("viteza").value);
        actualizeaza(await raspuns.json());
    } catch (e) {
        el("eroare").textContent = "Nu există legătură cu serverul Java.";
    }
}

async function cereStarea() {
    if (!date || !automat) return;
    try {
        const raspuns = await fetch(API + "/api/stare");
        actualizeaza(await raspuns.json());
    } catch (e) {
    }
}

function actualizeaza(json) {
    if (!json.pornit) return;
    if (json.pas !== pas || json.automat !== automat) {
        pas = json.pas;
        automat = json.automat;
        deseneaza();
    }
}

function deseneaza() {
    const n = date.procese.length;
    const curent = pas >= 1 && pas <= n ? date.pasi[pas - 1] : null;

    el("procese").innerHTML = date.procese.map((marime, i) => {
        let clasa = "";
        if (curent && i === curent.proces) clasa = "curent";
        else if (pas > n || i < pas - 1) clasa = date.pasi[i].zonaAleasa >= 0 ? "plasat" : "respins";
        return '<span class="chip ' + clasa + '">P' + (i + 1) + "(" + marime + ")</span>";
    }).join("");

    let valori = date.zone;
    if (curent) valori = curent.dupa;
    if (pas > n) valori = date.pasi[n - 1].dupa;

    el("zone").innerHTML = valori.map((v, j) => {
        let clasa = "";
        let scadere = "";
        if (curent) {
            if (j === curent.zonaAleasa) {
                clasa = "aleasa";
                scadere = curent.inainte[j] + " − " + curent.marime + " = " + v;
            } else if (curent.inainte[j] < curent.marime) {
                clasa = "mica";
            } else if (alg !== 4) {
                clasa = "incape";
            }
        }
        return '<div class="zona ' + clasa + '"><div class="eticheta">z' + (j + 1) + "</div>" +
            '<div class="valoare">' + v + '</div><div class="scadere">' + scadere + "</div></div>";
    }).join("");

    el("explicatie").innerHTML = textExplicatie(curent, n);
    el("progres-umplut").style.width = (pas / date.ultimulPas * 100) + "%";
    el("text-pas").textContent = "pasul " + pas + " din " + date.ultimulPas;
    el("inapoi").disabled = pas === 0;
    el("urmator").disabled = pas >= date.ultimulPas;
    el("timer").textContent = automat ? "■ Oprește timerul" : "▶ Pornește timerul";
    el("timer").classList.toggle("buton-oprire", automat);
    el("punct-timer").classList.toggle("activ", automat);
    el("text-timer").textContent = automat ? "Timerul rulează: face un pas singur" : (pas >= date.ultimulPas ? "Timer oprit: gata" : "Timer oprit");
}

function textExplicatie(curent, n) {
    if (pas === 0) {
        return "Aceasta e lista zonelor libere L de la început. Apasă <b>Următorul</b> ca să pui procesul P1(" + date.procese[0] + ").";
    }
    if (curent) {
        const p = "P" + (curent.proces + 1) + "(" + curent.marime + ")";
        if (curent.zonaAleasa < 0) {
            return p + " nu are loc – nicio zonă nu are cel puțin " + curent.marime + ".";
        }
        const z = curent.zonaAleasa;
        const deUnde = alg === 3 ? ", căutând de la z" + (curent.startCautare + 1) : "";
        return p + " → z" + (z + 1) + " = " + curent.inainte[z] + ", " + ALGORITMI[alg].cum + deUnde + ".<br>" +
            "Rămâne " + curent.inainte[z] + " − " + curent.marime + " = <b>" + curent.dupa[z] + "</b>";
    }
    const plasate = date.pasi.filter(x => x.zonaAleasa >= 0).length;
    const respinse = date.pasi.filter(x => x.zonaAleasa < 0).map(x => "P" + (x.proces + 1) + "(" + x.marime + ")");
    const liber = date.pasi[n - 1].dupa.reduce((a, b) => a + b, 0);
    return "<b>Rezumat – " + ALGORITMI[alg].nume + "</b><br>" +
        "Au fost plasate " + plasate + " din " + n + " procese.<br>" +
        (respinse.length ? "Nu au încăput: " + respinse.join(", ") + "." : "Toate procesele au încăput.") + "<br>" +
        "Memoria liberă rămasă: " + liber + ".";
}

function actualizeazaCitirea() {
    const total = document.documentElement.scrollHeight - innerHeight;
    el("bara-citire").style.width = (total > 0 ? scrollY / total * 100 : 0) + "%";
    let activ = "";
    document.querySelectorAll(".capitol").forEach(c => {
        if (c.getBoundingClientRect().top < 140) activ = c.id;
    });
    document.querySelectorAll(".cuprins a").forEach(a => a.classList.toggle("activ", a.getAttribute("href") === "#" + activ));
}

el("aleator").addEventListener("click", () => {
    el("camp-zone").value = Array.from({ length: 12 }, () => aleator(10, 50)).join(", ");
    el("camp-procese").value = Array.from({ length: 10 }, () => aleator(8, 45)).join(", ");
});
el("aplica").addEventListener("click", aplica);
el("urmator").addEventListener("click", () => control("urmator"));
el("inapoi").addEventListener("click", () => control("inapoi"));
el("inceput").addEventListener("click", () => control("inceput"));
el("timer").addEventListener("click", () => control(automat ? "pauza" : "timer"));
el("viteza").addEventListener("change", () => { if (automat) control("timer"); });
el("reda-mic").addEventListener("click", animaMic);
addEventListener("scroll", actualizeazaCitirea);

deseneazaFileMici();
deseneazaAlgoritmi();
actualizeazaCitirea();

const observator = new IntersectionObserver(intrari => {
    if (intrari.some(i => i.isIntersecting)) {
        animaMic();
        observator.disconnect();
    }
}, { threshold: 0.4 });
observator.observe(el("c2"));

setInterval(cereStarea, 200);