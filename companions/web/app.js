// UI for the duit. companion. All text from the backup goes in with textContent (never innerHTML).
(function () {
  'use strict';
  const { decrypt, summarise, rm } = window.DuitCore;
  const $ = (id) => document.getElementById(id);
  let data = null;

  const fmtDate = (ms) => new Date(ms).toLocaleDateString(undefined, { day: 'numeric', month: 'short', year: 'numeric' });
  const monthName = (k) => { const [y, m] = k.split('-').map(Number); return new Date(y, m - 1, 1).toLocaleDateString(undefined, { month: 'long', year: 'numeric' }); };

  function cell(tag, text, cls) { const c = document.createElement(tag); c.textContent = text; if (cls) c.className = cls; return c; }
  function fill(table, head, rows) {
    table.replaceChildren();
    const thead = table.createTHead().insertRow();
    head.forEach(([t, cls]) => { const th = cell('th', t, cls); th.scope = 'col'; thead.appendChild(th); });
    const body = table.createTBody();
    rows.forEach((r) => { const tr = body.insertRow(); r.forEach((c) => tr.appendChild(c instanceof Node ? c : cell('td', c[0], c[1]))); });
  }
  function txRows(list) {
    return list.map((t) => {
      const sign = t.type === 'INCOME' ? '+' : t.type === 'EXPENSE' ? '-' : '';
      const where = t.target ? `${t.wallet} → ${t.target}` : t.wallet;
      return [[fmtDate(t.at)], [t.title || t.category], [t.category, 'hide-sm'], [where, 'hide-sm'],
        [sign + rm(t.amountSen), 'num ' + (t.type === 'INCOME' ? 'in' : t.type === 'EXPENSE' ? 'out' : '')]];
    });
  }
  const TX_HEAD = [['Date'], ['Title'], ['Category', 'hide-sm'], ['Wallet', 'hide-sm'], ['Amount', 'num']];

  function renderTx() {
    const q = $('q').value.trim().toLowerCase(), type = $('type').value;
    const hits = data.transactions.filter((t) => (!type || t.type === type) &&
      (!q || `${t.title} ${t.category} ${t.wallet} ${t.target || ''}`.toLowerCase().includes(q)));
    const shown = hits.slice(0, 500);
    fill($('tx'), TX_HEAD, txRows(shown));
    $('tx-count').textContent = hits.length > shown.length ? `Showing the latest ${shown.length} of ${hits.length}.` : `${hits.length} transaction(s).`;
  }

  function renderReport() {
    const m = data.months.find((x) => x.month === $('month').value);
    const inc = m ? m.incomeSen : 0, out = m ? m.expenseSen : 0;
    $('r-in').textContent = rm(inc); $('r-out').textContent = rm(out); $('r-net').textContent = rm(inc - out);
    const cats = Object.entries(m ? m.categories : {}).sort((a, b) => b[1] - a[1]);
    fill($('cats'), [['Category'], ['Share', 'hide-sm'], ['Amount', 'num']], cats.map(([c, v]) => {
      const pct = out ? Math.round((v * 100) / out) : 0;
      const bar = document.createElement('td'); bar.className = 'hide-sm';
      const b = document.createElement('div'); b.className = 'bar'; b.style.width = `${pct}%`; b.setAttribute('aria-label', `${pct}%`);
      bar.appendChild(b);
      return [cell('td', c || 'Uncategorised'), bar, cell('td', rm(v), 'num')];
    }));
  }

  function render() {
    $('meta').textContent = `Backup made ${fmtDate(data.createdAtEpochMs)} · ${data.integrity === 'verified' ? 'checksum verified' : 'authenticated (AES-GCM)'}`;
    $('total').textContent = rm(data.totalSen);
    const cur = data.months[0];
    $('m-label').textContent = cur ? monthName(cur.month) : 'No income or spending yet';
    $('m-in').textContent = rm(cur ? cur.incomeSen : 0); $('m-out').textContent = rm(cur ? cur.expenseSen : 0);
    fill($('latest'), TX_HEAD, txRows(data.transactions.slice(0, 10)));
    fill($('wallets'), [['Wallet'], ['Type', 'hide-sm'], ['Status', 'hide-sm'], ['Balance', 'num']],
      data.wallets.map((w) => [[w.name], [w.type.toLowerCase(), 'hide-sm'], [w.archived ? 'Archived' : w.inTotal ? 'Active' : 'Not in total', 'hide-sm'], [rm(w.balanceSen), 'num']]));
    $('month').replaceChildren(...data.months.map((m) => { const o = document.createElement('option'); o.value = m.month; o.textContent = monthName(m.month); return o; }));
    renderTx(); renderReport();
  }

  // Tabs with arrow-key support.
  const tabs = [...document.querySelectorAll('[role=tab]')];
  function select(tab) {
    tabs.forEach((t) => { const on = t === tab; t.setAttribute('aria-selected', on); t.tabIndex = on ? 0 : -1; $(t.getAttribute('aria-controls')).hidden = !on; });
    tab.focus();
  }
  tabs.forEach((t, i) => {
    t.addEventListener('click', () => select(t));
    t.addEventListener('keydown', (e) => {
      if (e.key === 'ArrowRight') select(tabs[(i + 1) % tabs.length]);
      if (e.key === 'ArrowLeft') select(tabs[(i - 1 + tabs.length) % tabs.length]);
    });
  });

  $('open-form').addEventListener('submit', async (e) => {
    e.preventDefault();
    const f = $('file').files[0];
    $('err').textContent = '';
    if (!f) { $('err').textContent = 'Choose a backup file.'; return; }
    $('open-btn').disabled = true; $('busy').textContent = 'Checking password…';
    try {
      const { payload, integrity, createdAtEpochMs } = await decrypt(await f.text(), $('pw').value);
      data = { ...summarise(payload), integrity, createdAtEpochMs };
      $('pw').value = '';
      $('open-card').hidden = true; $('app').hidden = false; render(); select(tabs[0]);
    } catch (err) {
      $('err').textContent = err instanceof window.DuitCore.BackupError ? err.message : 'Could not open this file.';
    } finally { $('open-btn').disabled = false; $('busy').textContent = ''; }
  });
  $('q').addEventListener('input', renderTx);
  $('type').addEventListener('change', renderTx);
  $('month').addEventListener('change', renderReport);
  $('close-btn').addEventListener('click', () => {
    data = null;
    ['latest', 'tx', 'wallets', 'cats'].forEach((id) => $(id).replaceChildren());
    $('file').value = ''; $('app').hidden = true; $('open-card').hidden = false; $('file').focus();
  });
})();
