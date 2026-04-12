import { getState } from "../../state/store.js";

function nextStatus(current) {
  if (current === "TODO") return "IN_PROGRESS";
  if (current === "IN_PROGRESS") return "DONE";
  return "TODO";
}

function getAssignableMembers() {
  const state = getState();
  const board = (state.boards || []).find((item) => item.id === state.selectedBoardId);
  return board?.members || [];
}

function renderCreateTaskAssigneeOptions(dom, members) {
  if (!dom.newTaskAssigneeInput) {
    return;
  }

  const previousValue = dom.newTaskAssigneeInput.value;
  const options = ['<option value="">Unassigned</option>'];
  members.forEach((member) => {
    options.push(`<option value="${member.userId}">userId=${member.userId} (${member.role || "MEMBER"})</option>`);
  });
  dom.newTaskAssigneeInput.innerHTML = options.join("");
  if (previousValue) {
    dom.newTaskAssigneeInput.value = previousValue;
  }
}

function renderTasks(dom, tasks, members, onNextStatus, onAssignMember) {
  dom.tasksEl.innerHTML = "";
  if (!tasks.length) {
    dom.tasksEl.innerHTML = '<p class="task-meta">No tasks</p>';
    return;
  }

  const groups = { TODO: [], IN_PROGRESS: [], DONE: [] };
  tasks.forEach((task) => {
    const status = task.status || "TODO";
    if (!groups[status]) {
      groups.TODO.push(task);
      return;
    }
    groups[status].push(task);
  });

  ["TODO", "IN_PROGRESS", "DONE"].forEach((statusName) => {
    const lane = document.createElement("section");
    lane.className = "kanban-lane";
    lane.innerHTML = `
      <div class="kanban-lane-header">
        <h3>${statusName}</h3>
        <span class="lane-count">${groups[statusName].length}</span>
      </div>
      <div class="lane-tasks"></div>
    `;

    const laneTasks = lane.querySelector(".lane-tasks");
    if (!groups[statusName].length) {
      laneTasks.innerHTML = '<p class="task-meta">No tasks</p>';
      dom.tasksEl.appendChild(lane);
      return;
    }

    groups[statusName].forEach((task) => {
      const status = task.status || "TODO";
      const card = document.createElement("div");
      card.className = "task-item";
      const currentAssignee = task.assigneeId == null ? "Unassigned" : task.assigneeId;
      card.innerHTML = `
        <h3>${task.title || "(no title)"}</h3>
        <p class="task-meta">taskId=${task.taskId || task.id} boardId=${task.boardId} priority=${task.priority || "MEDIUM"}</p>
        <p class="task-meta">assignee=${currentAssignee}</p>
        <p>${task.description || "-"}</p>
        <span class="badge ${status}">${status}</span>
        <div class="task-actions">
          <button data-id="${task.taskId || task.id}" data-status="${status}">Next Status</button>
        </div>
        <div class="task-actions">
          <select class="assign-member-select" data-task-id="${task.taskId || task.id}">
            <option value="">Choose assignee</option>
            ${members.map((member) => `<option value="${member.userId}">userId=${member.userId} (${member.role || "MEMBER"})</option>`).join("")}
          </select>
          <button class="assign-member-btn" data-task-id="${task.taskId || task.id}">Assign</button>
        </div>
      `;

      const button = card.querySelector("button");
      button.addEventListener("click", () => onNextStatus(button.dataset.id, button.dataset.status));

      const assignSelect = card.querySelector(".assign-member-select");
      if (task.assigneeId != null) {
        assignSelect.value = String(task.assigneeId);
      }

      const assignButton = card.querySelector(".assign-member-btn");
      assignButton.addEventListener("click", () => {
        const assigneeId = assignSelect.value ? Number(assignSelect.value) : null;
        onAssignMember(assignButton.dataset.taskId, assigneeId);
      });

      laneTasks.appendChild(card);
    });

    dom.tasksEl.appendChild(lane);
  });
}

export function createTaskFeature({ dom, logger, taskApi }) {
  async function loadTasks() {
    const state = getState();
    if (!state.token || !state.selectedBoardId) {
      dom.tasksEl.innerHTML = "";
      return;
    }

    const keyword = dom.keywordInput.value.trim();
    const status = dom.statusFilter.value;
    const members = getAssignableMembers();
    renderCreateTaskAssigneeOptions(dom, members);

    try {
      const queryRes = await taskApi.queryTasks(state.selectedBoardId, keyword, status);
      let tasks = queryRes?.data || [];

      if (!keyword && !status && tasks.length === 0) {
        try {
          const fallbackRes = await taskApi.listTasksFallback(state.selectedBoardId);
          tasks = fallbackRes?.data || [];
          if (tasks.length > 0) {
            logger.info("Loaded from task service while query projection catches up");
          }
        } catch (_fallbackErr) {
          // Ignore fallback failures and keep query response.
        }
      }

      renderTasks(dom, tasks, members, handleNextStatus, handleAssignMember);
      logger.info(`Loaded ${tasks.length} task(s) from query service`);
    } catch (error) {
      logger.info(`Load tasks failed: ${error.message}`);
    }
  }

  async function handleAssignMember(taskId, assigneeId) {
    const state = getState();
    if (!state.selectedBoardId) {
      alert("Please select a board first.");
      return;
    }
    if (assigneeId == null) {
      alert("Please choose an assignee.");
      return;
    }

    try {
      await taskApi.assignTasks(state.selectedBoardId, assigneeId, [Number(taskId)]);
      logger.info(`Assigned task ${taskId} to user ${assigneeId}`);
      await loadTasks();
    } catch (error) {
      logger.info(`Assign failed: ${error.message}`);
      alert(error.message);
    }
  }

  async function handleNextStatus(taskId, currentStatus) {
    try {
      const next = nextStatus(currentStatus);
      await taskApi.updateStatus(taskId, next);
      logger.info(`Task ${taskId} status -> ${next}`);
      await loadTasks();
    } catch (error) {
      logger.info(`Status update failed: ${error.message}`);
      alert(error.message);
    }
  }

  async function handleCreateTask(event) {
    event.preventDefault();

    const state = getState();
    if (!state.selectedBoardId) {
      alert("Please select a board first.");
      return;
    }

    try {
      const deadline = dom.newTaskDeadlineInput.value;
      await taskApi.createTask({
        boardId: state.selectedBoardId,
        title: dom.newTaskTitleInput.value.trim(),
        description: dom.newTaskDescriptionInput.value.trim() || null,
        priority: dom.newTaskPriorityInput.value,
        status: dom.newTaskStatusInput.value,
        assigneeId: dom.newTaskAssigneeInput.value ? Number(dom.newTaskAssigneeInput.value) : null,
        deadline: deadline || null
      });

      logger.info(`Task created on board ${state.selectedBoardId}`);
      dom.createTaskForm.reset();
      await loadTasks();
    } catch (error) {
      logger.info(`Create task failed: ${error.message}`);
      alert(error.message);
    }
  }

  function bindEvents() {
    dom.createTaskForm.addEventListener("submit", handleCreateTask);
    dom.reloadTasksBtn.addEventListener("click", loadTasks);
    dom.searchBtn.addEventListener("click", loadTasks);
  }

  return { loadTasks, bindEvents };
}
