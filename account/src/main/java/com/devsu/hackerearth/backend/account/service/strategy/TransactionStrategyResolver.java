package com.devsu.hackerearth.backend.account.service.strategy;

import java.util.EnumMap;
import java.util.List;
import java.util.Map;

import org.springframework.stereotype.Component;

import com.devsu.hackerearth.backend.account.model.TransactionType;

@Component
public class TransactionStrategyResolver {

	private final Map<TransactionType, TransactionStrategy> strategies = new EnumMap<>(TransactionType.class);

	public TransactionStrategyResolver(List<TransactionStrategy> available) {
		available.forEach(strategy -> strategies.put(strategy.getType(), strategy));
		for (TransactionType type : TransactionType.values()) {
			if (!strategies.containsKey(type)) {
				throw new IllegalStateException("No hay estrategia registrada para " + type);
			}
		}
	}

	public TransactionStrategy resolve(TransactionType type) {
		return strategies.get(type);
	}
}
