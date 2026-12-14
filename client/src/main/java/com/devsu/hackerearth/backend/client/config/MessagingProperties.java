package com.devsu.hackerearth.backend.client.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

import lombok.Data;

@Data
@ConfigurationProperties(prefix = "app.messaging")
public class MessagingProperties {

	private String exchange = "client.events";

	private Relay relay = new Relay();

	@Data
	public static class Relay {
		private boolean enabled = true;
		private long intervalMs = 1000;
		private int batchSize = 100;
		private long confirmTimeoutMs = 5000;
	}
}
