package ro.univ.backendorar.service;

import org.springframework.stereotype.Component;
import ro.univ.backendorar.dto.OrarResponse;

import java.util.List;

@Component
public class CsvExporter {

    public String toCsv(List<OrarResponse> date) {
        StringBuilder sb = new StringBuilder("\uFEFF"); // BOM, ca Excel să afișeze corect diacriticele
        sb.append("id;disciplina;tip;cicluStudii;anStudiu;grupa;sala;cadruDidactic;zi;interval;anUniversitar\r\n");
        for (OrarResponse o : date) {
            sb.append(String.join(";",
                    celula(o.id()), celula(o.disciplina()), celula(o.tip()),
                    celula(o.cicluStudii()), String.valueOf(o.anStudiu()), celula(o.grupa()),
                    celula(o.sala()), celula(o.cadruDidactic()), celula(o.zi()),
                    celula(o.interval()), celula(o.anUniversitar())));
            sb.append("\r\n");
        }
        return sb.toString();
    }

    private String celula(String valoare) {
        if (valoare == null) return "";
        if (valoare.contains(";") || valoare.contains("\"")
                || valoare.contains("\n") || valoare.contains("\r")) {
            return "\"" + valoare.replace("\"", "\"\"") + "\"";
        }
        return valoare;
    }
}
