package ro.univ.backendorar.model;

import lombok.Getter;
import lombok.RequiredArgsConstructor;

@Getter
@RequiredArgsConstructor
public enum CicluStudii {
    Licenta("Licență"), Master("Master");

    private final String eticheta;
}
