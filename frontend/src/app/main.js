import { createAuthApi } from "./api/authApi.js";
import { createBoardApi } from "./api/boardApi.js";
import { createHttpClient } from "./api/httpClient.js";
import { createTaskApi } from "./api/taskApi.js";
import { dom } from "./core/dom.js";
import { createLogger } from "./core/logger.js";
import { createAuthFeature } from "./features/auth/authFeature.js";
import { createBoardFeature } from "./features/boards/boardFeature.js";
import { createTaskFeature } from "./features/tasks/taskFeature.js";
import { getState } from "./state/store.js";

const logger = createLogger(dom.logEl);
const httpClient = createHttpClient(logger);

const authApi = createAuthApi(httpClient);
const boardApi = createBoardApi(httpClient);
const taskApi = createTaskApi(httpClient);

const taskFeature = createTaskFeature({ dom, logger, taskApi });
const boardFeature = createBoardFeature({
  dom,
  logger,
  boardApi,
  onBoardSelected: async (board) => {
    dom.selectedBoardMeta.textContent = `Selected board: ${board.name} (id=${board.id})`;
    await boardFeature.loadBoards();
    await taskFeature.loadTasks();
  }
});

const authFeature = createAuthFeature({
  dom,
  logger,
  authApi,
  onSessionChanged: async () => {
    await boardFeature.loadBoards();
    await taskFeature.loadTasks();
  }
});

boardFeature.bindEvents({ reloadTasks: taskFeature.loadTasks });
taskFeature.bindEvents();
authFeature.init();

if (getState().token) {
  boardFeature.loadBoards().then(() => taskFeature.loadTasks());
} else {
  dom.selectedBoardMeta.textContent = "Select a board to create tasks";
}
