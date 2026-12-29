package ro.univ.backendorar.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import ro.univ.backendorar.model.CicluStudii;

public record GrupaRequest(
        @NotBlank @Size(max = 20) String codGrupa,
        @NotNull @Min(1) @Max(6) Integer anStudiu,
        @NotNull CicluStudii cicluStudii
) {}
