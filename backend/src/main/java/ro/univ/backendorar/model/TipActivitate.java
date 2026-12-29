package ro.univ.backendorar.model;

import lombok.Getter;
import lombok.RequiredArgsConstructor;

@Getter
@RequiredArgsConstructor
public enum TipActivitate {
    Curs("Curs"), Seminar("Seminar"), Laborator("Laborator");

    private final String eticheta;
}
