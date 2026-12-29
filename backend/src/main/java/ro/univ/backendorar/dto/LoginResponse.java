package ro.univ.backendorar.dto;

import java.time.Instant;

public record LoginResponse(String token, String tip, Instant expiraLa) {}
