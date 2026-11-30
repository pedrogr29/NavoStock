// Apertura de caja (HU-04).
import { apiRequest, formatMoney } from './api.js';
import { loadLayout } from './layout.js';

const form = document.getElementById('openForm');
const errorBox = document.getElementById('openError');
const field = document.getElementById('initialCashField');

function showCurrent(session) {
  document.getElementById('openPanel').hidden = true;
  document.getElementById('currentPanel').hidden = false;
  document.getElementById('currentTitle').textContent = 'Caja ' + session.registerNumber;
  document.getElementById('currentCashier').textContent = session.cashier;
  document.getElementById('currentOpenedAt').textContent = new Date(session.openedAt).toLocaleString('es-MX');
  document.getElementById('currentInitialCash').textContent = formatMoney(session.initialCash);
}

async function loadCurrent() {
  const result = await apiRequest('/api/v1/cash-sessions/current');
  if (result.status === 200) {
    showCurrent(result.data);
  } else {
    document.getElementById('openPanel').hidden = false;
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
  const error = result.data || { message: 'No se pudo abrir la caja.' };
  const fieldMessage = error.fields && error.fields.initialCash;
  if (fieldMessage) {
    field.classList.add('error');
  }
  errorBox.textContent = fieldMessage || error.message;
  errorBox.hidden = false;
});

const user = await loadLayout();
if (user) {
  await loadCurrent();
}
