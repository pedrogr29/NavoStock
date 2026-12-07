// Apertura (HU-04), cierre y corte de caja (HU-05).
import { apiRequest, formatMoney } from './api.js';
import { loadLayout } from './layout.js';

const form = document.getElementById('openForm');
const errorBox = document.getElementById('openError');
const field = document.getElementById('initialCashField');

function text(id, value) {
  document.getElementById(id).textContent = value;
}

function formatDate(value) {
  return new Date(value).toLocaleString('es-MX');
}

function showPanel(id) {
  ['openPanel', 'currentPanel', 'cutPanel'].forEach((panel) => {
    document.getElementById(panel).hidden = panel !== id;
  });
}

function showCurrent(session) {
  showPanel('currentPanel');
  text('currentTitle', 'Caja ' + session.registerNumber);
  text('currentCashier', session.cashier);
  text('currentOpenedAt', formatDate(session.openedAt));
  text('currentInitialCash', formatMoney(session.initialCash));
}

function showCut(cut) {
  showPanel('cutPanel');
  text('cutTitle', 'Corte de la Caja ' + cut.registerNumber);
  const pill = document.getElementById('cutResult');
  pill.textContent = cut.result;
  pill.className = cut.result === 'Cuadrada' ? 'pill' : 'pill bad';
  text('cutCashier', cut.cashier);
  text('cutOpenedAt', formatDate(cut.openedAt));
  text('cutClosedAt', formatDate(cut.closedAt));
  text('cutInitialCash', formatMoney(cut.initialCash));
  text('cutCashSales', formatMoney(cut.cashSales));
  text('cutExpected', formatMoney(cut.expectedCash));
  text('cutCounted', formatMoney(cut.countedCash));
  const difference = document.getElementById('cutDifference');
  difference.textContent = (cut.difference > 0 ? '+' : '') + formatMoney(cut.difference);
  difference.className = 'r ' + (Number(cut.difference) === 0 ? 'diff-ok' : 'diff-bad');
}

function showError(box, inputField, result, fallback) {
  const error = result.data || { message: fallback };
  const fieldMessage = error.fields && Object.values(error.fields)[0];
  inputField.classList.toggle('error', Boolean(fieldMessage));
  box.textContent = fieldMessage || error.message;
  box.hidden = false;
}

async function loadCurrent() {
  const result = await apiRequest('/api/v1/cash-sessions/current');
  if (result.status === 200) {
    showCurrent(result.data);
  } else {
    showPanel('openPanel');
  }
}

form.addEventListener('submit', async (event) => {
  event.preventDefault();
  errorBox.hidden = true;
  field.classList.remove('error');
  const value = document.getElementById('initialCash').value;
  const body = { initialCash: value === '' ? null : value };
  const result = await apiRequest('/api/v1/cash-sessions', { method: 'POST', body: JSON.stringify(body) });
  if (result.ok) {
    showCurrent(result.data);
    return;
  }
  showError(errorBox, field, result, 'No se pudo abrir la caja.');
});

document.getElementById('closeForm').addEventListener('submit', async (event) => {
  event.preventDefault();
  const box = document.getElementById('closeError');
  box.hidden = true;
  const value = document.getElementById('countedCash').value;
  const result = await apiRequest('/api/v1/cash-sessions/current/close', {
    method: 'POST', body: JSON.stringify({ countedCash: value === '' ? null : value }),
  });
  if (result.ok) {
    showCut(result.data);
    return;
  }
  showError(box, document.getElementById('countedCashField'), result, 'No se pudo cerrar la caja.');
});

document.getElementById('newSessionButton').addEventListener('click', () => {
  form.reset();
  document.getElementById('closeForm').reset();
  showPanel('openPanel');
});

const user = await loadLayout();
if (user) {
  await loadCurrent();
}
