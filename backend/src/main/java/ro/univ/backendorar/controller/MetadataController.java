package ro.univ.backendorar.controller;

import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import ro.univ.backendorar.dto.MetadataResponse;
import ro.univ.backendorar.model.CicluStudii;
import ro.univ.backendorar.model.Grupa;
import ro.univ.backendorar.model.Orar;
import ro.univ.backendorar.model.Zi;
import ro.univ.backendorar.repository.GrupaRepository;
import ro.univ.backendorar.repository.OrarRepository;

import java.util.Arrays;
import java.util.Comparator;
import java.util.List;

@RestController
@RequestMapping("/api/metadata")
@RequiredArgsConstructor
public class MetadataController {

    private final GrupaRepository grupaRepository;
    private final OrarRepository orarRepository;

    @GetMapping
    public MetadataResponse get() {
        List<Grupa> grupe = grupaRepository.findAll();

        List<Integer> ani = grupe.stream()
                .map(Grupa::getAnStudiu).distinct().sorted().toList();
        List<String> codGrupe = grupe.stream()
                .map(Grupa::getCodGrupa).distinct().sorted().toList();
        List<String> cicluri = Arrays.stream(CicluStudii.values())
                .map(CicluStudii::getEticheta).toList();
        List<String> zile = Arrays.stream(Zi.values())
                .map(Zi::getEticheta).toList();
        List<String> aniUniversitari = orarRepository.findAll().stream()
                .map(Orar::getAnUniversitar).distinct()
                .sorted(Comparator.reverseOrder()).toList();

        return new MetadataResponse(ani, cicluri, codGrupe, zile, aniUniversitari);
    }
}
