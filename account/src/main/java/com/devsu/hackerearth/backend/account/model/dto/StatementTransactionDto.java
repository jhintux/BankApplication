package com.devsu.hackerearth.backend.account.model.dto;

import java.math.BigDecimal;
import java.time.LocalDateTime;

import com.devsu.hackerearth.backend.account.model.TransactionType;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class StatementTransactionDto {

	private Long id;
	private LocalDateTime date;
	private TransactionType type;
	private BigDecimal amount;
	/** Balance right after the movement ("saldo disponible"). */
	private BigDecimal balance;
}
