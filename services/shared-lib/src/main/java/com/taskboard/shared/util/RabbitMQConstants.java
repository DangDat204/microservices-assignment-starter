package com.taskboard.shared.util;

public class RabbitMQConstants {
    // Exchange
    public static final String TASK_EXCHANGE = "task.exchange";
    
    // Queues
    public static final String TASK_QUEUE = "task.queue";
    public static final String NOTIFICATION_QUEUE = "notification.queue";
    public static final String QUERY_SYNC_QUEUE = "query.sync.queue";
    
    // Routing Keys
    public static final String TASK_CREATED_KEY = "task.created";
    public static final String TASK_UPDATED_KEY = "task.updated";
    public static final String TASK_DELETED_KEY = "task.deleted";
    public static final String TASK_ASSIGNED_KEY = "task.assigned";
    public static final String COMMENT_ADDED_KEY = "comment.added";
    public static final String DEADLINE_WARNING_KEY = "deadline.warning";
}
