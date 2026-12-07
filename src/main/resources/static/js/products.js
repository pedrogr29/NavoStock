// Catálogo, registro (HU-02), edición y activación de productos (HU-12).
import { apiRequest, formatMoney } from './api.js';
import { loadLayout } from './layout.js';

const form = document.getElementById('productForm');
const warning = document.getElementById('belowCostWarning');
let editingId = null;
let isAdmin = false;

function cell(text, className) {
  const td = document.createElement('td');
  td.textContent = text;
  if (className) {
    td.className = className;
  }
  return td;
}

function statusCell(product) {
  const td = document.createElement('td');
  const pill = document.createElement('span');
  if (!product.active) {
    pill.className = 'pill off';
    pill.textContent = 'Desactivado';
  } else {
    pill.className = product.lowStock ? 'pill low' : 'pill';
    pill.textContent = product.lowStock ? 'Existencia baja' : 'Activo';
  }
  td.appendChild(pill);
  return td;
}

function actionButton(text, onClick) {
  const b = document.createElement('button');
  b.type = 'button';
  b.className = 'btn small';
  b.textContent = text;
  b.addEventListener('click', onClick);
  return b;
}

function actionsCell(product) {
  const td = document.createElement('td');
  td.className = 'r actions';
  td.append(actionButton('Editar', () => startEdit(product)),
    actionButton(product.active ? 'Desactivar' : 'Activar', () => changeStatus(product)));
  return td;
}

function startEdit(product) {
  clearMessages();
  editingId = product.id;
  const set = (id, value) => { document.getElementById(id).value = value ?? ''; };
  set('name', product.name);
  set('barcode', product.barcode);
  set('categoryId', product.categoryId);
  set('unitOfMeasure', product.unitOfMeasureCode);
  set('purchasePrice', product.purchasePrice);
  set('salePrice', product.salePrice);
  set('minStock', product.minStock);
  document.getElementById('formTitle').textContent = 'Editar producto';
  document.getElementById('saveButton').textContent = 'Guardar cambios';
  document.getElementById('cancelEdit').hidden = false;
  document.getElementById('name').focus();
}

function stopEdit() {
  editingId = null;
  form.reset();
  document.getElementById('formTitle').textContent = 'Nuevo producto';
  document.getElementById('saveButton').textContent = 'Guardar producto';
  document.getElementById('cancelEdit').hidden = true;
}

async function changeStatus(product) {
  clearMessages();
  const result = await apiRequest('/api/v1/products/' + product.id + '/status', {
    method: 'PATCH', body: JSON.stringify({ active: !product.active }),
  });
  const box = document.getElementById(result.ok ? 'productSaved' : 'productError');
  box.textContent = result.ok
    ? 'Producto ' + (result.data.active ? 'activado: ' : 'desactivado: ') + result.data.name + '.'
    : (result.data?.message || 'No se pudo cambiar el estado.');
  box.hidden = false;
  await loadProducts();
}

async function loadProducts() {
  const result = await apiRequest('/api/v1/products');
  const rows = document.getElementById('productRows');
  rows.replaceChildren();
  result.data.forEach((product) => {
    const tr = document.createElement('tr');
    tr.append(cell(product.name), cell(product.barcode), cell(product.category),
      cell(formatMoney(product.salePrice), 'r'), cell(product.stock, 'r'), statusCell(product));
    if (isAdmin) {
      tr.appendChild(actionsCell(product));
    }
    rows.appendChild(tr);
  });
  document.getElementById('emptyState').hidden = result.data.length > 0;
  const count = result.data.length;
  document.getElementById('productCount').textContent = count + (count === 1 ? ' producto' : ' productos');
}

async function loadCategories() {
  const result = await apiRequest('/api/v1/categories');
  const select = document.getElementById('categoryId');
  result.data.forEach((category) => select.add(new Option(category.name, category.id)));
}

function readForm(confirmBelowCost) {
  const value = (id) => document.getElementById(id).value;
  return {
    name: value('name'),
    barcode: value('barcode'),
    categoryId: Number(value('categoryId')),
    unitOfMeasure: value('unitOfMeasure'),
    purchasePrice: value('purchasePrice') === '' ? null : value('purchasePrice'),
    salePrice: value('salePrice') === '' ? null : value('salePrice'),
    minStock: value('minStock') === '' ? null : Number(value('minStock')),
    confirmBelowCost,
  };
}

function clearMessages() {
  form.querySelectorAll('.field').forEach((field) => {
    field.classList.remove('error');
    field.querySelector('.msg')?.remove();
  });
  ['productSaved', 'productError'].forEach((id) => { document.getElementById(id).hidden = true; });
  warning.hidden = true;
}

function showFieldError(name, message) {
  const field = form.querySelector('[data-field="' + name + '"]');
  if (!field) {
    return;
  }
  field.classList.add('error');
  const msg = document.createElement('span');
  msg.className = 'msg';
  msg.textContent = message;
  field.appendChild(msg);
}

function handleError(result) {
  const error = result.data || { message: 'No se pudo guardar el producto.' };
  if (error.code === 'PRICE_BELOW_COST') {
    document.getElementById('belowCostMessage').textContent = error.message;
    warning.hidden = false;
  } else if (error.code === 'BARCODE_DUPLICATED') {
    showFieldError('barcode', error.message);
  } else if (error.code === 'VALIDATION_ERROR') {
    Object.entries(error.fields).forEach(([name, message]) => showFieldError(name, message));
  } else {
    const box = document.getElementById('productError');
    box.textContent = error.message;
    box.hidden = false;
  }
}

async function save(confirmBelowCost) {
  clearMessages();
  const editing = editingId !== null;
  const result = await apiRequest(editing ? '/api/v1/products/' + editingId : '/api/v1/products', {
    method: editing ? 'PUT' : 'POST', body: JSON.stringify(readForm(confirmBelowCost)),
  });
  if (!result.ok) {
    handleError(result);
    return;
  }
  stopEdit();
  const saved = document.getElementById('productSaved');
  saved.textContent = editing
    ? 'Cambios guardados: ' + result.data.name + '. Las ventas nuevas usan el precio ' + formatMoney(result.data.salePrice) + '.'
    : 'Producto registrado: ' + result.data.name + '. Su existencia inicial es 0.';
  saved.hidden = false;
  await loadProducts();
}

form.addEventListener('submit', (event) => {
  event.preventDefault();
  save(false);
});
document.getElementById('confirmBelowCost').addEventListener('click', () => save(true));
document.getElementById('cancelEdit').addEventListener('click', () => {
  clearMessages();
  stopEdit();
});

const user = await loadLayout();
if (user) {
  isAdmin = user.role === 'ADMIN';
  document.getElementById('productPanel').hidden = !isAdmin;
  document.querySelectorAll('.admin-only').forEach((el) => { el.hidden = !isAdmin; });
  await Promise.all([loadProducts(), loadCategories()]);
}
