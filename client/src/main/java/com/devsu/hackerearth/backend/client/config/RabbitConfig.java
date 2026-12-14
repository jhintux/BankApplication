package com.devsu.hackerearth.backend.client.config;

import org.springframework.amqp.core.ExchangeBuilder;
import org.springframework.amqp.core.TopicExchange;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.scheduling.annotation.EnableScheduling;

@Configuration
@EnableScheduling
@EnableConfigurationProperties(MessagingProperties.class)
public class RabbitConfig {

	@Bean
	public TopicExchange clientEventsExchange(MessagingProperties properties) {
		return ExchangeBuilder.topicExchange(properties.getExchange()).durable(true).build();
	}
}
