package com.devsu.hackerearth.backend.account.repository;

import java.util.Optional;

import javax.persistence.LockModeType;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import com.devsu.hackerearth.backend.account.model.ClientReplica;

@Repository
public interface ClientReplicaRepository extends JpaRepository<ClientReplica, Long> {

	@Lock(LockModeType.PESSIMISTIC_WRITE)
	@Query("select c from ClientReplica c where c.clientId = :clientId")
	Optional<ClientReplica> findForUpdate(@Param("clientId") Long clientId);
}
