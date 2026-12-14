package com.devsu.hackerearth.backend.client.model.dto;

import javax.validation.constraints.Max;
import javax.validation.constraints.Min;
import javax.validation.constraints.NotBlank;
import javax.validation.constraints.NotNull;
import javax.validation.constraints.Pattern;
import javax.validation.constraints.Size;

import com.fasterxml.jackson.annotation.JsonProperty;
import com.fasterxml.jackson.annotation.JsonProperty.Access;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class ClientDto {

	@JsonProperty(access = Access.READ_ONLY)
	private Long id;

	@NotBlank
	@Size(max = 20)
	private String dni;

	@NotBlank
	@Size(max = 100)
	private String name;

	// BCrypt only uses the first 72 bytes of the input.
	@JsonProperty(access = Access.WRITE_ONLY)
	@NotBlank(groups = ValidationGroups.Create.class)
	@Size(min = 8, max = 72)
	private String password;

	@NotBlank
	@Size(max = 20)
	private String gender;

	@NotNull
	@Min(0)
	@Max(120)
	private Integer age;

	@NotBlank
	@Size(max = 200)
	private String address;

	@NotBlank
	@Pattern(regexp = "^\\+?[0-9]{7,15}$", message = "debe contener entre 7 y 15 dígitos")
	private String phone;

	private Boolean isActive;
}
