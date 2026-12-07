// Menú lateral según el rol del usuario (HU-01 CA1). Los permisos reales se validan en el servidor.
import { apiRequest } from './api.js';

const MENU = [
  { href: '/productos.html', label: 'Productos', roles: ['ADMIN', 'SUPERVISOR'] },
  { href: '/inventario.html', label: 'Inventario', roles: ['ADMIN', 'SUPERVISOR'] },
  { href: '/caja.html', label: 'Caja', roles: ['ADMIN', 'CASHIER'] },
  { href: '/venta.html', label: 'Punto de venta', roles: ['ADMIN', 'CASHIER'] },
  { href: '/cortes.html', label: 'Cortes de caja', roles: ['ADMIN', 'SUPERVISOR'] },
];

const ROLE_LABELS = { ADMIN: 'Administrador', SUPERVISOR: 'Supervisor', CASHIER: 'Cajero' };

export function homeFor(role) {
  return role === 'CASHIER' ? '/caja.html' : '/productos.html';
}

export async function loadLayout() {
  const me = await apiRequest('/api/v1/auth/me');
  if (!me.ok) {
    window.location.href = '/login.html';
    return null;
  }
  const tenant = await apiRequest('/api/v1/tenant/info');
  document.getElementById('businessName').textContent = tenant.data.businessName;
  document.getElementById('userName').textContent = me.data.fullName;
  document.getElementById('userRole').textContent = ROLE_LABELS[me.data.role];
  renderMenu(me.data.role);
  document.getElementById('logoutButton').addEventListener('click', logout);
  return me.data;
}

function renderMenu(role) {
  const nav = document.getElementById('menu');
  MENU.filter((item) => item.roles.includes(role)).forEach((item) => {
    const link = document.createElement('a');
    link.href = item.href;
    link.textContent = item.label;
    if (window.location.pathname === item.href) {
      link.classList.add('active');
    }
    nav.appendChild(link);
  });
}

async function logout() {
  await apiRequest('/api/v1/auth/logout', { method: 'POST' });
  window.location.href = '/login.html';
}
