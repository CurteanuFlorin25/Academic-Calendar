package ro.univ.backendorar.dto;

import java.time.Instant;
import java.util.List;

public record ExportRezultat(Instant momentul, int intrari, List<String> fisiere) {}
