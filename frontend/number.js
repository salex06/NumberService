/* ---------- Утилиты (пока дублируются; со временем — в app.js) ---------- */
const escapeHtml = (s) => (s || '').replace(/[&<>"']/g, c =>
  ({ '&':'&amp;','<':'&lt;','>':'&gt;','"':'&quot;',"'":'&#39;' }[c]));

function verdictInfo(v) {
  return ({
    SUSPICIOUS: ['Подозрительный', 'v-suspicious'],
    NEUTRAL:    ['Нейтральный',    'v-neutral'],
    TRUSTED:    ['Полезный',       'v-trusted'],
    UNKNOWN:    ['Неизвестно',     'v-unknown'],
  })[v] || ['Неизвестно', 'v-unknown'];
}

function typeLabel(t) {
  return ({
    MOBILE: 'Мобильный', FIXED: 'Стационарный', VOIP: 'VoIP',
    TOLL_FREE: 'Toll free', PREMIUM: 'Премиум', SHORT_CODE: 'Short code',
    PERSONAL: 'Персональный', UNKNOWN: 'Неизвестно',
  })[t] || 'Неизвестно';
}

function authHeaders() {
  const t = localStorage.getItem('accessToken');
  return t ? { 'Authorization': `Bearer ${t}` } : {};
}

function jsonHeaders() {
  return { 'Content-Type': 'application/json', ...authHeaders() };
}

function fmtDate(iso) {
  if (!iso) return '—';
  const d = new Date(iso);
  return isNaN(d) ? '—' : d.toLocaleString();
}

/* ---------- Роли ---------- */
function hasRole(role) {
  const t = localStorage.getItem('accessToken');
  if (!t) return false;
  const p = decodeJwt(t) || {};
  const roles = p.roles || p.authorities || [];
  return roles.includes(role);
}
const isModerator = () => isAdmin() || hasRole('MODERATOR');
const isUser      = () => isModerator() || hasRole('USER');
const currentUserId = () => (decodeJwt(localStorage.getItem('accessToken') || '') || {}).sub || null;

/* ---------- Состояние ---------- */
const numberId = new URLSearchParams(location.search).get('id');
let numberData = null;
let commentsSort = 'updatedAt:desc';
let editingCommentId = null;
let pendingDeleteCommentId = null;
let allTags = [];
let myRating = 0;
let initialRating = 0;

if (!numberId) { location.href = 'index.html'; }

/* ---------- Загрузка номера ---------- */

async function loadNumber() {
  const resp = await fetch(`/api/numbers/${encodeURIComponent(numberId)}`, { headers: authHeaders() });
  if (!resp.ok) {
    document.getElementById('loading').textContent = 'Номер не найден';
    return;
  }
  numberData = await resp.json();
  renderNumber();
  document.getElementById('loading').hidden = true;
  document.getElementById('content').hidden = false;
}

function renderNumber() {
  const n = numberData;

  document.title = `${n.commonInfo.e164} — Phone Score`;
  document.getElementById('numberTitle').textContent = n.commonInfo.e164;

  // NUM-1: общая информация
  document.getElementById('gE164').textContent = n.commonInfo.e164;
  document.getElementById('gAddedBy').textContent = n.commonInfo.createdByDisplayName || '—';
  document.getElementById('gType').textContent = typeLabel(n.commonInfo.numberType);
  document.getElementById('gCountry').textContent = n.commonInfo.countryCode || '—';
  document.getElementById('gRegion').textContent = n.commonInfo.regionCode || '—';
  document.getElementById('gCreatedAt').textContent = fmtDate(n.commonInfo.createdAt);

  // NUM-1: HLR
  const hlr = n.hlrInfo;
  document.getElementById('hLive').textContent = hlr ? (hlr.liveStatus || '—') : 'Нет данных';
  document.getElementById('hMccMnc').textContent = hlr ? `${hlr.mcc || '—'} / ${hlr.mnc || '—'}` : '—';
  document.getElementById('hCurrent').textContent = hlr ? (hlr.currentNetwork || '—') : '—';
  document.getElementById('hOrigin').textContent = (hlr && hlr.isPorted) ? (hlr.originNetwork || '—') : '—';
  document.getElementById('hRoaming').textContent = hlr ? (hlr.isRoaming ? 'Да' : 'Нет') : '—';
  document.getElementById('hLocation').textContent = (hlr && hlr.isRoaming) ? (hlr.roamingCountry || hlr.location || '—') : '—';
  document.getElementById('hFetchedAt').textContent = hlr ? fmtDate(hlr.fetchedAt) : '—';

  // NUM-1: скоринг
  const sc = n.scoreInfo;
  document.getElementById('scoreValue').textContent = sc && sc.score != null ? sc.score : '—';
  const [vLabel, vClass] = verdictInfo(n.verdict || (sc && sc.verdict));
  const vEl = document.getElementById('scoreVerdict');
  vEl.textContent = vLabel;
  vEl.className = 'verdict ' + vClass;
  document.getElementById('scoreVersion').textContent = sc && sc.algorithmVersion ? `(${sc.algorithmVersion})` : '';
  document.getElementById('scoreAt').textContent = sc ? fmtDate(sc.calculatedAt) : '—';
  let factors = sc && sc.factors;
  try { if (typeof factors === 'string') factors = JSON.parse(factors); } catch {}
  document.getElementById('scoreFactors').textContent = factors ? JSON.stringify(factors, null, 2) : '{}';

  // NUM-1 + SCR: оценки
  document.getElementById('avgRating').textContent = n.commonInfo.averageRating != null ? Number(n.commonInfo.averageRating).toFixed(1) : '0';
  document.getElementById('ratingsCount').textContent = n.commonInfo.ratingCount || 0;

  // Собственная оценка (SCR-1, SCR-2)
  myRating = n.myRating != null ? Number(n.commonInfo.myRating) : 0;
  initialRating = myRating;
  const myRow = document.getElementById('myRatingRow');
  myRow.hidden = !isUser();
  const ratingInput = document.getElementById('myRatingInput');
  ratingInput.value = myRating;
  document.getElementById('saveRatingBtn').hidden = true;

  // SCR-3: подробный отчёт — только ADMIN
  document.getElementById('fullReportBtn').hidden = !isAdmin();

  // TAG-1: теги
  renderTags(n.commonInfo.tags || []);

  // NUM-1: кнопки
  document.getElementById('refreshHlrBtn').hidden = !isModerator();
  document.getElementById('editTagsBtn').hidden = !isModerator();

  // NUM-2, NUM-3: удаление номера
  const canDelete = isModerator() || (isUser() && n.commonInfo.createdBy && n.commonInfo.createdBy === currentUserId());
  document.getElementById('deleteNumberBtn').hidden = !canDelete;
  document.getElementById('purgeRow').hidden = !isAdmin();

  // CMT-1: добавить комментарий
  document.getElementById('addCommentBtn').hidden = !isUser();
}

/* ---------- Список тегов ---------- */

function renderTags(codes) {
  const box = document.getElementById('tagsList');
  if (!codes.length) { box.innerHTML = '<span class="muted">Нет тегов</span>'; return; }
  box.innerHTML = codes.map(c => `<span class="tag">${escapeHtml(c)}</span>`).join('');
}

async function loadTagsCatalog() {
  try {
    const resp = await fetch('/api/tags', { headers: jsonHeaders() });
    if (!resp.ok) throw new Error();
    const data = await resp.json();
    allTags = data.items || data;
  } catch {
    allTags = [
      { code: 'SPAM',         label: 'Спам' },
      { code: 'FRAUD',        label: 'Мошенничество' },
      { code: 'TELEMARKETER', label: 'Реклама' },
      { code: 'DELIVERY',     label: 'Доставка' },
      { code: 'BANK',         label: 'Банк' },
      { code: 'GOVERNMENT',   label: 'Государство' },
    ];
  }
}

/* ---------- Комментарии ---------- */

async function loadComments() {
  const url = `/api/comments/by-number/${encodeURIComponent(numberId)}?sort=${commentsSort}&page=0&size=50`;
  const box = document.getElementById('commentsList');
  try {
    const resp = await fetch(url, { headers: authHeaders() });
    if (!resp.ok) throw new Error();
    const data = await resp.json();
    const items = data.items || data;
    renderComments(items);
  } catch {
    renderComments(MOCK_COMMENTS);
  }
}

function renderComments(items) {
  const box = document.getElementById('commentsList');
  if (!items.length) { box.innerHTML = '<div class="empty">Комментариев пока нет</div>'; return; }

  const me = currentUserId();
  box.innerHTML = items.map(c => {
    const isOwn = c.authorId && c.authorId === me;
    const canEdit = isOwn && isUser();
    const canDelete = (isOwn && isUser()) || isModerator();
    const avatar = c.authorAvatarUrl
      ? `<img src="${escapeHtml(c.authorAvatarUrl)}" alt="">`
      : (c.authorDisplayName || '?').charAt(0).toUpperCase();

    return `
      <article class="comment" data-comment-id="${c.id}">
        <div class="comment-avatar">${avatar}</div>
        <div class="comment-body">
          <div class="comment-head">
            <span class="comment-author">${escapeHtml(c.authorDisplayName || 'deleted_user')}</span>
            <span class="comment-date">${fmtDate(c.updatedAt || c.createdAt)}</span>
          </div>
          <p class="comment-text">${escapeHtml(c.text)}</p>
          <div class="comment-actions">
            ${canEdit   ? `<button class="btn btn-outline btn-sm" data-action="edit-comment" data-id="${c.id}">Редактировать</button>` : ''}
            ${canDelete ? `<button class="btn btn-outline btn-sm" data-action="delete-comment" data-id="${c.id}">Удалить</button>` : ''}
          </div>
        </div>
      </article>`;
  }).join('');
}

const MOCK_COMMENTS = [];

/* ---------- SCR-1, SCR-2: сохранение/удаление своей оценки ---------- */

document.getElementById('myRatingInput').addEventListener('input', (e) => {
  const v = Number(e.target.value);
  document.getElementById('saveRatingBtn').hidden = v === initialRating;
});

document.getElementById('saveRatingBtn').addEventListener('click', async () => {
  const value = Number(document.getElementById('myRatingInput').value);
  const method = value === 0 ? 'DELETE' : 'PUT';
  const body = value === 0 ? null : JSON.stringify({ score: value });
  const opts = { method, headers: jsonHeaders() };
  if (body) opts.body = body;

  const resp = await fetch(`/api/numbers/${encodeURIComponent(numberId)}/ratings/me`, opts);
  if (!resp.ok) { showToast('Не удалось сохранить оценку', 'error'); return; }

  showToast('Оценка сохранена', 'success');
  await loadNumber();   // перечитать агрегаты
});

/* ---------- SCR-3: подробный отчёт ---------- */

document.getElementById('fullReportBtn').addEventListener('click', async () => {
  const resp = await fetch(`/api/numbers/${encodeURIComponent(numberId)}/ratings?page=0&size=200`, { headers: authHeaders() });
  if (!resp.ok) { showToast('Не удалось загрузить отчёт', 'error'); return; }
  const data = await resp.json();
  const items = data.items || data;
  document.getElementById('reportBody').innerHTML = items
    .map(r => `<tr><td>${escapeHtml(r.userId)}</td><td>${r.score}</td></tr>`)
    .join('') || '<tr><td colspan="2" class="muted">Оценок нет</td></tr>';
  document.getElementById('reportDialog').showModal();
});

/* ---------- TAG-1: настройка тегов ---------- */

document.getElementById('editTagsBtn').addEventListener('click', () => {
  const sel = document.getElementById('tagsSelect');
  const current = new Set(numberData.tags || []);
  sel.innerHTML = allTags
    .map(t => `<option value="${escapeHtml(t.code)}" ${current.has(t.code) ? 'selected' : ''}>${escapeHtml(t.label)}</option>`)
    .join('');
  document.getElementById('tagsDialog').showModal();
});

document.getElementById('tagsForm').addEventListener('submit', async (e) => {
  e.preventDefault();
  const codes = [...document.getElementById('tagsSelect').selectedOptions].map(o => o.value);
  const resp = await fetch(`/api/numbers/${encodeURIComponent(numberId)}/tags`, {
    method: 'PUT', headers: jsonHeaders(), body: JSON.stringify({ codes }),
  });
  if (!resp.ok) { showToast('Не удалось сохранить теги', 'error'); return; }
  showToast('Теги сохранены', 'success');
  document.getElementById('tagsDialog').close();
  await loadNumber();
});

/* ---------- NUM-1: обновление HLR ---------- */

document.getElementById('refreshHlrBtn').addEventListener('click', async () => {
  const btn = document.getElementById('refreshHlrBtn');
  btn.disabled = true;
  btn.textContent = 'Обновление…';
  try {
    const resp = await fetch(`/api/numbers/${encodeURIComponent(numberId)}/hlr-refresh`, {
      method: 'POST', headers: authHeaders(),
    });
    if (resp.status === 429) { showToast('Слишком часто. Повторите позже', 'error'); return; }
    if (!resp.ok) { showToast('HLR недоступен', 'error'); return; }
    showToast('HLR-данные обновлены', 'success');
    await loadNumber();
  } finally {
    btn.disabled = false;
    btn.textContent = 'Обновить данные HLR';
  }
});

/* ---------- NUM-2, NUM-3: удаление номера ---------- */

document.getElementById('deleteNumberBtn').addEventListener('click', () => {
  document.getElementById('deleteNumberPassword').value = '';
  document.getElementById('purgeCheckbox').checked = false;
  document.getElementById('deleteNumberDialog').showModal();
});

document.getElementById('deleteNumberForm').addEventListener('submit', async (e) => {
  e.preventDefault();
  const password = document.getElementById('deleteNumberPassword').value;
  const purge = isAdmin() && document.getElementById('purgeCheckbox').checked;

  const url = purge
    ? `/api/admin/numbers/${encodeURIComponent(numberId)}/purge`
    : `/api/numbers/${encodeURIComponent(numberId)}`;
  const method = purge ? 'DELETE' : 'DELETE';

  const resp = await fetch(url, {
    method, headers: jsonHeaders(), body: JSON.stringify({ password }),
  });
  if (resp.status === 401 || resp.status === 403) {
    showToast('Неверный пароль', 'error');
    return;
  }
  if (!resp.ok) { showToast('Не удалось удалить номер', 'error'); return; }

  showToast('Номер удалён', 'success');
  setTimeout(() => location.href = 'index.html', 800);
});

/* ---------- CMT-1, CMT-2, CMT-3, CMT-4: комментарии ---------- */

document.getElementById('commentsSort').addEventListener('change', (e) => {
  commentsSort = e.target.value;
  loadComments();
});

document.getElementById('addCommentBtn').addEventListener('click', () => {
  editingCommentId = null;
  document.getElementById('commentDialogTitle').textContent = 'Добавить комментарий';
  document.getElementById('commentText').value = '';
  document.getElementById('commentDialog').showModal();
});

document.getElementById('commentsList').addEventListener('click', (e) => {
  const btn = e.target.closest('[data-action]');
  if (!btn) return;
  const id = btn.dataset.id;
  const action = btn.dataset.action;

  if (action === 'edit-comment') {
    const article = btn.closest('[data-comment-id]');
    const text = article.querySelector('.comment-text').textContent;
    editingCommentId = id;
    document.getElementById('commentDialogTitle').textContent = 'Редактировать комментарий';
    document.getElementById('commentText').value = text;
    document.getElementById('commentDialog').showModal();
  } else if (action === 'delete-comment') {
    pendingDeleteCommentId = id;
    document.getElementById('deleteCommentDialog').showModal();
  }
});

document.getElementById('commentForm').addEventListener('submit', async (e) => {
  e.preventDefault();
  const text = document.getElementById('commentText').value.trim();
  if (!text) return;

  const url = editingCommentId
    ? `/api/comments/${encodeURIComponent(editingCommentId)}`
    : `/api/comments/by-number/${encodeURIComponent(numberId)}`;
  const method = editingCommentId ? 'PUT' : 'POST';

  const resp = await fetch(url, { method, headers: jsonHeaders(), body: JSON.stringify({ text }) });
  if (!resp.ok) { showToast('Не удалось сохранить комментарий', 'error'); return; }

  showToast(editingCommentId ? 'Комментарий обновлён' : 'Комментарий добавлен', 'success');
  document.getElementById('commentDialog').close();
  await loadComments();
});

document.getElementById('deleteCommentForm').addEventListener('submit', async (e) => {
  e.preventDefault();
  if (!pendingDeleteCommentId) return;
  const resp = await fetch(`/api/comments/${encodeURIComponent(pendingDeleteCommentId)}`, {
    method: 'DELETE', headers: authHeaders(),
  });
  if (!resp.ok && resp.status !== 204) { showToast('Не удалось удалить', 'error'); return; }
  showToast('Комментарий удалён', 'success');
  document.getElementById('deleteCommentDialog').close();
  pendingDeleteCommentId = null;
  await loadComments();
});

/* ---------- Закрытие диалогов ---------- */
document.querySelectorAll('dialog [data-close]').forEach(b =>
  b.addEventListener('click', () => b.closest('dialog').close()));

/* ---------- Init ---------- */
loadTagsCatalog().then(loadNumber);
loadComments();