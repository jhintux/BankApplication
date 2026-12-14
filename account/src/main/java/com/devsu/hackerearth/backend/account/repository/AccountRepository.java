package com.devsu.hackerearth.backend.account.repository;

import java.util.List;
import java.util.Optional;

import javax.persistence.LockModeType;
import javax.persistence.QueryHint;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.jpa.repository.QueryHints;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import com.devsu.hackerearth.backend.account.model.Account;

@Repository
public interface AccountRepository extends JpaRepository<Account, Long> {

	boolean existsByNumber(String number);

	boolean existsByNumberAndIdNot(String number, Long id);

	List<Account> findByClientIdOrderByIdAsc(Long clientId);

	/** SELECT ... FOR UPDATE: serializes every balance change of the same account. */
	@Lock(LockModeType.PESSIMISTIC_WRITE)
	@QueryHints(@QueryHint(name = "javax.persistence.lock.timeout", value = "5000"))
	@Query("select a from Account a where a.id = :id")
	Optional<Account> findByIdForUpdate(@Param("id") Long id);

	@Modifying(flushAutomatically = true, clearAutomatically = true)
	@Query("update Account a set a.isActive = false where a.clientId = :clientId and a.isActive = true")
	int deactivateByClientId(@Param("clientId") Long clientId);
}
