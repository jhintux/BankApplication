package com.devsu.hackerearth.backend.client.model;

import javax.persistence.Column;
import javax.persistence.MappedSuperclass;

import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import lombok.experimental.SuperBuilder;

@MappedSuperclass
@Getter
@Setter
@SuperBuilder
@NoArgsConstructor
public class Person extends Base {

	@Column(nullable = false, length = 100)
	private String name;

	@Column(nullable = false, length = 20)
	private String dni;

	@Column(nullable = false, length = 20)
	private String gender;

	@Column(nullable = false)
	private int age;

	@Column(nullable = false, length = 200)
	private String address;

	@Column(nullable = false, length = 20)
	private String phone;
}
