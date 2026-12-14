package com.devsu.hackerearth.backend.account.service;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.Collections;
import java.util.Date;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.devsu.hackerearth.backend.account.exception.InactiveAccountException;
import com.devsu.hackerearth.backend.account.exception.InvalidDateRangeException;
import com.devsu.hackerearth.backend.account.exception.InvalidTransactionException;
import com.devsu.hackerearth.backend.account.exception.OperationNotAllowedException;
import com.devsu.hackerearth.backend.account.exception.ResourceNotFoundException;
import com.devsu.hackerearth.backend.account.mapper.TransactionMapper;
import com.devsu.hackerearth.backend.account.model.Account;
import com.devsu.hackerearth.backend.account.model.ClientReplica;
import com.devsu.hackerearth.backend.account.model.Money;
import com.devsu.hackerearth.backend.account.model.Transaction;
import com.devsu.hackerearth.backend.account.model.TransactionType;
import com.devsu.hackerearth.backend.account.model.dto.BankStatementDto;
import com.devsu.hackerearth.backend.account.model.dto.TransactionDto;
import com.devsu.hackerearth.backend.account.repository.AccountRepository;
import com.devsu.hackerearth.backend.account.repository.TransactionRepository;
import com.devsu.hackerearth.backend.account.service.strategy.TransactionStrategyResolver;

import lombok.extern.slf4j.Slf4j;

@Slf4j
@Service
@Transactional(readOnly = true)
public class TransactionServiceImpl implements TransactionService {

	private static final String RESOURCE = "Movimiento";

	private final TransactionRepository transactionRepository;
	private final AccountRepository accountRepository;
	private final ClientReplicaService clientReplicaService;
	private final TransactionStrategyResolver strategyResolver;
	private final TransactionMapper transactionMapper;
	private final Clock clock;

	public TransactionServiceImpl(TransactionRepository transactionRepository, AccountRepository accountRepository,
			ClientReplicaService clientReplicaService, TransactionStrategyResolver strategyResolver,
			TransactionMapper transactionMapper, Clock clock) {
		this.transactionRepository = transactionRepository;
		this.accountRepository = accountRepository;
		this.clientReplicaService = clientReplicaService;
		this.strategyResolver = strategyResolver;
		this.transactionMapper = transactionMapper;
		this.clock = clock;
	}

    @Override
    public List<TransactionDto> getAll() {
		return transactionRepository.findAllWithAccount().stream()
				.map(transactionMapper::toDto)
				.collect(Collectors.toList());
    }

    @Override
    public TransactionDto getById(Long id) {
		return transactionMapper.toDto(transactionRepository.findWithAccountById(id)
				.orElseThrow(() -> new ResourceNotFoundException(RESOURCE, id)));
    }

    @Override
	@Transactional
    public TransactionDto create(TransactionDto transactionDto) {
		Account account = lockAccount(transactionDto.getAccountId());
		ensureOperable(account);

		BigDecimal amount = Money.normalize(transactionDto.getAmount());
		TransactionType type = resolveType(transactionDto.getType(), amount);
		BigDecimal newBalance = strategyResolver.resolve(type).calculateBalance(account.getBalance(), amount);
		account.updateBalance(newBalance);

		Transaction saved = transactionRepository.save(Transaction.builder()
				.account(account)
				.date(LocalDateTime.now(clock))
				.type(type)
				.amount(amount)
				.balance(newBalance)
				.build());
		log.info("Movimiento registrado id={} cuenta={} tipo={}", saved.getId(), account.getId(), type);
		return transactionMapper.toDto(saved);
    }

	@Override
	@Transactional
	public TransactionDto update(Long id, TransactionDto transactionDto) {
		Account account = lockAccountOfTransaction(id);
		if (transactionDto.getAccountId() != null && !transactionDto.getAccountId().equals(account.getId())) {
			throw new OperationNotAllowedException("Un movimiento no puede trasladarse a otra cuenta");
		}
		Transaction transaction = transactionRepository.findWithAccountById(id)
				.orElseThrow(() -> new ResourceNotFoundException(RESOURCE, id));
		ensureOperable(account);
		ensureIsLatest(transaction, "corregirse");

		BigDecimal amount = Money.normalize(transactionDto.getAmount());
		TransactionType type = resolveType(transactionDto.getType(), amount);
		BigDecimal newBalance = strategyResolver.resolve(type).calculateBalance(transaction.previousBalance(), amount);
		account.updateBalance(newBalance);
		transaction.setType(type);
		transaction.setAmount(amount);
		transaction.setBalance(newBalance);

		log.info("Movimiento corregido id={} cuenta={}", id, account.getId());
		return transactionMapper.toDto(transaction);
	}

	@Override
	@Transactional
	public void deleteById(Long id) {
		Account account = lockAccountOfTransaction(id);
		Transaction transaction = transactionRepository.findWithAccountById(id)
				.orElseThrow(() -> new ResourceNotFoundException(RESOURCE, id));
		ensureIsLatest(transaction, "anularse");

		account.updateBalance(transaction.previousBalance());
		transactionRepository.delete(transaction);
		log.info("Movimiento anulado id={} cuenta={}", id, account.getId());
	}

    @Override
    public List<BankStatementDto> getAllByAccountClientIdAndDateBetween(Long clientId, Date dateTransactionStart,
            Date dateTransactionEnd) {
		LocalDate start = toLocalDate(dateTransactionStart);
		LocalDate end = toLocalDate(dateTransactionEnd);
		if (start.isAfter(end)) {
			throw new InvalidDateRangeException("dateTransactionStart no puede ser posterior a dateTransactionEnd");
		}
		ClientReplica client = clientReplicaService.getById(clientId);

		// Two queries regardless of the number of accounts or movements (no N+1).
		List<Account> accounts = accountRepository.findByClientIdOrderByIdAsc(clientId);
		Map<Long, List<Transaction>> movementsByAccount = transactionRepository
				.findStatementLines(clientId, start.atStartOfDay(), end.plusDays(1).atStartOfDay()).stream()
				.collect(Collectors.groupingBy(t -> t.getAccount().getId(), LinkedHashMap::new, Collectors.toList()));

		return accounts.stream()
				.map(account -> transactionMapper.toStatement(client, account,
						movementsByAccount.getOrDefault(account.getId(), Collections.emptyList())))
				.collect(Collectors.toList());
    }

    @Override
    public TransactionDto getLastByAccountId(Long accountId) {
		if (!accountRepository.existsById(accountId)) {
			throw new ResourceNotFoundException("Cuenta", accountId);
		}
		return transactionRepository.findFirstByAccount_IdOrderByIdDesc(accountId)
				.map(transactionMapper::toDto)
				.orElse(null);
    }

	private Account lockAccount(Long accountId) {
		return accountRepository.findByIdForUpdate(accountId)
				.orElseThrow(() -> new ResourceNotFoundException("Cuenta", accountId));
	}

	/** Locks the account before the movement is loaded, so the account state read afterwards is current. */
	private Account lockAccountOfTransaction(Long transactionId) {
		Long accountId = transactionRepository.findAccountIdById(transactionId)
				.orElseThrow(() -> new ResourceNotFoundException(RESOURCE, transactionId));
		return lockAccount(accountId);
	}

	private void ensureOperable(Account account) {
		if (!account.isActive()) {
			throw new InactiveAccountException(account.getNumber());
		}
		clientReplicaService.getAvailable(account.getClientId());
	}

	private void ensureIsLatest(Transaction transaction, String action) {
		Long latestId = transactionRepository.findFirstByAccount_IdOrderByIdDesc(transaction.getAccount().getId())
				.map(Transaction::getId)
				.orElse(null);
		if (!transaction.getId().equals(latestId)) {
			throw new OperationNotAllowedException(
					"Solo el último movimiento de la cuenta puede " + action + "; registre un movimiento de ajuste");
		}
	}

	private TransactionType resolveType(TransactionType requested, BigDecimal amount) {
		TransactionType derived;
		try {
			derived = TransactionType.fromAmount(amount);
		} catch (IllegalArgumentException ex) {
			throw new InvalidTransactionException(ex.getMessage());
		}
		if (requested != null && requested != derived) {
			throw new InvalidTransactionException("El tipo " + requested
					+ " no corresponde al signo del monto: los depósitos son positivos y los retiros negativos");
		}
		return derived;
	}

	private static LocalDate toLocalDate(Date date) {
		return date.toInstant().atZone(ZoneId.systemDefault()).toLocalDate();
	}
}
