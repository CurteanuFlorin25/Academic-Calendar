package ro.univ.backendorar.dto;

import java.util.List;

public record SeedData(
        List<SalaSeed> sali,
        List<GrupaSeed> grupe,
        List<CadruSeed> cadre,
        List<DisciplinaSeed> discipline,
        List<OrarImportRow> orar
) {
    public record SalaSeed(String numeSala, Integer capacitate, String cladire) {}

    public record GrupaSeed(String codGrupa, Integer anStudiu, String cicluStudii) {}

    public record CadruSeed(String nume, String email, String functie, String departament) {}

    public record DisciplinaSeed(String nume, String tip, String departament, String cicluStudii) {}
}
