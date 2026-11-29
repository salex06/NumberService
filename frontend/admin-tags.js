/* ---------- Утилиты ---------- */
const escapeHtml = (s) => (s || '').replace(/[&<>"']/g, c =>
  ({ '&':'&amp;','<':'&lt;','>':'&gt;','"':'&quot;',"'":'&#39;' }[c]));

function authHeaders() {
  const t = localStorage.getItem('accessToken');
  return t ? { 'Authorization': `Bearer ${t}` } : {};
}

function jsonHeaders() {
  return { 'Content-Type': 'application/json', ...authHeaders() };
}

/* Транслитерация кириллицы в латиницу для генерации code из label */
function transliterate(str) {
  const map = {
    'а':'a','б':'b','в':'v','г':'g','д':'d','е':'e','ё':'e','ж':'zh','з':'z',
    'и':'i','й':'y','к':'k','л':'l','м':'m','н':'n','о':'o','п':'p','р':'r',
    'с':'s','т':'t','у':'u','ф':'f','х':'kh','ц':'ts','ч':'ch','ш':'sh',
    'щ':'shch','ъ':'','ы':'y','ь':'','э':'e','ю':'yu','я':'ya',
  };
  return str.toLowerCase().split('').map(c => map[c] ?? c).join('');
}

function toCode(label) {
  return transliterate(label)
    .toUpperCase()
    .replace(/[^A-Z0-9]+/g, '_')
    .replace(/^_+|_+$/g, '')
    .slice(0, 50);
}

/* ---------- Состояние ---------- */
let tags = [];
let editingTagId = null;

/* ---------- Загрузка ---------- */

async function loadTags() {
  document.getElementById('tagsLoading').hidden = false;
  document.getElementById('tagsTableWrap').hidden = true;
  document.getElementById('tagsError').hidden = true;

  try {
    const resp = await fetch('/api/v1/tags', { headers: authHeaders() });
    if (!resp.ok) throw new Error();
    const data = await resp.json();
    tags = data.items || data || [];
    renderTags();
  } catch {
    tags = MOCK_TAGS;
    renderTags();
  }
}

function renderTags() {
  const body = document.getElementById('tagsBody');
  body.innerHTML = tags.length
    ? tags.map(t => `
        <tr>
          <td class="mono">${escapeHtml(t.id || t.code)}</td>
          <td>
            <div>${escapeHtml(t.label || t.code)}</div>
            <div class="muted mono">${escapeHtml(t.code)}</div>
          </td>
          <td>${t.weight ?? '—'}</td>
          <td class="actions-cell">
            <button class="btn btn-outline btn-sm" data-action="edit" data-id="${escapeHtml(t.id || t.code)}">Изменить тег</button>
            <button class="btn btn-danger btn-sm" data-action="delete" data-id="${escapeHtml(t.id || t.code)}">Удалить тег</button>
          </td>
        </tr>`).join('')
    : '<tr><td colspan="4" class="empty">Тегов пока нет</td></tr>';

  document.getElementById('tagsLoading').hidden = true;
  document.getElementById('tagsTableWrap').hidden = false;
}

/* ---------- ADM-3: добавить тег ---------- */

document.getElementById('addTagBtn').addEventListener('click', () => {
  document.getElementById('addTagName').value = '';
  document.getElementById('addTagWeight').value = 10;
  document.getElementById('addTagError').hidden = true;
  document.getElementById('addTagDialog').showModal();
});

document.getElementById('addTagForm').addEventListener('submit', async (e) => {
  e.preventDefault();
  const errBox = document.getElementById('addTagError');
  errBox.hidden = true;

  const label = document.getElementById('addTagName').value.trim();
  const weight = Number(document.getElementById('addTagWeight').value);

  if (!label) { errBox.textContent = 'Введите название'; errBox.hidden = false; return; }
  if (!(weight >= 1 && weight <= 50)) {
    errBox.textContent = 'Вес должен быть от 1 до 50'; errBox.hidden = false; return;
  }

  const code = toCode(label);
  if (!code) { errBox.textContent = 'Не удалось сгенерировать код из названия'; errBox.hidden = false; return; }

  const resp = await fetch('/api/v1/admin/tags', {
    method: 'POST',
    headers: jsonHeaders(),
    body: JSON.stringify({ code, label, weight }),
  });

  if (resp.status === 409) {
    errBox.textContent = `Тег с кодом ${code} уже существует`;
    errBox.hidden = false;
    return;
  }
  if (resp.status === 403) { errBox.textContent = 'Недостаточно прав'; errBox.hidden = false; return; }
  if (!resp.ok) { errBox.textContent = 'Не удалось добавить тег'; errBox.hidden = false; return; }

  showToast('Тег добавлен', 'success');
  document.getElementById('addTagDialog').close();
  await loadTags();
});

/* ---------- ADM-3: изменить тег ---------- */

function openEditDialog(tagId) {
  const t = tags.find(x => (x.id || x.code) === tagId);
  if (!t) return;
  editingTagId = tagId;

  document.getElementById('editTagId').textContent   = t.id || t.code;
  document.getElementById('editTagCode').textContent = t.code;
  document.getElementById('editTagName').value       = t.label || t.code;
  document.getElementById('editTagWeight').value     = t.weight ?? 10;
  document.getElementById('editTagError').hidden     = true;

  document.getElementById('editTagDialog').showModal();
}

document.getElementById('editTagForm').addEventListener('submit', async (e) => {
  e.preventDefault();
  const errBox = document.getElementById('editTagError');
  errBox.hidden = true;

  const label = document.getElementById('editTagName').value.trim();
  const weight = Number(document.getElementById('editTagWeight').value);

  if (!label) { errBox.textContent = 'Введите название'; errBox.hidden = false; return; }
  if (!(weight >= 1 && weight <= 50)) {
    errBox.textContent = 'Вес должен быть от 1 до 50'; errBox.hidden = false; return;
  }

  const resp = await fetch(`/api/v1/admin/tags/${encodeURIComponent(editingTagId)}`, {
    method: 'PUT',
    headers: jsonHeaders(),
    body: JSON.stringify({ label, weight }),
  });

  if (resp.status === 403) { errBox.textContent = 'Недостаточно прав'; errBox.hidden = false; return; }
  if (!resp.ok) { errBox.textContent = 'Не удалось сохранить тег'; errBox.hidden = false; return; }

  showToast('Тег обновлён. Пересчёт рейтингов запущен', 'success', 4000);
  document.getElementById('editTagDialog').close();
  await loadTags();
});

/* ---------- ADM-3: удалить тег ---------- */

document.getElementById('tagsBody').addEventListener('click', async (e) => {
  const btn = e.target.closest('[data-action]');
  if (!btn) return;
  const { action, id } = btn.dataset;

  if (action === 'edit') { openEditDialog(id); return; }

  if (action === 'delete') {
    const tag = tags.find(x => (x.id || x.code) === id);
    const name = tag ? (tag.label || tag.code) : id;
    if (!confirm(`Удалить тег «${name}»? Он будет снят со всех номеров, рейтинг будет пересчитан.`)) return;

    btn.disabled = true;
    try {
      const resp = await fetch(`/api/v1/admin/tags/${encodeURIComponent(id)}`, {
        method: 'DELETE', headers: authHeaders(),
      });
      if (resp.status === 403) { showToast('Недостаточно прав', 'error'); return; }
      if (!resp.ok && resp.status !== 204) { showToast('Не удалось удалить тег', 'error'); return; }
      showToast('Тег удалён', 'success');
      await loadTags();
    } finally {
      btn.disabled = false;
    }
  }
});

/* ---------- Закрытие диалогов ---------- */
document.querySelectorAll('dialog [data-close]').forEach(b =>
  b.addEventListener('click', () => b.closest('dialog').close()));

/* ---------- MOCK (удалить после подключения бэкенда) ---------- */
const MOCK_TAGS = [
  { id: 'aaaaaaaa-aaaa-aaaa-aaaa-aaaaaaaaaaaa', code: 'SPAM',         label: 'Спам',           weight: 30 },
  { id: 'bbbbbbbb-bbbb-bbbb-bbbb-bbbbbbbbbbbb', code: 'FRAUD',        label: 'Мошенничество',  weight: 50 },
  { id: 'cccccccc-cccc-cccc-cccc-cccccccccccc', code: 'TELEMARKETER', label: 'Реклама',        weight: 20 },
  { id: 'dddddddd-dddd-dddd-dddd-dddddddddddd', code: 'BANK',         label: 'Банк',           weight: 0 },
];

/* ---------- Init ---------- */
loadTags();