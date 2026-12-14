package com.devsu.hackerearth.backend.client.model;

import javax.persistence.Column;
import javax.persistence.Entity;
import javax.persistence.Table;
import javax.persistence.UniqueConstraint;
import javax.persistence.Version;

import org.springframework.security.crypto.password.PasswordEncoder;

import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.experimental.SuperBuilder;

@Entity
@Table(name = "client", uniqueConstraints = @UniqueConstraint(name = "uk_client_dni", columnNames = "dni"))
@Getter
@SuperBuilder
@NoArgsConstructor
public class Client extends Person {

	@Column(nullable = false, length = 100)
	private String password;

	@Builder.Default
	@Column(name = "is_active", nullable = false)
	private boolean isActive = true;

	@Version
	private Long version;

	public void changePassword(String rawPassword, PasswordEncoder passwordEncoder) {
		if (rawPassword == null || rawPassword.isBlank()) {
			throw new IllegalArgumentException("La contraseña es obligatoria");
		}
		this.password = passwordEncoder.encode(rawPassword);
	}

	public boolean passwordMatches(String rawPassword, PasswordEncoder passwordEncoder) {
		return rawPassword != null && password != null && passwordEncoder.matches(rawPassword, password);
	}

	public void activate() {
		this.isActive = true;
	}

	public void deactivate() {
		this.isActive = false;
	}

	public void changeStatus(boolean active) {
		if (active) {
			activate();
		} else {
			deactivate();
		}
	}
}
