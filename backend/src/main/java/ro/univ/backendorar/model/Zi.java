package ro.univ.backendorar.model;

import lombok.Getter;
import lombok.RequiredArgsConstructor;

@Getter
@RequiredArgsConstructor
public enum Zi {
    Luni("Luni"), Marti("Marți"), Miercuri("Miercuri"), Joi("Joi"),
    Vineri("Vineri"), Sambata("Sâmbătă"), Duminica("Duminică");

    private final String eticheta;
}
