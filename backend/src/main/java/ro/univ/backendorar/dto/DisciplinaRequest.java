package ro.univ.backendorar.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import ro.univ.backendorar.model.CicluStudii;
import ro.univ.backendorar.model.TipActivitate;

public record DisciplinaRequest(
        @NotBlank @Size(max = 200) String nume,
        @NotNull TipActivitate tip,
        @Size(max = 100) String departament,
        @NotNull CicluStudii cicluStudii
) {}
