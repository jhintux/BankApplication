package com.devsu.hackerearth.backend.account.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

import lombok.Data;

@Data
@ConfigurationProperties(prefix = "app.messaging")
public class MessagingProperties {

	private String exchange = "client.events";
	private String clientEventsQueue = "account.client-events";
	private String clientEventsRoutingPattern = "client.*";
	private String deadLetterExchange = "client.events.dlx";
	private String deadLetterQueue = "account.client-events.dlq";
}
