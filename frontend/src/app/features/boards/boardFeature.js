import { getState, setBoards, setSelectedBoardId } from "../../state/store.js";

function renderMembers(dom, board) {
  dom.memberList.innerHTML = "";

  if (!board) {
    dom.memberHint.textContent = "Select a board to invite member";
    dom.memberList.innerHTML = '<p class="board-meta">No member data</p>';
    return;
  }

  dom.memberHint.textContent = `Invite into board: ${board.name}`;

  const members = Array.isArray(board.members) ? board.members : [];
  if (!members.length) {
    dom.memberList.innerHTML = '<p class="board-meta">No members</p>';
    return;
  }

  members.forEach((member) => {
    const div = document.createElement("div");
    div.className = "member-item";
    div.innerHTML = `
      <span>userId=${member.userId}</span>
      <span class="member-role">${member.role || "MEMBER"}</span>
    `;
    dom.memberList.appendChild(div);
  });
}

export function createBoardFeature({ dom, logger, boardApi, onBoardSelected }) {
  function renderBoards(boards) {
    const state = getState();
    dom.boardsEl.innerHTML = "";

    if (!boards.length) {
      dom.boardsEl.innerHTML = '<p class="board-meta">No boards</p>';
      renderMembers(dom, null);
      return;
    }

    boards.forEach((board) => {
      const div = document.createElement("div");
      div.className = `board-item ${state.selectedBoardId === board.id ? "active" : ""}`;
      div.innerHTML = `
        <h3>${board.name}</h3>
        <p class="board-meta">id=${board.id} owner=${board.ownerId}</p>
      `;

      div.addEventListener("click", async () => {
        setSelectedBoardId(board.id);
        await onBoardSelected(board);
      });

      dom.boardsEl.appendChild(div);
    });

    const selectedBoard = boards.find((board) => board.id === state.selectedBoardId) || boards[0];
    if (selectedBoard && state.selectedBoardId !== selectedBoard.id) {
      setSelectedBoardId(selectedBoard.id);
    }

    const nextSelected = boards.find((board) => board.id === getState().selectedBoardId) || null;
    if (nextSelected) {
      dom.selectedBoardMeta.textContent = `Selected board: ${nextSelected.name} (id=${nextSelected.id})`;
    }

    renderMembers(dom, nextSelected);
  }

  async function loadBoards() {
    const state = getState();
    if (!state.token) {
      dom.boardsEl.innerHTML = "";
      dom.memberList.innerHTML = "";
      dom.memberHint.textContent = "Select a board to invite member";
      return;
    }

    try {
      const body = await boardApi.getMyBoards();
      const boards = body?.data || [];
      setBoards(boards);
      renderBoards(boards);
      logger.info(`Loaded ${boards.length} board(s)`);
    } catch (error) {
      logger.info(`Load boards failed: ${error.message}`);
    }
  }

  function bindEvents({ reloadTasks }) {
    dom.reloadBoardsBtn.addEventListener("click", loadBoards);

    dom.inviteMemberForm.addEventListener("submit", async (event) => {
      event.preventDefault();
      const state = getState();

      if (!state.selectedBoardId) {
        alert("Please select a board first.");
        return;
      }

      const username = dom.inviteUsernameInput.value.trim();
      if (!username) {
        alert("Please enter username.");
        return;
      }

      try {
        await boardApi.addMemberByUsername(state.selectedBoardId, username);
        logger.info(`Invited ${username} to board ${state.selectedBoardId}`);
        dom.inviteMemberForm.reset();
        await loadBoards();
        await reloadTasks();
      } catch (error) {
        logger.info(`Invite member failed: ${error.message}`);
        alert(error.message);
      }
    });
  }

  return { loadBoards, bindEvents, renderBoards };
}
