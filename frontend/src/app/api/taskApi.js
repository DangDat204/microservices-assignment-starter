export function createTaskApi(httpClient) {
  return {
    async createTask(payload) {
      return httpClient.request("/api/tasks", {
        method: "POST",
        json: true,
        headers: { "Content-Type": "application/json" },
        body: JSON.stringify(payload)
      });
    },

    async updateStatus(taskId, status) {
      return httpClient.request(`/api/tasks/${taskId}/status`, {
        method: "PATCH",
        json: true,
        headers: { "Content-Type": "application/json" },
        body: JSON.stringify({ status })
      });
    },

    async assignTasks(boardId, assigneeId, taskIds) {
      return httpClient.request("/api/tasks/assignments", {
        method: "PATCH",
        json: true,
        headers: { "Content-Type": "application/json" },
        body: JSON.stringify({ boardId, assigneeId, taskIds })
      });
    },

    async queryTasks(boardId, keyword, status) {
      const params = new URLSearchParams({ boardId: String(boardId) });
      if (keyword) {
        params.set("keyword", keyword);
      }
      if (status) {
        params.set("status", status);
      }
      return httpClient.request(`/api/query/tasks?${params.toString()}`);
    },

    async listTasksFallback(boardId) {
      return httpClient.request(`/api/tasks?boardId=${boardId}`);
    }
  };
}
