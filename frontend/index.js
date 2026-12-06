/* ---------- Общие хелперы (можно вынести в app.js) ---------- */

function escapeHtml(s) {
  return (s || '').replace(/[&<>"']/g, c =>
    ({ '&':'&amp;','<':'&lt;','>':'&gt;','"':'&quot;',"'":'&#39;' }[c]));
}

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
    NEUTRAL:    ['Нейтральный',   'v-neutral'],
    TRUSTED:    ['Полезный',      'v-trusted'],
    UNKNOWN:    ['Неизвестно',    'v-unknown'],
  })[v] || ['Неизвестно', 'v-unknown'];
}

function authHeaders() {
  const t = localStorage.getItem('accessToken');
  return t ? { 'Authorization': `Bearer ${t}` } : {};
}

/* ---------- Состояние ---------- */
let cursor = null;
let loading = false;

/* ---------- Рендер карточки ---------- */
function renderCard(n) {
  const [vLabel, vClass] = verdictInfo(n.scoreInfo.verdict);
  const avg = Number(n.commonInfo.averageRating) || 0;
  const avgText = avg > 0 ? avg.toFixed(1) : '0';
  const tagsHtml = (n.commonInfo.tags || [])
    .map(t => `<span class="tag">${escapeHtml(t)}</span>`).join('');
  const id = n.commonInfo.id;
  const e164 = escapeHtml(n.commonInfo.e164);

  return `
    <article class="card">
      <div class="card-head">
        <a href="number.html?id=${id}" class="e164">${e164}</a>
        <span class="rating ${ratingClass(avg)}" title="Средняя оценка">${avgText}</span>
        <span class="verdict ${vClass}">${vLabel}</span>
      </div>
      ${tagsHtml ? `<div class="tags">${tagsHtml}</div>` : ''}
      <div class="card-actions">
        <a href="number.html?id=${id}" class="btn btn-outline btn-sm">Подробнее</a>
      </div>
    </article>`;
}

/* ---------- Параметры запроса ---------- */
function buildParams() {
  const p = {};

  const q = document.getElementById('searchInput').value.trim();
  if (q) p.search = q;

  const verdicts = [...document.querySelectorAll('input[name="verdict"]:checked')]
    .map(x => x.value);
  if (verdicts.length) p.verdicts = verdicts.join(',');

  const rMin = Number(document.getElementById('ratingMin').value);
  const rMax = Number(document.getElementById('ratingMax').value);
  if (rMin > 0) p.ratingMin = rMin;
  if (rMax < 5) p.ratingMax = rMax;

  const types = [...document.querySelectorAll('input[name="type"]:checked')]
    .map(x => x.value);
  if (types.length) p.types = types.join(',');

  const country = document.getElementById('countrySelect').value;
  if (country) p.country = country;

  const tags = [...document.getElementById('tagsSelect').selectedOptions]
    .map(o => o.value);
  if (tags.length) p.tags = tags.join(',');

  p.sort = document.getElementById('sortSelect').value;
  p.limit = 20;

  return p;
}

/* ---------- Загрузка ---------- */

async function fetchNumbers(params) {
  try {
    const resp = await fetch('/api/numbers?' + new URLSearchParams(params), {
      headers: authHeaders(),
    });
    if (!resp.ok) throw new Error('HTTP ' + resp.status);
    return await resp.json();
  } catch {
    // TODO: убрать fallback, когда бэкенд будет готов
    return { items: MOCK_NUMBERS, nextCursor: null, hasMore: false };
  }
}

async function refresh() {
  if (loading) return;
  loading = true;
  cursor = null;
  const params = buildParams();
  const data = await fetchNumbers(params);
  const list = document.getElementById('numbersList');

  const items = data.items || [];
  list.innerHTML = items.length
    ? items.map(renderCard).join('')
    : '<div class="empty">Номера не найдены</div>';

  cursor = data.nextCursor || null;
  document.getElementById('loadMoreBtn').hidden = !data.hasMore;
  loading = false;
}

async function loadMore() {
  if (loading || !cursor) return;
  loading = true;
  const params = buildParams();
  params.cursor = cursor;
  const data = await fetchNumbers(params);
  const html = (data.items || []).map(renderCard).join('');
  document.getElementById('numbersList').insertAdjacentHTML('beforeend', html);
  cursor = data.nextCursor || null;
  document.getElementById('loadMoreBtn').hidden = !data.hasMore;
  loading = false;
}

/* ---------- MAIN-2: добавление номера ---------- */

const addDialog = document.getElementById('addNumberDialog');
const addStatus = document.getElementById('addNumberStatus');
const addSubmit = document.getElementById('addNumberSubmit');

document.getElementById('addNumberBtn').addEventListener('click', () => {
  addStatus.hidden = true;
  addStatus.className = 'add-status';
  document.getElementById('newNumber').value = '';
  addSubmit.disabled = false;
  addDialog.showModal();
});

document.getElementById('addNumberForm').addEventListener('submit', async (e) => {
  e.preventDefault();
  const e164 = document.getElementById('newNumber').value.trim();
  if (!e164) return;

  addStatus.hidden = false;
  addStatus.className = 'add-status processing';
  addStatus.textContent = 'Происходит обработка номера…';
  addSubmit.disabled = true;

  try {
    const resp = await fetch('/api/numbers', {
      method: 'POST',
      headers: { 'Content-Type': 'application/json', ...authHeaders() },
      body: JSON.stringify({ rawInput: e164 }),
    });
    const data = await resp.json().catch(() => ({}));

    // Валидация E.164 не прошла
    if (resp.status === 422) {
      addStatus.className = 'add-status error';
      addStatus.textContent = 'Некорректный номер';
      addSubmit.disabled = false;
      return;
    }

    // Номер уже существует
    if (resp.status === 409) {
      const id = data.existingId || data.numberId || data.id;
      addStatus.className = 'add-status error';
      addStatus.innerHTML = id
        ? `Номер уже существует. <a href="number.html?id=${id}">Перейти к карточке</a>`
        : 'Номер уже существует.';
      addSubmit.disabled = false;
      return;
    }

    if (!resp.ok) {
      addStatus.className = 'add-status error';
      addStatus.textContent = 'Не удалось добавить номер. Попробуйте позже.';
      addSubmit.disabled = false;
      return;
    }

    // Успех (201 или 200): ссылка на карточку
    const id = data.number.commonInfo.id;
    addStatus.className = 'add-status success';
    addStatus.innerHTML = id
      ? `Номер добавлен. <a href="number.html?id=${id}">Перейти к карточке</a>`
      : 'Номер добавлен.';

    addSubmit.disabled = false;
    refresh();   // обновить список под диалогом
  } catch {
    addStatus.className = 'add-status error';
    addStatus.textContent = 'Ошибка сети. Попробуйте позже.';
    addSubmit.disabled = false;
  }
});

/* ---------- Справочник тегов ---------- */

async function loadTags() {
  let tags;
  try {
    const resp = await fetch('/api/tags', {
      headers: authHeaders(),
    });
    if (!resp.ok) throw new Error();
    tags = await resp.json();
    tags = tags.items || tags;
  } catch {
    tags = MOCK_TAGS;
  }
  const sel = document.getElementById('tagsSelect');
  sel.innerHTML = tags
    .map(t => `<option value="${escapeHtml(t.code)}">${escapeHtml(t.label)}</option>`)
    .join('');
}

/* ---------- Инициализация ---------- */

function syncSliderLabels() {
  const min = document.getElementById('ratingMin');
  const max = document.getElementById('ratingMax');
  const minOut = document.getElementById('ratingMinVal');
  const maxOut = document.getElementById('ratingMaxVal');
  minOut.value = min.value;
  maxOut.value = max.value;
  min.addEventListener('input', () => minOut.value = min.value);
  max.addEventListener('input', () => maxOut.value = max.value);
}

document.getElementById('searchBtn').addEventListener('click', refresh);
document.getElementById('loadMoreBtn').addEventListener('click', loadMore);
document.getElementById('searchInput').addEventListener('keydown', e => {
  if (e.key === 'Enter') refresh();
});

loadTags();
syncSliderLabels();
refresh();

/* ---------- MOCK (пока нет бэкенда) ---------- */
const MOCK_TAGS = [
  { code: 'SPAM',          label: 'Спам' },
  { code: 'FRAUD',         label: 'Мошенничество' },
  { code: 'TELEMARKETER',  label: 'Реклама' },
  { code: 'DELIVERY',      label: 'Доставка' },
  { code: 'BANK',          label: 'Банк' },
];

const MOCK_NUMBERS = [
  {
    id: '11111111-1111-1111-1111-111111111111',
    e164: '+79161234567',
    averageRating: 2.1,
    verdict: 'SUSPICIOUS',
    tags: ['SPAM', 'Мошенничество'],
  },
  {
    id: '22222222-2222-2222-2222-222222222222',
    e164: '+78001234567',
    averageRating: 4.6,
    verdict: 'TRUSTED',
    tags: ['Банк'],
  },
  {
    id: '33333333-3333-3333-3333-333333333333',
    e164: '+4951234567',
    averageRating: 0,
    verdict: 'NEUTRAL',
    tags: [],
  },
];