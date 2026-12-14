package com.devsu.hackerearth.backend.account.config;

import java.util.Map;

import org.springframework.amqp.AmqpRejectAndDontRequeueException;
import org.springframework.amqp.core.Binding;
import org.springframework.amqp.core.BindingBuilder;
import org.springframework.amqp.core.DirectExchange;
import org.springframework.amqp.core.ExchangeBuilder;
import org.springframework.amqp.core.Queue;
import org.springframework.amqp.core.QueueBuilder;
import org.springframework.amqp.core.TopicExchange;
import org.springframework.amqp.support.converter.DefaultJackson2JavaTypeMapper;
import org.springframework.amqp.support.converter.Jackson2JavaTypeMapper;
import org.springframework.amqp.support.converter.Jackson2JsonMessageConverter;
import org.springframework.amqp.support.converter.MessageConversionException;
import org.springframework.amqp.support.converter.MessageConverter;
import org.springframework.boot.autoconfigure.amqp.RabbitProperties;
import org.springframework.boot.autoconfigure.amqp.RabbitRetryTemplateCustomizer;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.retry.policy.SimpleRetryPolicy;

import com.devsu.hackerearth.backend.account.messaging.ClientEventMessage;
import com.fasterxml.jackson.databind.ObjectMapper;

/**
 * Topology: client.events (topic) -> account.client-events -> [rejected] -> client.events.dlx -> account.client-events.dlq
 */
@Configuration
@EnableConfigurationProperties(MessagingProperties.class)
public class RabbitConfig {

	@Bean
	public TopicExchange clientEventsExchange(MessagingProperties properties) {
		return ExchangeBuilder.topicExchange(properties.getExchange()).durable(true).build();
	}

	@Bean
	public DirectExchange clientEventsDeadLetterExchange(MessagingProperties properties) {
		return ExchangeBuilder.directExchange(properties.getDeadLetterExchange()).durable(true).build();
	}

	@Bean
	public Queue clientEventsQueue(MessagingProperties properties) {
		return QueueBuilder.durable(properties.getClientEventsQueue())
				.withArgument("x-dead-letter-exchange", properties.getDeadLetterExchange())
				.withArgument("x-dead-letter-routing-key", properties.getDeadLetterQueue())
				.build();
	}

	@Bean
	public Queue clientEventsDeadLetterQueue(MessagingProperties properties) {
		return QueueBuilder.durable(properties.getDeadLetterQueue()).build();
	}

	@Bean
	public Binding clientEventsBinding(Queue clientEventsQueue, TopicExchange clientEventsExchange,
			MessagingProperties properties) {
		return BindingBuilder.bind(clientEventsQueue).to(clientEventsExchange)
				.with(properties.getClientEventsRoutingPattern());
	}

	@Bean
	public Binding clientEventsDeadLetterBinding(Queue clientEventsDeadLetterQueue,
			DirectExchange clientEventsDeadLetterExchange, MessagingProperties properties) {
		return BindingBuilder.bind(clientEventsDeadLetterQueue).to(clientEventsDeadLetterExchange)
				.with(properties.getDeadLetterQueue());
	}

	/** Maps the producer's logical type id to the local class, so services do not share Java types. */
	@Bean
	public MessageConverter jsonMessageConverter(ObjectMapper objectMapper) {
		DefaultJackson2JavaTypeMapper typeMapper = new DefaultJackson2JavaTypeMapper();
		typeMapper.setTypePrecedence(Jackson2JavaTypeMapper.TypePrecedence.TYPE_ID);
		typeMapper.setIdClassMapping(Map.of("ClientEvent", ClientEventMessage.class));
		Jackson2JsonMessageConverter converter = new Jackson2JsonMessageConverter(objectMapper);
		converter.setJavaTypeMapper(typeMapper);
		return converter;
	}

	/** Malformed messages are not retried: they go straight to the dead-letter queue. */
	@Bean
	public RabbitRetryTemplateCustomizer listenerRetryPolicy(RabbitProperties rabbitProperties) {
		return (target, retryTemplate) -> {
			if (target == RabbitRetryTemplateCustomizer.Target.LISTENER) {
				int maxAttempts = rabbitProperties.getListener().getSimple().getRetry().getMaxAttempts();
				retryTemplate.setRetryPolicy(new SimpleRetryPolicy(maxAttempts,
						Map.of(AmqpRejectAndDontRequeueException.class, false, MessageConversionException.class, false),
						true, true));
			}
		};
	}
}
