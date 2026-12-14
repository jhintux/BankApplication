package com.devsu.hackerearth.backend.account.model;

import java.time.LocalDateTime;

import javax.persistence.Column;
import javax.persistence.Entity;
import javax.persistence.Id;
import javax.persistence.Table;

import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

/**
 * Minimal local copy of a client, fed by the client-service events. Deleted
 * clients are kept as tombstones so a late, older event cannot resurrect them.
 */
@Entity
@Table(name = "client_replica")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class ClientReplica {

	@Id
	@Column(name = "client_id")
	private Long clientId;

	@Column(nullable = false, length = 100)
	private String name;

	@Column(name = "is_active", nullable = false)
	private boolean isActive;

	@Column(nullable = false)
	private boolean deleted;

	@Column(name = "last_version", nullable = false)
	private long lastVersion;

	@Column(name = "updated_at", nullable = false)
	private LocalDateTime updatedAt;

	public static ClientReplica newReplica(Long clientId) {
		ClientReplica replica = new ClientReplica();
		replica.clientId = clientId;
		replica.lastVersion = -1;
		return replica;
	}

	/** True when the event is a duplicate or older than the state already applied. */
	public boolean isStale(long version) {
		return version <= lastVersion;
	}

	public void apply(String name, boolean active, long version, LocalDateTime when) {
		this.name = name;
		this.isActive = active;
		this.deleted = false;
		this.lastVersion = version;
		this.updatedAt = when;
	}

	public void markDeleted(String name, long version, LocalDateTime when) {
		if (name != null) {
			this.name = name;
		}
		this.isActive = false;
		this.deleted = true;
		this.lastVersion = version;
		this.updatedAt = when;
	}

	public boolean isAvailable() {
		return isActive && !deleted;
	}
}
