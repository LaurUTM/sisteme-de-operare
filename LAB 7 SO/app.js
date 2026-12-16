const $ = (selector) => document.querySelector(selector);
const typeNames = { interval: 'Interval', exact: 'Timp exact', period: 'Perioadă', repeating: 'Timp exact + perioadă' };

async function loadProfile() {
  const status = $('#api-status');
  try {
    const response = await fetch('/api/profile');
    if (!response.ok) throw new Error(`HTTP ${response.status}`);
    const profile = await response.json();
    $('h1').innerHTML = profile.headline;
    $('.intro').textContent = profile.summary;
    $('#email-link').textContent = `${profile.email} ↗`;
    $('#email-link').href = `mailto:${profile.email}`;
    $('#portrait').alt = profile.imageAlt;
    status.textContent = `API online · ${profile.name}`;
  } catch (error) {
    status.textContent = 'API indisponibilă';
    console.error(error);
  }
}

function renderTimers(items) {
  const list = $('#timer-list');
  list.replaceChildren();
  if (!items.length) {
    const empty = document.createElement('p');
    empty.className = 'empty-state';
    empty.textContent = 'Nu există temporizatoare pornite.';
    list.append(empty);
    return;
  }
  for (const task of [...items].reverse()) {
    const row = document.createElement('article');
    row.className = 'timer-row';
    const details = document.createElement('div');
    const title = document.createElement('strong');
    title.textContent = task.label;
    const meta = document.createElement('span');
    meta.textContent = `${typeNames[task.kind] || task.kind} · ${task.count} execuții · ${task.active ? 'activ' : 'încheiat'} · ${task.created}`;
    details.append(title, meta);
    row.append(details);
    if (task.active) {
      const stop = document.createElement('button');
      stop.type = 'button';
      stop.className = 'timer-stop';
      stop.textContent = 'Oprește';
      stop.addEventListener('click', () => stopTimer(task.id));
      row.append(stop);
    }
    list.append(row);
  }
}

function renderEvents(items) {
  const list = $('#event-list');
  list.replaceChildren();
  if (!items.length) {
    const empty = document.createElement('li');
    empty.className = 'empty-state';
    empty.textContent = 'Evenimentele vor apărea aici.';
    list.append(empty);
    return;
  }
  for (const event of items.slice(0, 20)) {
    const row = document.createElement('li');
    const time = document.createElement('time');
    time.textContent = event.time;
    const message = document.createElement('span');
    message.textContent = event.message;
    row.append(time, message);
    list.append(row);
  }
}

async function refreshTimers() {
  try {
    const response = await fetch('/api/timers/status');
    if (!response.ok) throw new Error(`HTTP ${response.status}`);
    const state = await response.json();
    renderTimers(state.tasks);
    renderEvents(state.events);
  } catch (error) {
    $('#timer-list').textContent = 'Serviciul de temporizatoare nu este disponibil.';
  }
}

async function refreshBatteryLog() {
  const log = $('#lab5-log');
  const updated = $('#lab5-log-updated');
  try {
    const response = await fetch(`/lab5-logs/battery-monitor.log?t=${Date.now()}`, { cache: 'no-store' });
    if (!response.ok) {
      log.textContent = 'Jurnalul nu există încă. Pornește monitorul din laborator5\\run.bat.';
      updated.textContent = 'Așteaptă pornirea monitorului';
      return;
    }
    const content = await response.text();
    log.textContent = content.trim().split('\n').slice(-80).join('\n') || 'Jurnalul este gol momentan.';
    updated.textContent = `Actualizat la ${new Date().toLocaleTimeString()}`;
    log.scrollTop = log.scrollHeight;
  } catch (error) {
    log.textContent = 'Nu s-a putut citi jurnalul. Verifică dacă volumul Docker este montat.';
    updated.textContent = 'Jurnal indisponibil';
  }
}

async function stopTimer(id) {
  await fetch(`/api/timers/${encodeURIComponent(id)}/stop`, { method: 'POST' });
  refreshTimers();
}

document.querySelectorAll('.timer-card').forEach((form) => {
  form.addEventListener('submit', async (event) => {
    event.preventDefault();
    const data = Object.fromEntries(new FormData(form).entries());
    const payload = { kind: form.dataset.kind };
    if (data.seconds) payload.seconds = Number(data.seconds);
    if (data.hour !== undefined) payload.hour = Number(data.hour);
    if (data.minute !== undefined) payload.minute = Number(data.minute);
    const button = form.querySelector('button[type="submit"]');
    button.disabled = true;
    try {
      const response = await fetch('/api/timers/start', {
        method: 'POST', headers: { 'Content-Type': 'application/json' }, body: JSON.stringify(payload),
      });
      const result = await response.json();
      if (!response.ok) throw new Error(result.error || 'Nu s-a putut porni temporizatorul.');
      await refreshTimers();
    } catch (error) {
      window.alert(error.message);
    } finally {
      button.disabled = false;
    }
  });
});

document.querySelectorAll('form[data-kind="exact"], form[data-kind="repeating"]').forEach((form) => {
  const now = new Date();
  const nextMinute = new Date(now.getTime() + 60000);
  form.elements.hour.value = nextMinute.getHours();
  form.elements.minute.value = String(nextMinute.getMinutes()).padStart(2, '0');
});

loadProfile();
refreshTimers();
refreshBatteryLog();
window.setInterval(refreshTimers, 1500);
window.setInterval(refreshBatteryLog, 5000);
