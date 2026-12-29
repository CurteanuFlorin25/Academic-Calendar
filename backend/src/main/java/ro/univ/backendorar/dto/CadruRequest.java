package ro.univ.backendorar.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record CadruRequest(
        @NotBlank @Size(max = 150) String nume,
        @Email @Size(max = 150) String email,
        @Size(max = 100) String functie,
        @Size(max = 100) String departament
) {}
