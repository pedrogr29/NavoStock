// Pantalla de inicio de sesión (HU-01).
import { apiRequest } from './api.js';
import { homeFor } from './layout.js';

const form = document.getElementById('loginForm');
const errorBox = document.getElementById('loginError');

async function loadBusinessName() {
  const tenant = await apiRequest('/api/v1/tenant/info');
  if (tenant.ok) {
    document.getElementById('businessName').textContent = tenant.data.businessName;
    document.title = 'Iniciar sesión · ' + tenant.data.businessName;
  }
}

form.addEventListener('submit', async (event) => {
  event.preventDefault();
  errorBox.hidden = true;
  const body = {
    username: document.getElementById('username').value,
    password: document.getElementById('password').value,
  };
  const result = await apiRequest('/api/v1/auth/login', { method: 'POST', body: JSON.stringify(body) });
  if (result.ok) {
    window.location.href = homeFor(result.data.role);
    return;
  }
  errorBox.textContent = result.data ? result.data.message : 'No se pudo iniciar sesión.';
  errorBox.hidden = false;
});

loadBusinessName();
