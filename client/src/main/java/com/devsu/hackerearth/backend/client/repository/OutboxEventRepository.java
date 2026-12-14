package com.devsu.hackerearth.backend.client.repository;

import java.util.List;

import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import com.devsu.hackerearth.backend.client.model.OutboxEvent;

@Repository
public interface OutboxEventRepository extends JpaRepository<OutboxEvent, Long> {

	List<OutboxEvent> findByPublishedAtIsNullOrderByIdAsc(Pageable pageable);

	List<OutboxEvent> findByAggregateIdOrderByIdAsc(Long aggregateId);
}
