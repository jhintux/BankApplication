package com.devsu.hackerearth.backend.client.model.event;

public enum ClientEventType {

	CREATED("client.created"),
	UPDATED("client.updated"),
	DELETED("client.deleted");

	private final String routingKey;

	ClientEventType(String routingKey) {
		this.routingKey = routingKey;
	}

	public String getRoutingKey() {
		return routingKey;
	}
}
