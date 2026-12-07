// Entradas de inventario e historial de existencias (HU-06).
import { apiRequest } from './api.js';
import { loadLayout } from './layout.js';

const form = document.getElementById('entryForm');
const select = document.getElementById('productId');

function cell(value, className) {
  const td = document.createElement('td');
  td.textContent = value ?? '';
  if (className) td.className = className;
  return td;
}

function clearMessages() {
  ['entrySaved', 'entryError'].forEach((id) => { document.getElementById(id).hidden = true; });
  form.querySelectorAll('.field').forEach((field) => {
    field.classList.remove('error');
    field.querySelector('.msg')?.remove();
  });
}

function showFieldError(name, message) {
  const field = form.querySelector('[data-field="' + name + '"]');
  if (!field) return false;
  field.classList.add('error');
  const msg = document.createElement('span');
  msg.className = 'msg';
  msg.textContent = message;
  field.appendChild(msg);
  return true;
}

async function loadProducts(selectedId) {
  const result = await apiRequest('/api/v1/products');
  select.replaceChildren(new Option('Elige un producto', ''));
  result.data.filter((product) => product.active).forEach((product) => {
    select.add(new Option(product.name + ' · ' + product.barcode + ' (existencia ' + product.stock + ')', product.id));
  });
  if (selectedId) select.value = String(selectedId);
}

async function loadHistory() {
  const productId = select.value;
  const rows = document.getElementById('historyRows');
  rows.replaceChildren();
  const stockPill = document.getElementById('historyStock');
  if (!productId) {
    document.getElementById('historyEmpty').hidden = false;
    stockPill.hidden = true;
    return;
  }
  const result = await apiRequest('/api/v1/inventory/products/' + productId + '/movements');
  const movements = result.data || [];
  movements.forEach((m) => {
    const tr = document.createElement('tr');
    const qty = (m.quantity > 0 ? '+' : '') + m.quantity;
    tr.append(cell(new Date(m.createdAt).toLocaleString('es-MX')), cell(m.type), cell(qty, 'r'),
      cell(m.stockAfter, 'r'), cell(m.user), cell(m.note));
    rows.appendChild(tr);
  });
  const empty = document.getElementById('historyEmpty');
  empty.textContent = 'Este producto todavía no tiene movimientos.';
  empty.hidden = movements.length > 0;
  document.getElementById('historyTitle').textContent = 'Historial: ' + select.selectedOptions[0].text.split(' · ')[0];
  const current = select.selectedOptions[0].text.match(/existencia (-?\d+)/);
  stockPill.textContent = 'Existencia actual: ' + (current ? current[1] : '—');
  stockPill.hidden = false;
}

form.addEventListener('submit', async (event) => {
  event.preventDefault();
  clearMessages();
  const value = (id) => document.getElementById(id).value;
  const body = {
    productId: value('productId') === '' ? null : Number(value('productId')),
    quantity: value('quantity') === '' ? null : Number(value('quantity')),
    note: value('note'),
  };
  const result = await apiRequest('/api/v1/inventory/entries', { method: 'POST', body: JSON.stringify(body) });
  if (!result.ok) {
    const error = result.data || { message: 'No se pudo registrar la entrada.' };
    const shown = Object.entries(error.fields || {}).map(([name, msg]) => showFieldError(name, msg));
    if (!shown.includes(true)) {
      const box = document.getElementById('entryError');
      box.textContent = error.message;
      box.hidden = false;
    }
    return;
  }
  const saved = document.getElementById('entrySaved');
  saved.textContent = 'Entrada registrada: ' + result.data.quantity + ' unidades de ' + result.data.product
    + '. Existencia actual: ' + result.data.stockAfter + '.';
  saved.hidden = false;
  document.getElementById('quantity').value = '';
  document.getElementById('note').value = '';
  await loadProducts(body.productId);
  await loadHistory();
});

select.addEventListener('change', () => {
  clearMessages();
  loadHistory();
});

const user = await loadLayout();
if (user) {
  await loadProducts();
}
