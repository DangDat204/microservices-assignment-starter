const DEFAULT_API_BASE = "http://localhost:8080";
const DEFAULT_AUTH_BASE = "http://localhost:8081";

const state = {
  apiBase: localStorage.getItem("demo_api_base") || window.API_BASE_URL || DEFAULT_API_BASE,
  authBase: localStorage.getItem("demo_auth_base") || DEFAULT_AUTH_BASE,
  token: localStorage.getItem("demo_token") || "",
  selectedBoardId: null,
  boards: []
};

export function getState() {
  return state;
}

export function setApiBase(value) {
  state.apiBase = value;
  localStorage.setItem("demo_api_base", value);
}

export function setToken(value) {
  state.token = value || "";
  if (state.token) {
    localStorage.setItem("demo_token", state.token);
  } else {
    localStorage.removeItem("demo_token");
  }
}

export function setSelectedBoardId(boardId) {
  state.selectedBoardId = boardId;
}

export function setBoards(boards) {
  state.boards = Array.isArray(boards) ? boards : [];
}

export function clearSession() {
  state.token = "";
  state.selectedBoardId = null;
  state.boards = [];
  localStorage.removeItem("demo_token");
}
