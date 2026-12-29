package ro.univ.backendorar.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import ro.univ.backendorar.model.Zi;


import java.time.LocalTime;

public record OrarRequest(
        @NotBlank String disciplinaId,
        @NotBlank String grupaId,
        @NotBlank String salaId,
        @NotBlank String cadruId,
        @NotNull Zi zi,
        @NotNull LocalTime oraInceput,
        @NotNull LocalTime oraSfarsit,
        @NotBlank @Pattern(regexp = "\\d{4}-\\d{4}", message = "Format așteptat: 2025-2026")
        String anUniversitar
) {}
