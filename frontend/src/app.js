const DEFAULT_API_BASE = 'http://localhost:8080';
const DEFAULT_AUTH_BASE = 'http://localhost:8081';
let apiBase = localStorage.getItem('demo_api_base') || window.API_BASE_URL || DEFAULT_API_BASE;
let authBase = localStorage.getItem('demo_auth_base') || DEFAULT_AUTH_BASE;

let token = localStorage.getItem('demo_token') || '';
let selectedBoardId = null;

const authStatus = document.getElementById('authStatus');
const authForms = document.getElementById('authForms');
const logoutBtn = document.getElementById('logoutBtn');
const boardsEl = document.getElementById('boards');
const tasksEl = document.getElementById('tasks');
const selectedBoardMeta = document.getElementById('selectedBoardMeta');
const logEl = document.getElementById('log');
const apiBaseEl = document.getElementById('apiBase');
const apiBaseInput = document.getElementById('apiBaseInput');

apiBaseEl.textContent = apiBase;
apiBaseInput.value = apiBase;

function log(msg) {
  const line = `[${new Date().toLocaleTimeString()}] ${msg}`;
  logEl.textContent = `${line}\n${logEl.textContent}`.slice(0, 6000);
}

function setAuthStatus() {
  authStatus.textContent = token ? 'Logged in' : 'Not logged in';
  authForms.classList.toggle('is-hidden', Boolean(token));
  logoutBtn.classList.toggle('is-hidden', !token);
}

function headers(json = false) {
  const h = token ? { Authorization: `Bearer ${token}` } : {};
  if (json) h['Content-Type'] = 'application/json';
  return h;
}

async function request(path, options = {}) {
  const authRequest = path.startsWith('/api/auth');
  const primaryBase = apiBase;
  const fallbackBase = authRequest ? authBase : null;

  async function doFetch(baseUrl) {
    return fetch(`${baseUrl}${path}`, {
      ...options,
      headers: {
        ...(options.headers || {}),
        ...headers(options.json)
      }
    });
  }

  let res;
  try {
    res = await doFetch(primaryBase);
  } catch (_err) {
    if (fallbackBase) {
      try {
        res = await doFetch(fallbackBase);
        log(`Auth fallback in use: ${fallbackBase}`);
      } catch (_fallbackErr) {
        throw new Error(`Cannot reach ${primaryBase} or ${fallbackBase}. Check your backend services.`);
      }
    } else {
      throw new Error(`Cannot reach ${primaryBase}. Check gateway service and API Base URL.`);
    }
  }

  if (!res.ok && fallbackBase && res.status >= 500) {
    try {
      const fallbackRes = await doFetch(fallbackBase);
      if (fallbackRes.ok) {
        res = fallbackRes;
        log(`Auth fallback in use: ${fallbackBase}`);
      }
    } catch (_fallbackErr) {
      // Keep original response if fallback also fails.
    }
  }

  const text = await res.text();
  let body = null;
  try { body = text ? JSON.parse(text) : null; } catch { body = { raw: text }; }

  if (!res.ok) {
    const msg = body?.message || body?.error || `HTTP ${res.status}`;
    throw new Error(msg);
  }

  return body;
}

async function login(username, password) {
  const body = await request('/api/auth/login', {
    method: 'POST',
    json: true,
    headers: { 'Content-Type': 'application/json' },
    body: JSON.stringify({ username, password })
  });

  token = body?.data?.token || '';
  if (!token) throw new Error('No token received');
  localStorage.setItem('demo_token', token);
  setAuthStatus();
  log('Login success');
}

async function register(username, email, password, fullName) {
  await request('/api/auth/register', {
    method: 'POST',
    json: true,
    headers: { 'Content-Type': 'application/json' },
    body: JSON.stringify({ username, email, password, fullName: fullName || null })
  });
  log(`Register success for ${username}`);
}

function renderBoards(items) {
  boardsEl.innerHTML = '';
  if (!items?.length) {
    boardsEl.innerHTML = '<p class="board-meta">No boards</p>';
    return;
  }

  items.forEach((b) => {
    const div = document.createElement('div');
    div.className = `board-item ${selectedBoardId === b.id ? 'active' : ''}`;
    div.innerHTML = `
      <h3>${b.name}</h3>
      <p class="board-meta">id=${b.id} owner=${b.ownerId}</p>
    `;
    div.addEventListener('click', () => {
      selectedBoardId = b.id;
      selectedBoardMeta.textContent = `Selected board: ${b.name} (id=${b.id})`;
      loadBoards();
      loadTasks();
    });
    boardsEl.appendChild(div);
  });

  if (selectedBoardId) {
    const selectedBoard = items.find((b) => b.id === selectedBoardId);
    if (selectedBoard) {
      selectedBoardMeta.textContent = `Selected board: ${selectedBoard.name} (id=${selectedBoard.id})`;
    }
  }
}

function nextStatus(current) {
  if (current === 'TODO') return 'IN_PROGRESS';
  if (current === 'IN_PROGRESS') return 'DONE';
  return 'TODO';
}

function renderTasks(items) {
  tasksEl.innerHTML = '';
  if (!items?.length) {
    tasksEl.innerHTML = '<p class="task-meta">No tasks</p>';
    return;
  }

  const groups = {
    TODO: [],
    IN_PROGRESS: [],
    DONE: []
  };

  items.forEach((task) => {
    const status = task.status || 'TODO';
    if (!groups[status]) {
      groups.TODO.push(task);
      return;
    }
    groups[status].push(task);
  });

  ['TODO', 'IN_PROGRESS', 'DONE'].forEach((statusName) => {
    const lane = document.createElement('section');
    lane.className = 'kanban-lane';
    lane.innerHTML = `
      <div class="kanban-lane-header">
        <h3>${statusName}</h3>
        <span class="lane-count">${groups[statusName].length}</span>
      </div>
      <div class="lane-tasks"></div>
    `;

    const laneTasks = lane.querySelector('.lane-tasks');
    if (!groups[statusName].length) {
      laneTasks.innerHTML = '<p class="task-meta">No tasks</p>';
      tasksEl.appendChild(lane);
      return;
    }

    groups[statusName].forEach((t) => {
      const card = document.createElement('div');
      card.className = 'task-item';
      const description = t.description || '-';
      const status = t.status || 'TODO';
      card.innerHTML = `
        <h3>${t.title || '(no title)'}</h3>
        <p class="task-meta">taskId=${t.taskId || t.id} boardId=${t.boardId} priority=${t.priority || 'MEDIUM'}</p>
        <p>${description}</p>
        <span class="badge ${status}">${status}</span>
        <div class="task-actions">
          <button data-id="${t.taskId || t.id}" data-status="${status}">Next Status</button>
        </div>
      `;

      const btn = card.querySelector('button');
      btn.addEventListener('click', async () => {
        try {
          const to = nextStatus(btn.dataset.status);
          await request(`/api/tasks/${btn.dataset.id}/status`, {
            method: 'PATCH',
            json: true,
            headers: { 'Content-Type': 'application/json' },
            body: JSON.stringify({ status: to })
          });
          log(`Task ${btn.dataset.id} status -> ${to}`);
          await loadTasks();
        } catch (e) {
          log(`Status update failed: ${e.message}`);
          alert(e.message);
        }
      });

      laneTasks.appendChild(card);
    });

    tasksEl.appendChild(lane);
  });
}

async function createTask(payload) {
  await request('/api/tasks', {
    method: 'POST',
    json: true,
    headers: { 'Content-Type': 'application/json' },
    body: JSON.stringify(payload)
  });
}

async function loadBoards() {
  if (!token) return;
  try {
    const body = await request('/api/boards');
    const boards = body?.data || [];
    if (!selectedBoardId && boards.length) selectedBoardId = boards[0].id;
    renderBoards(boards);
    log(`Loaded ${boards.length} board(s)`);
  } catch (e) {
    log(`Load boards failed: ${e.message}`);
  }
}

async function loadTasks() {
  if (!token || !selectedBoardId) return;
  const keyword = document.getElementById('keyword').value.trim();
  const status = document.getElementById('statusFilter').value;

  try {
    const params = new URLSearchParams({ boardId: String(selectedBoardId) });
    if (keyword) params.set('keyword', keyword);
    if (status) params.set('status', status);

    const body = await request(`/api/query/tasks?${params.toString()}`);
    let tasks = body?.data || [];

    if (!keyword && !status && tasks.length === 0) {
      try {
        const fallbackBody = await request(`/api/tasks?boardId=${selectedBoardId}`);
        tasks = fallbackBody?.data || [];
        if (tasks.length > 0) {
          log('Loaded from task service while query projection catches up');
        }
      } catch (_fallbackErr) {
        // Keep query-service result as source when fallback is unavailable.
      }
    }

    renderTasks(tasks);
    log(`Loaded ${tasks.length} task(s) from query service`);
  } catch (e) {
    log(`Load tasks failed: ${e.message}`);
  }
}

// Events
const loginForm = document.getElementById('loginForm');
const registerForm = document.getElementById('registerForm');
const createTaskForm = document.getElementById('createTaskForm');

loginForm.addEventListener('submit', async (e) => {
  e.preventDefault();
  try {
    await login(
      document.getElementById('username').value.trim(),
      document.getElementById('password').value
    );
    await loadBoards();
    await loadTasks();
  } catch (err) {
    log(`Login failed: ${err.message}`);
    alert(err.message);
  }
});

registerForm.addEventListener('submit', async (e) => {
  e.preventDefault();
  try {
    await register(
      document.getElementById('regUsername').value.trim(),
      document.getElementById('regEmail').value.trim(),
      document.getElementById('regPassword').value,
      document.getElementById('regFullName').value.trim()
    );
    alert('Register successful. You can login now.');
    registerForm.reset();
  } catch (err) {
    log(`Register failed: ${err.message}`);
    alert(err.message);
  }
});

createTaskForm.addEventListener('submit', async (e) => {
  e.preventDefault();
  if (!selectedBoardId) {
    alert('Please select a board first.');
    return;
  }

  try {
    const deadline = document.getElementById('newTaskDeadline').value;
    const payload = {
      boardId: selectedBoardId,
      title: document.getElementById('newTaskTitle').value.trim(),
      description: document.getElementById('newTaskDescription').value.trim() || null,
      priority: document.getElementById('newTaskPriority').value,
      status: document.getElementById('newTaskStatus').value,
      deadline: deadline || null
    };

    await createTask(payload);
    log(`Task created on board ${selectedBoardId}`);
    createTaskForm.reset();
    await loadTasks();
  } catch (err) {
    log(`Create task failed: ${err.message}`);
    alert(err.message);
  }
});

document.getElementById('saveApiBaseBtn').addEventListener('click', () => {
  const value = apiBaseInput.value.trim();
  if (!value) {
    alert('API Base URL cannot be empty');
    return;
  }

  apiBase = value.replace(/\/$/, '');
  localStorage.setItem('demo_api_base', apiBase);
  apiBaseEl.textContent = apiBase;
  log(`API Base updated to ${apiBase}`);
});

logoutBtn.addEventListener('click', () => {
  token = '';
  localStorage.removeItem('demo_token');
  selectedBoardId = null;
  boardsEl.innerHTML = '';
  tasksEl.innerHTML = '';
  setAuthStatus();
  log('Logged out');
});

document.getElementById('reloadBoardsBtn').addEventListener('click', loadBoards);
document.getElementById('reloadTasksBtn').addEventListener('click', loadTasks);
document.getElementById('searchBtn').addEventListener('click', loadTasks);

setAuthStatus();
if (token) {
  loadBoards().then(loadTasks);
} else {
  selectedBoardMeta.textContent = 'Select a board to create tasks';
}
