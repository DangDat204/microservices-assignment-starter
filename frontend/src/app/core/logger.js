export function createLogger(logEl) {
  return {
    info(message) {
      const line = `[${new Date().toLocaleTimeString()}] ${message}`;
      logEl.textContent = `${line}\n${logEl.textContent}`.slice(0, 6000);
    }
  };
}
