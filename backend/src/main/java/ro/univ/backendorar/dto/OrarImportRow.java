package ro.univ.backendorar.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;

public record OrarImportRow(
        @NotBlank String disciplina,
        @NotBlank String tip,
        @NotBlank String cicluStudii,
        @NotNull @Min(1) @Max(6) Integer anStudiu,
        @NotBlank String grupa,
        @NotBlank String sala,
        @NotBlank String cadruDidactic,
        @NotBlank String zi,
        @NotBlank String interval,
        @NotBlank @Pattern(regexp = "\\d{4}-\\d{4}", message = "Format așteptat: 2025-2026")
        String anUniversitar
) {}
