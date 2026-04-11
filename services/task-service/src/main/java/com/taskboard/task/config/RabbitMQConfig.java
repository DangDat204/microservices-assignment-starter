package com.taskboard.task.config;

import com.taskboard.shared.util.RabbitMQConstants;
import org.springframework.amqp.core.Binding;
import org.springframework.amqp.core.BindingBuilder;
import org.springframework.amqp.core.DirectExchange;
import org.springframework.amqp.core.Queue;
import org.springframework.amqp.rabbit.connection.ConnectionFactory;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.amqp.support.converter.Jackson2JsonMessageConverter;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class RabbitMQConfig {

    @Bean
    public Jackson2JsonMessageConverter messageConverter() {
        return new Jackson2JsonMessageConverter();
    }

    @Bean
    public RabbitTemplate rabbitTemplate(ConnectionFactory connectionFactory, Jackson2JsonMessageConverter messageConverter) {
        RabbitTemplate rabbitTemplate = new RabbitTemplate(connectionFactory);
        rabbitTemplate.setMessageConverter(messageConverter);
        return rabbitTemplate;
    }

    @Bean
    public DirectExchange taskExchange() {
        return new DirectExchange(RabbitMQConstants.TASK_EXCHANGE);
    }

    @Bean
    public Queue taskQueue() {
        return new Queue(RabbitMQConstants.TASK_QUEUE, true);
    }

    @Bean
    public Queue notificationQueue() {
        return new Queue(RabbitMQConstants.NOTIFICATION_QUEUE, true);
    }

    @Bean
    public Queue querySyncQueue() {
        return new Queue(RabbitMQConstants.QUERY_SYNC_QUEUE, true);
    }

    @Bean
    public Binding taskCreatedBinding(@Qualifier("taskQueue") Queue taskQueue, DirectExchange taskExchange) {
        return BindingBuilder.bind(taskQueue).to(taskExchange).with(RabbitMQConstants.TASK_CREATED_KEY);
    }

    @Bean
    public Binding taskUpdatedBinding(@Qualifier("taskQueue") Queue taskQueue, DirectExchange taskExchange) {
        return BindingBuilder.bind(taskQueue).to(taskExchange).with(RabbitMQConstants.TASK_UPDATED_KEY);
    }

    @Bean
    public Binding taskDeletedBinding(@Qualifier("taskQueue") Queue taskQueue, DirectExchange taskExchange) {
        return BindingBuilder.bind(taskQueue).to(taskExchange).with(RabbitMQConstants.TASK_DELETED_KEY);
    }

    @Bean
    public Binding taskAssignedBinding(@Qualifier("notificationQueue") Queue notificationQueue, DirectExchange taskExchange) {
        return BindingBuilder.bind(notificationQueue).to(taskExchange).with(RabbitMQConstants.TASK_ASSIGNED_KEY);
    }

    @Bean
    public Binding commentAddedBinding(@Qualifier("querySyncQueue") Queue querySyncQueue, DirectExchange taskExchange) {
        return BindingBuilder.bind(querySyncQueue).to(taskExchange).with(RabbitMQConstants.COMMENT_ADDED_KEY);
    }

    @Bean
    public Binding deadlineWarningBinding(@Qualifier("notificationQueue") Queue notificationQueue, DirectExchange taskExchange) {
        return BindingBuilder.bind(notificationQueue).to(taskExchange).with(RabbitMQConstants.DEADLINE_WARNING_KEY);
    }
}
