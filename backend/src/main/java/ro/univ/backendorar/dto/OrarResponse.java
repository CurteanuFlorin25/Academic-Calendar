package ro.univ.backendorar.dto;

public record OrarResponse(
        String id,
        String disciplina,
        String tip,
        String cicluStudii,
        int anStudiu,
        String grupa,
        String sala,
        String cadruDidactic,
        String zi,
        String interval,
        String anUniversitar
) {}
