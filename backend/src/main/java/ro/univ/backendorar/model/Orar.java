package ro.univ.backendorar.model;

import lombok.*;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.mapping.Document;
import java.time.LocalTime;

@Document(collection = "orar")
@Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
public class Orar {
    @Id
    private String id;
    private String disciplinaId;
    private String grupaId;
    private String salaId;
    private String cadruId;
    private Zi zi;
    private LocalTime oraInceput;
    private LocalTime oraSfarsit;
    private String anUniversitar;
}
