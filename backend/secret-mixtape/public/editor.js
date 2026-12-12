const els = {
  secret: document.getElementById('secret'),
  title: document.getElementById('title'),
  subtitle: document.getElementById('subtitle'),
  intro: document.getElementById('intro'),
  caption: document.getElementById('caption'),
  tracks: document.getElementById('tracks'),
  status: document.getElementById('status'),
};
const editor = document.getElementById('editor');
const publish = document.getElementById('save');
const reload = document.getElementById('reload');
const addTrack = document.getElementById('addTrack');
const publication = document.getElementById('publication');
const count = document.getElementById('count');
let state = { tracks: [] };
const labels = [...document.querySelectorAll('[data-label]')];
const order = document.getElementById('shuffleAfter');
let canPublish = false;
let loaded = false;
let busy = false;
let dirty = false;

function updateControls() {
  editor.disabled = busy || !loaded;
  publish.disabled = busy || !loaded || !dirty || !canPublish;
  els.secret.disabled = busy || !loaded || !canPublish;
  reload.disabled = busy;
  addTrack.disabled = state.tracks.length >= 12;
  count.textContent = `(${state.tracks.length}/12)`;
}

function markDirty() {
  dirty = true;
  setStatus('Unpublished changes.');
  updateControls();
}

function showMixtape(data, source) {
  if (!Array.isArray(data?.tracks) || !data.tracks.length) throw new Error('Invalid mixtape response.');
  state = data;
  for (const field of ['title', 'subtitle', 'intro', 'caption']) {
    els[field].value = data[field] || '';
  }
  for (const input of labels) input.value = data.labels?.[input.dataset.label] ?? '';
  order.value = String(data.shuffleAfter ?? -1);
  publication.textContent = ({
    stored: 'Redis connected · Published mix',
    default: 'Redis connected · No published mix',
    unconfigured: 'Redis not configured · Preview only',
    'stored-stale': 'Redis unavailable · Saved preview only',
  })[source] || 'Unknown source · Preview only';
  loaded = true;
  dirty = false;
  renderTracks();
}

async function requestMixtape(options) {
  const response = await fetch('/api/mixtape', { cache: 'no-store', signal: AbortSignal.timeout(12000), ...options });
  const data = await response.json().catch(() => null);
  if (!response.ok || !data) throw new Error(data?.error || `Request failed (${response.status}).`);
  return { data, ready: response.headers.get('X-Mixtape-Editor') === 'ready', source: response.headers.get('X-Mixtape-Source') };
}

for (const field of ['title', 'subtitle', 'intro', 'caption']) {
  els[field].addEventListener('input', markDirty);
}
for (const input of [...labels, order]) input.addEventListener('input', markDirty);
window.addEventListener('beforeunload', (event) => {
  if (!dirty) return;
  event.preventDefault();
  event.returnValue = '';
});

function setStatus(msg, isError = false) {
  els.status.textContent = msg;
  els.status.className = isError ? 'status err' : 'status';
}

function renderTracks() {
  els.tracks.innerHTML = '';
  state.tracks.forEach((track, i) => {
    const row = document.createElement('li');
    row.className = 'track';
    row.innerHTML = `
      <div class="track-head">
        <span class="track-index">Track ${String(i + 1).padStart(2, '0')}</span>
        <div class="track-actions">
          <button type="button" class="ghost" data-up="${i}" aria-label="Move track ${i + 1} up" ${i === 0 ? 'disabled' : ''}>Move up</button>
          <button type="button" class="ghost" data-down="${i}" aria-label="Move track ${i + 1} down" ${i === state.tracks.length - 1 ? 'disabled' : ''}>Move down</button>
          <button type="button" class="ghost" data-del="${i}" aria-label="Remove track ${i + 1}" ${state.tracks.length === 1 ? 'disabled' : ''}>Remove</button>
        </div>
      </div>
      <div class="track-grid">
        <label class="full-width">YouTube or YouTube Music link or video ID
          <input data-field="videoId" data-i="${i}" value="${escapeAttr(track.videoId || '')}" placeholder="https://music.youtube.com/watch?v=..." />
        </label>
        <label>Song title
          <input data-field="title" data-i="${i}" value="${escapeAttr(track.title || '')}" />
        </label>
        <label>Artist credits
          <input data-field="artist" data-i="${i}" value="${escapeAttr(track.artist || '')}" />
        </label>
        <label class="full-width">Track liner note (optional)
          <input data-field="note" data-i="${i}" value="${escapeAttr(track.note || '')}" placeholder="Leave blank to use the default track note" />
        </label>
      </div>
    `;
    els.tracks.appendChild(row);
  });
}

function focusTrack(index, action) {
  const row = els.tracks.children[index];
  const button = action && row.querySelector(`[data-${action}]:enabled`);
  (button || row.querySelector('input')).focus();
}

function escapeAttr(str) {
  return String(str).replace(/&/g, '&amp;').replace(/"/g, '&quot;').replace(/</g, '&lt;');
}

els.tracks.addEventListener('input', (e) => {
  const i = Number(e.target.dataset.i);
  const field = e.target.dataset.field;
  if (!Number.isNaN(i) && field && state.tracks[i]) {
    state.tracks[i][field] = e.target.value;
    markDirty();
  }
});

els.tracks.addEventListener('click', (e) => {
  const up = e.target.dataset.up;
  const down = e.target.dataset.down;
  const del = e.target.dataset.del;
  if (up !== undefined) {
    const i = Number(up);
    if (i > 0) {
      [state.tracks[i - 1], state.tracks[i]] = [state.tracks[i], state.tracks[i - 1]];
      renderTracks();
      focusTrack(i - 1, "up");
      markDirty();
    }
  } else if (down !== undefined) {
    const i = Number(down);
    if (i < state.tracks.length - 1) {
      [state.tracks[i + 1], state.tracks[i]] = [state.tracks[i], state.tracks[i + 1]];
      renderTracks();
      focusTrack(i + 1, "down");
      markDirty();
    }
  } else if (del !== undefined && state.tracks.length > 1) {
    state.tracks.splice(Number(del), 1);
    renderTracks();
    focusTrack(Math.min(Number(del), state.tracks.length - 1));
    markDirty();
  }
});

addTrack.addEventListener('click', () => {
  if (state.tracks.length >= 12) return;
  state.tracks.push({ videoId: '', title: '', artist: '', note: '' });
  renderTracks();
  markDirty();
  els.tracks.lastElementChild.querySelector('input').focus();
});

async function loadMixtape() {
  if (busy || (dirty && !window.confirm('Discard your unpublished changes?'))) return;
  busy = true;
  updateControls();
  setStatus('Loading mixtape…');
  try {
    const { data, source, ready } = await requestMixtape();
    if (source === 'fallback-error') throw new Error('Storage is unavailable. Reload when the connection recovers.');
    showMixtape(data, source);
    canPublish = ready && ['stored', 'default'].includes(source);
    setStatus(!ready ? 'Check ADMIN_SECRET and the deployed API version.' :
      !canPublish ? 'Check Redis settings and reload before publishing.' : '', !canPublish);
  } catch (error) {
    canPublish = false;
    publication.textContent = loaded ? 'Reload failed' : 'Collection unavailable';
    setStatus(error.message || 'Could not load the mixtape.', true);
  } finally {
    busy = false;
    updateControls();
  }
}

reload.addEventListener('click', loadMixtape);
publish.addEventListener('click', async () => {
  if (busy || !loaded || !dirty || !canPublish) return;
  const secret = els.secret.value.trim();
  if (!secret) {
    setStatus('Enter the admin secret to publish.', true);
    els.secret.focus();
    return;
  }
  busy = true;
  updateControls();
  setStatus('Publishing…');
  try {
    const { data } = await requestMixtape({
      method: 'POST',
      headers: { 'Content-Type': 'application/json', Authorization: `Bearer ${secret}` },
      body: JSON.stringify({
        title: els.title.value,
        subtitle: els.subtitle.value,
        intro: els.intro.value,
        caption: els.caption.value,
        labels: Object.fromEntries(labels.map(input => [input.dataset.label, input.value.trim()])),
        shuffleAfter: Number(order.value),
        tracks: state.tracks,
      }),
    });
    els.secret.value = '';
    showMixtape(data.mixtape, 'stored');
    setStatus('Published.');
  } catch (error) {
    setStatus(error.message || 'Could not publish the mixtape.', true);
  } finally {
    busy = false;
    updateControls();
  }
});

loadMixtape();
