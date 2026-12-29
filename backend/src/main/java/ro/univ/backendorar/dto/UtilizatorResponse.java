package ro.univ.backendorar.dto;

import ro.univ.backendorar.model.Rol;

public record UtilizatorResponse(String id, String username, Rol rol) {}
