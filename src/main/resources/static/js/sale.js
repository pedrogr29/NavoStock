// Punto de venta: carrito, escaneo, cobro en efectivo y cambio (HU-03).
import { apiRequest, formatMoney } from './api.js';
import { loadLayout } from './layout.js';

const cart = new Map();
const scanInput = document.getElementById('scan');
const searchInput = document.getElementById('search');
const receivedInput = document.getElementById('received');
let searchTimer = null;

function cartTotal() {
  let total = 0;
  cart.forEach((line) => { total += Number(line.product.salePrice) * line.quantity; });
  return Math.round(total * 100) / 100;
}

function setScanError(message) {
  const field = document.getElementById('scanField');
  field.classList.toggle('error', Boolean(message));
  field.querySelector('.msg')?.remove();
  if (message) {
    const msg = document.createElement('span');
    msg.className = 'msg';
    msg.textContent = message;
    field.appendChild(msg);
  }
}

function addToCart(product) {
  const line = cart.get(product.id);
  if (line) {
    line.quantity += 1;
  } else {
    cart.set(product.id, { product, quantity: 1 });
  }
  renderCart();
}

function changeQuantity(productId, delta) {
  const line = cart.get(productId);
  line.quantity += delta;
  if (line.quantity <= 0) {
    cart.delete(productId);
  }
  renderCart();
}

function button(text, title, onClick) {
  const b = document.createElement('button');
  b.type = 'button';
  b.className = 'qty-btn';
  b.textContent = text;
  b.title = title;
  b.addEventListener('click', onClick);
  return b;
}

function cartRow(line) {
  const { product, quantity } = line;
  const tr = document.createElement('tr');
  const cells = [product.name, formatMoney(product.salePrice), null, formatMoney(product.salePrice * quantity), null];
  cells.forEach((text, i) => {
    const td = document.createElement('td');
    if (i === 1 || i === 3) td.className = 'r';
    if (i === 2) {
      td.className = 'c qty';
      td.append(button('−', 'Quitar uno', () => changeQuantity(product.id, -1)),
        Object.assign(document.createElement('span'), { textContent: quantity }),
        button('+', 'Agregar uno', () => changeQuantity(product.id, 1)));
    } else if (i === 4) {
      td.className = 'r';
      td.append(button('✕', 'Quitar del carrito', () => changeQuantity(product.id, -quantity)));
    } else {
      td.textContent = text;
    }
    tr.appendChild(td);
  });
  return tr;
}

function renderCart() {
  const rows = document.getElementById('cartRows');
  rows.replaceChildren(...[...cart.values()].map(cartRow));
  document.getElementById('cartEmpty').hidden = cart.size > 0;
  document.getElementById('cartTotal').textContent = formatMoney(cartTotal());
  renderChange();
}

function renderChange() {
  const received = Number(receivedInput.value || 0);
  const diff = Math.round((received - cartTotal()) * 100) / 100;
  document.getElementById('changeLabel').textContent = diff < 0 ? 'Falta' : 'Cambio';
  document.getElementById('changeAmount').textContent = formatMoney(Math.abs(diff));
}

async function scan(event) {
  if (event.key !== 'Enter') return;
  event.preventDefault();
  const code = scanInput.value.trim();
  if (!code) return;
  const result = await apiRequest('/api/v1/products/barcode/' + encodeURIComponent(code));
  if (result.ok) {
    setScanError(null);
    addToCart(result.data);
  } else {
    setScanError(result.data?.message || 'Producto no encontrado.');
  }
  scanInput.value = '';
  scanInput.focus();
}

async function search() {
  const box = document.getElementById('searchResults');
  const text = searchInput.value.trim();
  if (text.length < 2) {
    box.hidden = true;
    return;
  }
  const result = await apiRequest('/api/v1/products/search?q=' + encodeURIComponent(text));
  box.replaceChildren();
  (result.data || []).forEach((product) => {
    const item = document.createElement('button');
    item.type = 'button';
    item.className = 'result';
    item.textContent = product.name + ' · ' + formatMoney(product.salePrice);
    item.addEventListener('click', () => {
      addToCart(product);
      searchInput.value = '';
      box.hidden = true;
      scanInput.focus();
    });
    box.appendChild(item);
  });
  if (!box.children.length) {
    box.textContent = 'Sin resultados.';
  }
  box.hidden = false;
}

async function charge() {
  const errorBox = document.getElementById('saleError');
  errorBox.hidden = true;
  const body = {
    items: [...cart.values()].map((line) => ({ productId: line.product.id, quantity: line.quantity })),
    amountReceived: receivedInput.value === '' ? null : receivedInput.value,
  };
  const result = await apiRequest('/api/v1/sales', { method: 'POST', body: JSON.stringify(body) });
  if (!result.ok) {
    const error = result.data || {};
    const fieldMessage = error.fields && Object.values(error.fields)[0];
    errorBox.textContent = fieldMessage || error.message || 'No se pudo registrar la venta.';
    errorBox.hidden = false;
    return;
  }
  showDone(result.data);
}

function showDone(ticket) {
  document.getElementById('payPanel').hidden = true;
  document.getElementById('donePanel').hidden = false;
  document.getElementById('saleDone').textContent = 'Venta ' + ticket.folio + ' registrada por ' + formatMoney(ticket.total) + '.';
  document.getElementById('doneChange').textContent = formatMoney(ticket.change);
  document.getElementById('printLink').href = '/ticket.html?folio=' + encodeURIComponent(ticket.folio);
}

function newSale() {
  cart.clear();
  receivedInput.value = '';
  document.getElementById('payPanel').hidden = false;
  document.getElementById('donePanel').hidden = true;
  renderCart();
  scanInput.focus();
}

document.getElementById('scanForm').addEventListener('submit', (event) => event.preventDefault());
scanInput.addEventListener('keydown', scan);
searchInput.addEventListener('input', () => {
  clearTimeout(searchTimer);
  searchTimer = setTimeout(search, 250);
});
receivedInput.addEventListener('input', renderChange);
document.getElementById('chargeButton').addEventListener('click', charge);
document.getElementById('newSaleButton').addEventListener('click', newSale);
document.getElementById('reprintForm').addEventListener('submit', (event) => {
  event.preventDefault();
  const folio = document.getElementById('reprintFolio').value.trim();
  if (folio) {
    window.open('/ticket.html?folio=' + encodeURIComponent(folio) + '&reimpresion=1', '_blank');
  }
});

const user = await loadLayout();
if (user) {
  const current = await apiRequest('/api/v1/cash-sessions/current');
  document.getElementById('noCashWarning').hidden = current.status === 200;
  renderCart();
}
