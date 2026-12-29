package ro.univ.backendorar.dto;

import java.util.List;

public record MetadataResponse(
        List<Integer> aniStudiu,
        List<String> cicluri,
        List<String> grupe,
        List<String> zile,
        List<String> aniUniversitari
) {}
