package ro.univ.backendorar.dto;

import java.util.List;

public record ImportRezultat(
        int total,
        int importate,
        int omise,
        int respinse,
        List<RandEroare> erori
) {
    public record RandEroare(int rand, String mesaj) {}
}
