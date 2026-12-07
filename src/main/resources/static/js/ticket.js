// Ticket imprimible de 58 u 80 mm y reimpresión por folio (HU-07).
import { apiRequest, formatMoney } from './api.js';

const params = new URLSearchParams(window.location.search);
const folio = params.get('folio') || '';
const isReprint = params.get('reimpresion') === '1';

function text(id, value) {
  document.getElementById(id).textContent = value;
}

function applyWidth(widthMm) {
  const ticket = document.getElementById('ticket');
  ticket.classList.remove('w58', 'w80');
  ticket.classList.add('w' + widthMm);
  document.getElementById('pageSize').textContent = '@page { size: ' + widthMm + 'mm auto; margin: 0; }';
  document.getElementById('ticketWidth').value = String(widthMm);
}

function itemRow(item) {
  const tr = document.createElement('tr');
  [String(item.quantity), item.product + ' (' + formatMoney(item.unitPrice) + ')', formatMoney(item.subtotal)]
    .forEach((value, i) => {
      const td = document.createElement('td');
      td.textContent = value;
      if (i === 2) td.className = 'r';
      tr.appendChild(td);
    });
  return tr;
}

function render(ticket) {
  text('tBusiness', ticket.businessName);
  text('tFolio', ticket.folio);
  text('tDate', new Date(ticket.createdAt).toLocaleString('es-MX'));
  text('tCashier', ticket.cashier);
  text('tTotal', formatMoney(ticket.total));
  text('tPayment', ticket.paymentMethod);
  text('tReceived', formatMoney(ticket.amountReceived));
  text('tChange', formatMoney(ticket.change));
  document.getElementById('tItems').replaceChildren(...ticket.items.map(itemRow));
  document.getElementById('tReprint').hidden = !ticket.reprint;
  applyWidth(ticket.ticketWidthMm);
  document.getElementById('ticket').hidden = false;
  document.getElementById('printButton').disabled = false;
}

async function changeWidth(event) {
  const result = await apiRequest('/api/v1/settings/ticket', {
    method: 'PUT', body: JSON.stringify({ ticketWidthMm: Number(event.target.value) }),
  });
  if (result.ok) {
    applyWidth(result.data.ticketWidthMm);
  }
}

async function load() {
  const me = await apiRequest('/api/v1/auth/me');
  if (!me.ok) {
    window.location.href = '/login.html';
    return;
  }
  document.getElementById('widthField').hidden = me.data.role !== 'ADMIN';
  const path = '/api/v1/sales/' + encodeURIComponent(folio) + (isReprint ? '/reprint' : '');
  const result = await apiRequest(path, { method: isReprint ? 'POST' : 'GET' });
  if (!result.ok) {
    const box = document.getElementById('ticketError');
    box.textContent = result.data?.message || 'No se pudo cargar el ticket.';
    box.hidden = false;
    return;
  }
  render(result.data);
}

document.getElementById('printButton').addEventListener('click', () => window.print());
document.getElementById('ticketWidth').addEventListener('change', changeWidth);
await load();
