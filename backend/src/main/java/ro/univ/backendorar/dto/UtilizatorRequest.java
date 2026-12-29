package ro.univ.backendorar.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import ro.univ.backendorar.model.Rol;

public record UtilizatorRequest(
        @NotBlank @Size(min = 3, max = 50) String username,
        @NotBlank @Size(min = 8, max = 100) String parola,
        @NotNull Rol rol
) {}
