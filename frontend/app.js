const NAV = [
  { href: 'index.html',       label: 'Главная' },
  { href: 'profile.html',     label: 'Мой профиль' },
  { href: 'admin-users.html', label: 'Пользователи. Администрирование' },
  { href: 'admin-tags.html',  label: 'Теги. Администрирование' },
];

function getCurrentPage() {
  return location.pathname.split('/').pop() || 'index.html';
}

/* ---------- JWT ---------- */

function decodeJwt(token) {
  try {
    const b64 = token.split('.')[1].replace(/-/g, '+').replace(/_/g, '/');
    const json = decodeURIComponent(
      atob(b64).split('').map(c => '%' + ('00' + c.charCodeAt(0).toString(16)).slice(-2)).join('')
    );
    return JSON.parse(json);
  } catch { return null; }
}

/**
 * Возвращает { token, userId, username } или null.
 * Токен считается невалидным, если отсутствует или exp в прошлом.
 */
function getSession() {
  const token = localStorage.getItem('accessToken');
  if (!token) return null;
  const p = decodeJwt(token);
  if (!p || !p.exp) return null;
  if (p.exp * 1000 < Date.now()) { clearSession(); return null; }
  return {
    token,
    userId: p.sub || p.userId || null,
    username: p.preferred_username || p.username || null
  };
}

function getRoles() {
  const t = localStorage.getItem('accessToken');
  if (!t) return [];
  const p = decodeJwt(t) || {};
  return p.roles || p.authorities || [];
}

function isAdmin() {
  return getRoles().includes('ADMIN');
}

function isAuthenticated() {
  return getSession() !== null;
}

function clearSession() {
  localStorage.removeItem('accessToken');
  localStorage.removeItem('username');
  localStorage.removeItem('displayName');
  localStorage.removeItem('avatarUrl');
}

/* ---------- Toast ---------- */

function toastContainer() {
  let c = document.getElementById('toastContainer');
  if (!c) {
    c = document.createElement('div');
    c.id = 'toastContainer';
    c.className = 'toast-container';
    document.body.appendChild(c);
  }
  return c;
}

function showToast(message, type = 'info', duration = 4000) {
  const el = document.createElement('div');
  el.className = `toast toast-${type}`;
  el.textContent = message;
  toastContainer().appendChild(el);
  setTimeout(() => el.remove(), duration);
}

/* ---------- Header ---------- */

function renderHeader() {
  const page = getCurrentPage();
  const authenticated = isAuthenticated();
  const admin = isAdmin();

  // Фильтрация пунктов меню по правам
  const visibleNav = NAV.filter(item => {
    if (item.href === 'profile.html') {
      return authenticated;                       // «Мой профиль» — только авторизованным
    }
    if (item.href === 'admin-users.html' || item.href === 'admin-tags.html') {
      return admin;                               // админ-страницы — только ADMIN
    }
    return true;                                  // «Главная» — всем
  });

  const links = visibleNav.map(i => {
    const active = i.href === page ? ' active' : '';
    return `<a href="${i.href}" class="nav-link${active}">${i.label}</a>`;
  }).join('');

  const header = document.createElement('header');
  header.className = 'header';
  header.innerHTML = `
    <nav class="nav-left">${links}</nav>
    <div class="nav-right">
      <div id="authGuest" class="auth-guest" hidden>
        <a href="login.html" class="btn btn-outline">Войти</a>
        <a href="register.html" class="btn btn-primary">Зарегистрироваться</a>
      </div>
      <div id="authUser" class="auth-user" hidden>
        <a href="profile.html" class="user-link" title="Перейти в профиль">
          <span class="avatar" id="userAvatar">U</span>
          <span class="user-name" id="userName">username</span>
        </a>
        <button type="button" class="btn btn-outline" id="logoutBtn">Выйти</button>
      </div>
    </div>
  `;
  document.body.prepend(header);

  applyAuthState();
  document.getElementById('logoutBtn').addEventListener('click', logout);
}

function applyAuthState() {
  const s = getSession();
  const guest = document.getElementById('authGuest');
  const user = document.getElementById('authUser');
  if (!guest || !user) return;

  if (s) {
    guest.hidden = true;
    user.hidden = false;
    document.getElementById('userName').textContent = localStorage.getItem("displayName") || 'user';
    const avatar = document.getElementById('userAvatar');
    const url = localStorage.getItem('avatarUrl');
    if (url) avatar.innerHTML = `<img src="${url}" alt="">`;
    else avatar.textContent = (s.username || 'U').charAt(0).toUpperCase();
  } else {
    guest.hidden = false;
    user.hidden = true;
  }
}

function logout() {
  clearSession();
  location.href = 'index.html';
}

document.addEventListener('DOMContentLoaded', renderHeader);