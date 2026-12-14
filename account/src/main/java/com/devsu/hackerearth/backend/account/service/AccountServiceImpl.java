package com.devsu.hackerearth.backend.account.service;

import java.util.List;
import java.util.stream.Collectors;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.devsu.hackerearth.backend.account.exception.DuplicateResourceException;
import com.devsu.hackerearth.backend.account.exception.OperationNotAllowedException;
import com.devsu.hackerearth.backend.account.exception.ResourceNotFoundException;
import com.devsu.hackerearth.backend.account.mapper.AccountMapper;
import com.devsu.hackerearth.backend.account.model.Account;
import com.devsu.hackerearth.backend.account.model.Money;
import com.devsu.hackerearth.backend.account.model.dto.AccountDto;
import com.devsu.hackerearth.backend.account.model.dto.PartialAccountDto;
import com.devsu.hackerearth.backend.account.repository.AccountRepository;
import com.devsu.hackerearth.backend.account.repository.TransactionRepository;

import lombok.extern.slf4j.Slf4j;

@Slf4j
@Service
@Transactional(readOnly = true)
public class AccountServiceImpl implements AccountService {

	private static final String RESOURCE = "Cuenta";

	private final AccountRepository accountRepository;
	private final TransactionRepository transactionRepository;
	private final ClientReplicaService clientReplicaService;
	private final AccountMapper accountMapper;

	public AccountServiceImpl(AccountRepository accountRepository, TransactionRepository transactionRepository,
			ClientReplicaService clientReplicaService, AccountMapper accountMapper) {
		this.accountRepository = accountRepository;
		this.transactionRepository = transactionRepository;
		this.clientReplicaService = clientReplicaService;
		this.accountMapper = accountMapper;
	}

    @Override
    public List<AccountDto> getAll() {
		return accountRepository.findAll().stream()
				.map(accountMapper::toDto)
				.collect(Collectors.toList());
    }

    @Override
    public AccountDto getById(Long id) {
		return accountMapper.toDto(accountRepository.findById(id)
				.orElseThrow(() -> new ResourceNotFoundException(RESOURCE, id)));
    }

    @Override
	@Transactional
    public AccountDto create(AccountDto accountDto) {
		clientReplicaService.getAvailable(accountDto.getClientId());
		if (accountRepository.existsByNumber(accountDto.getNumber().trim())) {
			throw new DuplicateResourceException("Ya existe una cuenta con el número " + accountDto.getNumber());
		}
		Account saved = accountRepository.saveAndFlush(accountMapper.toNewEntity(accountDto));
		log.info("Cuenta creada id={} cliente={}", saved.getId(), saved.getClientId());
		return accountMapper.toDto(saved);
    }

    @Override
	@Transactional
    public AccountDto update(AccountDto accountDto) {
		Account account = lockAccount(accountDto.getId());

		if (!account.getClientId().equals(accountDto.getClientId())) {
			throw new OperationNotAllowedException("Una cuenta no puede reasignarse a otro cliente");
		}
		String number = accountDto.getNumber().trim();
		if (accountRepository.existsByNumberAndIdNot(number, account.getId())) {
			throw new DuplicateResourceException("Ya existe una cuenta con el número " + number);
		}
		if (account.getInitialAmount().compareTo(accountDto.getInitialAmount()) != 0) {
			if (transactionRepository.existsByAccount_Id(account.getId())) {
				throw new OperationNotAllowedException(
						"El saldo inicial no puede modificarse porque la cuenta ya tiene movimientos");
			}
			account.resetInitialAmount(Money.normalize(accountDto.getInitialAmount()));
		}
		if (accountDto.getIsActive() != null) {
			changeStatus(account, accountDto.getIsActive());
		}
		account.setNumber(number);
		account.setType(accountDto.getType());

		log.info("Cuenta actualizada id={}", account.getId());
		return accountMapper.toDto(accountRepository.saveAndFlush(account));
    }

    @Override
	@Transactional
    public AccountDto partialUpdate(Long id, PartialAccountDto partialAccountDto) {
		Account account = lockAccount(id);
		changeStatus(account, partialAccountDto.getIsActive());
		log.info("Estado de la cuenta id={} actualizado a activa={}", id, account.isActive());
		return accountMapper.toDto(accountRepository.saveAndFlush(account));
    }

    @Override
	@Transactional
    public void deleteById(Long id) {
		Account account = lockAccount(id);
		if (transactionRepository.existsByAccount_Id(id)) {
			throw new OperationNotAllowedException(
					"La cuenta tiene movimientos registrados; desactívela en lugar de eliminarla");
		}
		accountRepository.delete(account);
		log.info("Cuenta eliminada id={}", id);
    }

	private Account lockAccount(Long id) {
		return accountRepository.findByIdForUpdate(id)
				.orElseThrow(() -> new ResourceNotFoundException(RESOURCE, id));
	}

	private void changeStatus(Account account, boolean active) {
		if (active && !account.isActive()) {
			clientReplicaService.getAvailable(account.getClientId());
		}
		account.setActive(active);
	}
}
