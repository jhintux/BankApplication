package com.devsu.hackerearth.backend.account.model.dto;

import java.math.BigDecimal;

import javax.validation.constraints.DecimalMin;
import javax.validation.constraints.Digits;
import javax.validation.constraints.NotBlank;
import javax.validation.constraints.NotNull;
import javax.validation.constraints.Pattern;
import javax.validation.constraints.Positive;

import com.devsu.hackerearth.backend.account.model.AccountType;
import com.devsu.hackerearth.backend.account.model.Money;
import com.fasterxml.jackson.annotation.JsonProperty;
import com.fasterxml.jackson.annotation.JsonProperty.Access;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class AccountDto {

	@JsonProperty(access = Access.READ_ONLY)
	private Long id;

	@NotBlank
	@Pattern(regexp = "\\d{6,20}", message = "debe contener entre 6 y 20 dígitos")
	private String number;

	@NotNull
	private AccountType type;

	@NotNull
	@DecimalMin("0.00")
	@Digits(integer = 17, fraction = 2)
	private BigDecimal initialAmount;

	private Boolean isActive;

	@NotNull
	@Positive
	private Long clientId;

	/** Current available balance. */
	@JsonProperty(access = Access.READ_ONLY)
	private BigDecimal balance;

	/** Same signature as the original template DTO. */
	public AccountDto(Long id, String number, String type, double initialAmount, boolean isActive, Long clientId) {
		this(id, number, AccountType.fromOrNull(type), Money.of(initialAmount), isActive, clientId, null);
	}
}
