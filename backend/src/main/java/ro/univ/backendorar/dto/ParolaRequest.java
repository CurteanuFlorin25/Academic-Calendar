package ro.univ.backendorar.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/** Maximum 72 de caractere, pentru ca BCrypt nu foloseste mai mult. */
public record ParolaRequest(@NotBlank @Size(min = 8, max = 72) String parola) {}
