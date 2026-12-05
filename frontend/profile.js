/* ---------- Guards ---------- */
const session = getSession();
if (!session) { location.href = 'login.html'; }

function isAdmin() {
  const t = localStorage.getItem('accessToken');
  if (!t) return false;
  const p = decodeJwt(t) || {};
  const roles = p.roles || p.authorities || [];
  return roles.includes('ADMIN');
}

function authHeaders() {
  return {
    'Content-Type': 'application/json',
    'Authorization': `Bearer ${localStorage.getItem('accessToken')}`,
  };
}

function escapeHtml(s) {
  return (s || '').replace(/[&<>"']/g, c =>
    ({ '&':'&amp;','<':'&lt;','>':'&gt;','"':'&quot;',"'":'&#39;' }[c]));
}

/* ---------- Форматирование ---------- */

function ratingClass(v) {
  const n = Number(v) || 0;
  if (n <= 0) return 'r-none';
  if (n < 2) return 'r-1';
  if (n < 3) return 'r-2';
  if (n < 4) return 'r-3';
  if (n < 5) return 'r-4';
  return 'r-5';
}

function verdictInfo(v) {
  return ({
    SUSPICIOUS: ['Подозрительный', 'v-suspicious'],
    NEUTRAL:    ['Обычный',        'v-neutral'],
    TRUSTED:    ['Надёжный',       'v-trusted'],
    UNKNOWN:    ['—',              'v-unknown'],
  })[v] || ['—', 'v-unknown'];
}

/* ---------- Рендер одного элемента ---------- */

function renderItem(item, type) {
  const [vLabel, vClass] = verdictInfo(item.scoreInfo?.verdict);
  const avg = item.commonInfo ? Number(item.commonInfo.averageRating || 0) : 0;
  const avgText = avg > 0 ? avg.toFixed(1) : '0';
  const myRating = item.commonInfo.myRating
    ? `<span class="my-rating">Моя оценка: ${item.commonInfo.myRating}</span>` : '';
  const tagsHtml = (item.commonInfo.tags || [])
    .map(t => `<span class="tag">${escapeHtml(t)}</span>`).join('');

  // Текст комментария — только для типа 'comment'
  const commentHtml = type === 'comment'
    ? `<p class="comment-text">${escapeHtml(item.text)}</p>` : '';

  let hrefHtml = '';
  let actionHtml = '';

  if (type === 'number') {
    hrefHtml = `<a href="number.html?id=${item.commonInfo.id}" class="e164">${escapeHtml(item.commonInfo.e164)}</a>`;
    actionHtml = `<button class="btn btn-outline btn-sm" data-action="delete-number" data-id="${item.commonInfo.id}">Удалить номер</button>`;
  } else if (type === 'rating') {
    hrefHtml = `<a href="number.html?id=${item.commonInfo.id}" class="e164">${escapeHtml(item.commonInfo.e164)}</a>`;
    actionHtml = `<button class="btn btn-outline btn-sm" data-action="delete-rating" data-id="${item.commonInfo.id}">Удалить оценку</button>`;
  } else if (type === 'comment') {
    // У комментария нет commonInfo по умолчанию — enrichComments его добивает.
    // Если номер недоступен (soft-deleted / запрос упал) — показываем numberId серым.
    hrefHtml = item.commonInfo
      ? `<a href="number.html?id=${item.commonInfo.id}" class="e164">${escapeHtml(item.commonInfo.e164)}</a>`
      : `<span class="e164 muted" title="Номер недоступен">${escapeHtml(item.commonInfo.id || '—')}</span>`;
    actionHtml = `<button class="btn btn-outline btn-sm" data-action="delete-comment" data-id="${item.commentId}">Удалить комментарий</button>`;
  }

  return `
    <article class="list-item">
      <div class="item-head">
        ${hrefHtml}
        <span class="rating ${ratingClass(avg)}" title="Средняя оценка">${avgText}</span>
        ${myRating}
        <span class="verdict ${vClass}">${vLabel}</span>
      </div>
      ${tagsHtml ? `<div class="tags">${tagsHtml}</div>` : ''}
      ${commentHtml}
      ${actionHtml ? `<div class="item-actions">${actionHtml}</div>` : ''}
    </article>`;
}

/* ---------- Обогащение комментариев данными номера ---------- */

/**
 * CommentResponse содержит только numberId. Дотягиваем данные номера
 * (e164, averageRating, verdict, myRating, tags) индивидуальными запросами.
 * Уникальные numberId — дедупликация, чтобы не дёргать один и тот же номер N раз.
 * Если номер недоступен (soft-deleted / 404 / сеть) — commonInfo = null,
 * и renderItem покажет numberId как fallback.
 */
async function enrichComments(comments) {
  const ids = [...new Set(comments.map(c => c.numberId).filter(Boolean))];
  const map = new Map();

  await Promise.all(ids.map(async id => {
    try {
      const r = await fetch(`/api/numbers/${encodeURIComponent(id)}`, {
        headers: authHeaders(),
      });
      if (r.ok) map.set(id, await r.json());
    } catch { /* номер удалён/недоступен — fallback на numberId */ }
  }));

  return comments.map(c => {
    const n = map.get(c.numberId);
    return {
      ...c,
      commentId: c.commentId || c.id,
      commonInfo: n ? { id: n.commonInfo.id, e164: n.commonInfo.e164, averageRating: n.commonInfo.averageRating } : null,
      scoreInfo:  n ? { verdict: n.scoreInfo.verdict } : null,
      myRating:   n?.commonInfo.myRating ?? null,
      tags:       n?.commonInfo.tags || [],
    };
  });
}

/* ---------- Загрузка профиля и списков ---------- */

async function loadProfile() {
  const resp = await fetch('/api/profile/me', { headers: authHeaders() });
  if (resp.status === 401) { clearSession(); location.href = 'login.html'; return; }
  if (!resp.ok) { showToast('Не удалось загрузить профиль', 'error'); return; }
  const p = await resp.json();

  document.getElementById('displayNameView').textContent = p.displayName || '—';
  document.getElementById('avatarUrlView').textContent  = p.avatarUrl   || '—';
  document.getElementById('bioView').textContent        = p.bio         || '—';

  const av = document.getElementById('avatarView');
  av.innerHTML = p.avatarUrl
    ? `<img src="${escapeHtml(p.avatarUrl)}" alt="">`
    : (p.displayName || p.username || '?').charAt(0).toUpperCase();

  document.getElementById('editNameCurrent').value = p.displayName || '';
  document.getElementById('editNameInput').value   = p.displayName || '';
  document.getElementById('editAvatarInput').value = p.avatarUrl   || '';
  document.getElementById('editBioInput').value    = p.bio         || '';
}

async function loadList(url, containerId, countId, type) {
  const resp = await fetch(url, { headers: authHeaders() });
  const box = document.getElementById(containerId);
  const count = document.getElementById(countId);
  if (!resp.ok) { box.innerHTML = '<div class="empty">Не удалось загрузить</div>'; return; }

  const data = await resp.json();
  let items = data.items || data.numbers || data || [];

  if (type === 'comment') {
    items = await enrichComments(items);
  }

  count.textContent = items.length;
  box.innerHTML = items.length
    ? items.map(i => renderItem(i, type)).join('')
    : '<div class="empty">Пока пусто</div>';
}

/* ---------- PROF-2: редактирование ---------- */

async function patchProfile(body) {
  const resp = await fetch('/api/profile/me', {
    method: 'PATCH', headers: authHeaders(), body: JSON.stringify(body),
  });
  if (!resp.ok) { showToast('Не удалось сохранить изменения', 'error'); return false; }
  showToast('Изменения сохранены', 'success');
  await loadProfile();
  return true;
}

document.querySelectorAll('[data-edit]').forEach(btn => {
  btn.addEventListener('click', () => {
    const map = { name: 'editNameDialog', avatar: 'editAvatarDialog', bio: 'editBioDialog' };
    document.getElementById(map[btn.dataset.edit]).showModal();
  });
});

document.querySelectorAll('dialog [data-close]').forEach(b =>
  b.addEventListener('click', () => b.closest('dialog').close()));

document.getElementById('editNameForm').addEventListener('submit', async e => {
  e.preventDefault();
  const val = document.getElementById('editNameInput').value.trim();
  if (!val) return;
  if (await patchProfile({ displayName: val })) {
    localStorage.setItem('displayName', val);
    e.target.closest('dialog').close();
  }
});

document.getElementById('editAvatarForm').addEventListener('submit', async e => {
  e.preventDefault();
  const val = document.getElementById('editAvatarInput').value.trim();
  if (await patchProfile({ avatarUrl: val || null })) e.target.closest('dialog').close();
});

document.getElementById('editBioForm').addEventListener('submit', async e => {
  e.preventDefault();
  const val = document.getElementById('editBioInput').value.trim();
  if (await patchProfile({ bio: val || null })) e.target.closest('dialog').close();
});

/* ---------- PROF-3: удаление профиля ---------- */

const dangerZone = document.getElementById('dangerZone');
const deleteBtn  = document.getElementById('deleteProfileBtn');
const deleteDialog = document.getElementById('deleteProfileDialog');

// ADMIN не может удалить свой профиль — кнопка скрыта
if (!isAdmin()) dangerZone.hidden = false;

deleteBtn.addEventListener('click', () => deleteDialog.showModal());

document.getElementById('deleteProfileForm').addEventListener('submit', async e => {
  e.preventDefault();
  const password = document.getElementById('deletePassword').value;
  const resp = await fetch('/api/user/me', {
    method: 'DELETE',
    headers: authHeaders(),
    body: JSON.stringify({ password }),
  });

  if (resp.status === 401 || resp.status === 403) {
    showToast('Неверный пароль', 'error');
    return;
  }
  if (!resp.ok) { showToast('Не удалось удалить профиль', 'error'); return; }

  clearSession();
  location.href = 'index.html';
  showToast('Ваш аккаунт удалён', 'success', 5000);
});

/* ---------- Удаление из списков ---------- */

document.addEventListener('click', async e => {
  const btn = e.target.closest('[data-action]');
  if (!btn) return;
  const { action, id } = btn.dataset;

  const endpoints = {
    'delete-number':  `/api/numbers/${id}`,
    'delete-rating':  `/api/numbers/${id}/ratings/me`,
    'delete-comment': `/api/comments/${id}`,
  };
  const confirmMsg = {
    'delete-number':  'Удалить номер из базы?',
    'delete-rating':  'Удалить свою оценку?',
    'delete-comment': 'Удалить комментарий?',
  };
  if (!endpoints[action] || !confirm(confirmMsg[action])) return;

  const resp = await fetch(endpoints[action], { method: 'DELETE', headers: authHeaders() });
  if (!resp.ok && resp.status !== 204) { showToast('Не удалось удалить', 'error'); return; }

  showToast('Удалено', 'success');
  btn.closest('.list-item').remove();
});

/* ---------- Init ---------- */

loadProfile();
loadList('/api/numbers/by-user',         'numbersList',  'numbersCount',  'number');
loadList('/api/numbers/ratings/by-user', 'ratingsList',  'ratingsCount',  'rating');
loadList('/api/comments/by-user',        'commentsList', 'commentsCount', 'comment');