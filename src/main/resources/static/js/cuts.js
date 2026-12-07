// Cortes de caja para el supervisor (HU-05 CA2 y CA4).
import { apiRequest, formatMoney } from './api.js';
import { loadLayout } from './layout.js';

function cell(value, className) {
  const td = document.createElement('td');
  td.textContent = value ?? '';
  if (className) td.className = className;
  return td;
}

function text(id, value) {
  document.getElementById(id).textContent = value;
}

function signed(value) {
  return (Number(value) > 0 ? '+' : '') + formatMoney(value);
}

function resultPill(result) {
  const td = document.createElement('td');
  const pill = document.createElement('span');
  pill.className = result === 'Cuadrada' ? 'pill' : 'pill bad';
  pill.textContent = result;
  td.appendChild(pill);
  return td;
}

async function showDetail(id, row) {
  document.querySelectorAll('#cutRows tr').forEach((tr) => tr.classList.remove('selected'));
  row.classList.add('selected');
  const result = await apiRequest('/api/v1/cash-sessions/cuts/' + id);
  if (!result.ok) return;
  const cut = result.data;
  document.getElementById('detailPanel').hidden = false;
  text('detailTitle', 'Corte de la Caja ' + cut.registerNumber);
  const pill = document.getElementById('detailResult');
  pill.textContent = cut.result;
  pill.className = cut.result === 'Cuadrada' ? 'pill' : 'pill bad';
  text('detailCashier', cut.cashier);
  text('detailOpenedAt', new Date(cut.openedAt).toLocaleString('es-MX'));
  text('detailClosedAt', new Date(cut.closedAt).toLocaleString('es-MX'));
  text('detailInitialCash', formatMoney(cut.initialCash));
  text('detailExpected', formatMoney(cut.expectedCash));
  text('detailCounted', formatMoney(cut.countedCash));
  const diff = document.getElementById('detailDifference');
  diff.textContent = signed(cut.difference);
  diff.className = 'r ' + (Number(cut.difference) === 0 ? 'diff-ok' : 'diff-bad');
  const totals = document.getElementById('detailTotals');
  totals.replaceChildren();
  if (!cut.totalsByMethod.length) {
    const tr = document.createElement('tr');
    tr.append(cell('Sin ventas'), cell('0', 'r'), cell(formatMoney(0), 'r'));
    totals.appendChild(tr);
  }
  cut.totalsByMethod.forEach((t) => {
    const tr = document.createElement('tr');
    tr.append(cell(t.method), cell(t.sales, 'r'), cell(formatMoney(t.total), 'r'));
    totals.appendChild(tr);
  });
}

async function loadCuts() {
  const result = await apiRequest('/api/v1/cash-sessions/cuts');
  const cuts = result.data || [];
  const rows = document.getElementById('cutRows');
  rows.replaceChildren();
  cuts.forEach((cut) => {
    const tr = document.createElement('tr');
    tr.className = 'clickable';
    tr.title = 'Ver el detalle del corte';
    tr.append(cell('Caja ' + cut.registerNumber), cell(cut.cashier),
      cell(new Date(cut.closedAt).toLocaleString('es-MX')), cell(formatMoney(cut.expectedCash), 'r'),
      cell(formatMoney(cut.countedCash), 'r'), cell(signed(cut.difference), 'r'), resultPill(cut.result));
    tr.addEventListener('click', () => showDetail(cut.id, tr));
    rows.appendChild(tr);
  });
  document.getElementById('cutsEmpty').hidden = cuts.length > 0;
  if (cuts.length) {
    await showDetail(cuts[0].id, rows.firstElementChild);
  }
}

const user = await loadLayout();
if (user) {
  await loadCuts();
}
