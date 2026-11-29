/* ---------- Утилиты ---------- */
const escapeHtml = (s) => (s || '').replace(/[&<>"']/g, c =>
  ({ '&':'&amp;','<':'&lt;','>':'&gt;','"':'&quot;',"'":'&#39;' }[c]));

function jsonHeaders() {
  return {
    'Content-Type': 'application/json',
    ...(localStorage.getItem('accessToken')
      ? { 'Authorization': `Bearer ${localStorage.getItem('accessToken')}` } : {}),
  };
}

function authHeaders() {
  const t = localStorage.getItem('accessToken');
  return t ? { 'Authorization': `Bearer ${t}` } : {};
}

function currentUserId() {
  const t = localStorage.getItem('accessToken');
  if (!t) return null;
  return (decodeJwt(t) || {}).sub || null;
}

/* ---------- Состояние ---------- */
let users = [];
let currentPage = 0;
const PAGE_SIZE = 20;
let totalPages = 1;
let editingUserId = null;

/* ---------- Загрузка ---------- */

async function loadUsers() {
  document.getElementById('usersLoading').hidden = false;
  document.getElementById('usersTableWrap').hidden = true;
  document.getElementById('usersPagination').hidden = true;
  document.getElementById('usersError').hidden = true;

  try {
    const params = new URLSearchParams({ page: currentPage, size: PAGE_SIZE });
    const resp = await fetch('/api/v1/admin/users?' + params, { headers: authHeaders() });

    if (resp.status === 403) {
      document.getElementById('usersError').textContent = 'Недостаточно прав (требуется ADMIN)';
      document.getElementById('usersError').hidden = false;
      document.getElementById('usersLoading').hidden = true;
      return;
    }
    if (!resp.ok) throw new Error();

    const data = await resp.json();
    users = data.items || data || [];
    totalPages = data.totalPages || 1;
    renderUsers();
  } catch {
    // MOCK для разработки без бэкенда
    users = MOCK_USERS;
    totalPages = 1;
    renderUsers();
  }
}

/* ---------- Рендер таблицы ---------- */

function statusBadge(status) {
  const map = {
    ACTIVE:  ['ACTIVE',  'status-active'],
    BLOCKED: ['BLOCKED', 'status-blocked'],
    DELETED: ['DELETED', 'status-deleted'],
  };
  const [label, cls] = map[status] || ['—', 'status-unknown'];
  return `<span class="status-badge ${cls}">${label}</span>`;
}

function renderUsers() {
  const body = document.getElementById('usersBody');
  body.innerHTML = users.length
    ? users.map(u => {
        const id = u.userId || u.id;
        const displayName = u.displayName || u.username || '—';
        const username = u.username || '—';
        const email = u.email || '—';
        const status = u.status || '—';

        let blockBtn = '';
        if (status === 'ACTIVE') {
          blockBtn = `<button class="btn btn-outline btn-sm" data-action="block" data-id="${id}">Заблокировать</button>`;
        } else if (status === 'BLOCKED') {
          blockBtn = `<button class="btn btn-outline btn-sm" data-action="unblock" data-id="${id}">Разблокировать</button>`;
        }

        const rolesBtn = status !== 'DELETED'
          ? `<button class="btn btn-outline btn-sm" data-action="roles" data-id="${id}">Изменить роли</button>`
          : '';

        return `
          <tr>
            <td class="mono">${escapeHtml(id)}</td>
            <td>${escapeHtml(displayName)}</td>
            <td>${escapeHtml(username)}</td>
            <td>${escapeHtml(email)}</td>
            <td>${statusBadge(status)}</td>
            <td class="actions-cell">${blockBtn} ${rolesBtn}</td>
          </tr>`;
      }).join('')
    : '<tr><td colspan="6" class="empty">Пользователи не найдены</td></tr>';

  document.getElementById('usersLoading').hidden = true;
  document.getElementById('usersTableWrap').hidden = false;

  const pag = document.getElementById('usersPagination');
  pag.hidden = totalPages <= 1;
  document.getElementById('usersPageInfo').textContent = `Страница ${currentPage + 1} из ${totalPages}`;
  document.getElementById('usersPrev').disabled = currentPage === 0;
  document.getElementById('usersNext').disabled = currentPage >= totalPages - 1;
}

/* ---------- ADM-1: блокировка/разблокировка ---------- */

document.getElementById('usersBody').addEventListener('click', async (e) => {
  const btn = e.target.closest('[data-action]');
  if (!btn) return;
  const { action, id } = btn.dataset;

  if (action === 'block' || action === 'unblock') {
    const verb = action === 'block' ? 'заблокировать' : 'разблокировать';
    if (!confirm(`Вы уверены, что хотите ${verb} этого пользователя?`)) return;

    btn.disabled = true;
    try {
      const resp = await fetch(`/api/v1/admin/users/${encodeURIComponent(id)}/${action}`, {
        method: 'POST', headers: authHeaders(),
      });
      if (resp.status === 403) { showToast('Недостаточно прав', 'error'); return; }
      if (!resp.ok) { showToast('Не удалось изменить статус', 'error'); return; }
      showToast(action === 'block' ? 'Пользователь заблокирован' : 'Пользователь разблокирован', 'success');
      await loadUsers();
    } finally {
      btn.disabled = false;
    }
  } else if (action === 'roles') {
    openRoleDialog(id);
  }
});

/* ---------- ADM-2: изменение роли ---------- */

function openRoleDialog(userId) {
  const u = users.find(x => (x.userId || x.id) === userId);
  if (!u) return;
  editingUserId = userId;

  document.getElementById('roleUserId').textContent      = userId;
  document.getElementById('roleDisplayName').textContent = u.displayName || '—';
  document.getElementById('roleUsername').textContent    = u.username || '—';
  document.getElementById('roleEmail').textContent       = u.email || '—';

  // Текущая роль: u.role (single) или u.roles[0]
  const currentRole = u.role || (Array.isArray(u.roles) ? u.roles[0] : 'USER');
  document.querySelectorAll('input[name="newRole"]').forEach(r => {
    r.checked = r.value === currentRole;
  });

  document.getElementById('roleError').hidden = true;
  document.getElementById('roleDialog').showModal();
}

document.getElementById('roleForm').addEventListener('submit', async (e) => {
  e.preventDefault();
  const errBox = document.getElementById('roleError');
  errBox.hidden = true;

  const selected = document.querySelector('input[name="newRole"]:checked');
  if (!selected) { errBox.textContent = 'Выберите роль'; errBox.hidden = false; return; }

  const newRole = selected.value;

  // Клиентская проверка «снять с себя роль» (ADM-2)
  if (editingUserId === currentUserId() && newRole !== 'ADMIN') {
    errBox.textContent = 'Вы не можете снять роль администратора с самого себя';
    errBox.hidden = false;
    return;
  }

  const resp = await fetch(`/api/v1/admin/users/${encodeURIComponent(editingUserId)}/roles`, {
    method: 'PUT',
    headers: jsonHeaders(),
    body: JSON.stringify({ role: newRole }),
  });

  if (resp.status === 403) {
    errBox.textContent = 'Недостаточно прав';
    errBox.hidden = false;
    return;
  }
  if (resp.status === 409) {
    // self-demotion / last-admin (серверная проверка)
    const data = await resp.json().catch(() => ({}));
    errBox.textContent = data.detail || 'Нельзя изменить роль: конфликт';
    errBox.hidden = false;
    return;
  }
  if (!resp.ok) {
    errBox.textContent = 'Не удалось сохранить роль';
    errBox.hidden = false;
    return;
  }

  showToast('Роль обновлена', 'success');
  document.getElementById('roleDialog').close();
  await loadUsers();
});

/* ---------- Пагинация ---------- */

document.getElementById('usersPrev').addEventListener('click', () => {
  if (currentPage > 0) { currentPage--; loadUsers(); }
});
document.getElementById('usersNext').addEventListener('click', () => {
  if (currentPage < totalPages - 1) { currentPage++; loadUsers(); }
});

/* ---------- Закрытие диалогов ---------- */
document.querySelectorAll('dialog [data-close]').forEach(b =>
  b.addEventListener('click', () => b.closest('dialog').close()));

/* ---------- MOCK (удалить после подключения бэкенда) ---------- */
const MOCK_USERS = [
  { userId: '11111111-1111-1111-1111-111111111111', displayName: 'Иван Петров',  username: 'ivan_p',   email: 'ivan@example.com',   status: 'ACTIVE',  role: 'USER' },
  { userId: '22222222-2222-2222-2222-222222222222', displayName: 'Анна Смирнова', username: 'anna_s',  email: 'anna@example.com',   status: 'ACTIVE',  role: 'MODERATOR' },
  { userId: '33333333-3333-3333-3333-333333333333', displayName: 'Мария Козлова', username: 'maria_k', email: 'maria@example.com',  status: 'BLOCKED', role: 'USER' },
  { userId: '44444444-4444-4444-4444-444444444444', displayName: 'Пётр Иванов',   username: 'petr_i',  email: 'petr@example.com',   status: 'DELETED', role: 'USER' },
];

/* ---------- Init ---------- */
loadUsers();