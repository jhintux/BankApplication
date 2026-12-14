package com.devsu.hackerearth.backend.account.repository;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import com.devsu.hackerearth.backend.account.model.Transaction;

@Repository
public interface TransactionRepository extends JpaRepository<Transaction, Long> {

	boolean existsByAccount_Id(Long accountId);

	@Query("select t from Transaction t join fetch t.account order by t.id")
	List<Transaction> findAllWithAccount();

	@Query("select t from Transaction t join fetch t.account where t.id = :id")
	Optional<Transaction> findWithAccountById(@Param("id") Long id);

	Optional<Transaction> findFirstByAccount_IdOrderByIdDesc(Long accountId);

	@Query("select t.account.id from Transaction t where t.id = :id")
	Optional<Long> findAccountIdById(@Param("id") Long id);

	/**
	 * All movements of a client's accounts in [from, to) with a single query
	 * (uses idx_transaction_account_date); grouping by account is done in memory.
	 */
	@Query("select t from Transaction t join fetch t.account a "
			+ "where a.clientId = :clientId and t.date >= :from and t.date < :to "
			+ "order by a.id, t.date, t.id")
	List<Transaction> findStatementLines(@Param("clientId") Long clientId, @Param("from") LocalDateTime from,
			@Param("to") LocalDateTime to);
}
