package com.devsu.hackerearth.backend.account.mapper;

import org.springframework.stereotype.Component;

import com.devsu.hackerearth.backend.account.model.Account;
import com.devsu.hackerearth.backend.account.model.Money;
import com.devsu.hackerearth.backend.account.model.dto.AccountDto;

@Component
public class AccountMapper {

	public AccountDto toDto(Account account) {
		return new AccountDto(
				account.getId(),
				account.getNumber(),
				account.getType(),
				account.getInitialAmount(),
				account.isActive(),
				account.getClientId(),
				account.getBalance());
	}

	public Account toNewEntity(AccountDto dto) {
		return Account.builder()
				.number(dto.getNumber().trim())
				.type(dto.getType())
				.initialAmount(Money.normalize(dto.getInitialAmount()))
				.balance(Money.normalize(dto.getInitialAmount()))
				.isActive(dto.getIsActive() == null || dto.getIsActive())
				.clientId(dto.getClientId())
				.build();
	}
}
