import { clearSession, getState, setApiBase, setToken } from "../../state/store.js";

export function createAuthFeature({ dom, logger, authApi, onSessionChanged }) {
  function setAuthStatus() {
    const state = getState();
    dom.authStatus.textContent = state.token ? "Logged in" : "Not logged in";
    dom.authForms.classList.toggle("is-hidden", Boolean(state.token));
    dom.logoutBtn.classList.toggle("is-hidden", !state.token);
  }

  function bindEvents() {
    dom.loginForm.addEventListener("submit", async (event) => {
      event.preventDefault();
      try {
        const body = await authApi.login(
          dom.usernameInput.value.trim(),
          dom.passwordInput.value
        );

        const token = body?.data?.token || "";
        if (!token) {
          throw new Error("No token received");
        }

        setToken(token);
        setAuthStatus();
        logger.info("Login success");
        await onSessionChanged();
      } catch (error) {
        logger.info(`Login failed: ${error.message}`);
        alert(error.message);
      }
    });

    dom.registerForm.addEventListener("submit", async (event) => {
      event.preventDefault();
      try {
        await authApi.register({
          username: dom.regUsernameInput.value.trim(),
          email: dom.regEmailInput.value.trim(),
          password: dom.regPasswordInput.value,
          fullName: dom.regFullNameInput.value.trim()
        });

        logger.info(`Register success for ${dom.regUsernameInput.value.trim()}`);
        alert("Register successful. You can login now.");
        dom.registerForm.reset();
      } catch (error) {
        logger.info(`Register failed: ${error.message}`);
        alert(error.message);
      }
    });

    dom.logoutBtn.addEventListener("click", () => {
      clearSession();
      setAuthStatus();
      onSessionChanged();
      logger.info("Logged out");
    });

    dom.saveApiBaseBtn.addEventListener("click", () => {
      const value = dom.apiBaseInput.value.trim();
      if (!value) {
        alert("API Base URL cannot be empty");
        return;
      }

      const normalized = value.replace(/\/$/, "");
      setApiBase(normalized);
      dom.apiBaseEl.textContent = normalized;
      logger.info(`API Base updated to ${normalized}`);
    });
  }

  function init() {
    const state = getState();
    dom.apiBaseEl.textContent = state.apiBase;
    dom.apiBaseInput.value = state.apiBase;
    setAuthStatus();
    bindEvents();
  }

  return { init, setAuthStatus };
}
