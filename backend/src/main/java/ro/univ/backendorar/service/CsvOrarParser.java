package ro.univ.backendorar.service;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ResponseStatusException;
import ro.univ.backendorar.dto.OrarImportRow;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Component
public class CsvOrarParser {

    private static final List<String> COLOANE = List.of(
            "disciplina", "tip", "cicluStudii", "anStudiu", "grupa",
            "sala", "cadruDidactic", "zi", "interval", "anUniversitar");

    public List<OrarImportRow> parse(String continut) {
        String text = continut.startsWith("\uFEFF") ? continut.substring(1) : continut;
        if (text.isBlank()) {
            throw eroare("Fișierul CSV este gol.");
        }

        List<List<String>> randuri = citesteRanduri(text, detecteazaSeparator(text));
        List<String> antet = randuri.get(0);

        Map<String, Integer> index = new HashMap<>();
        for (int i = 0; i < antet.size(); i++) {
            index.put(antet.get(i).trim().toLowerCase(), i);
        }
        List<String> lipsa = COLOANE.stream()
                .filter(c -> !index.containsKey(c.toLowerCase()))
                .toList();
        if (!lipsa.isEmpty()) {
            throw eroare("Lipsesc coloanele: " + String.join(", ", lipsa)
                    + ". Antetul trebuie să conțină: " + String.join(", ", COLOANE));
        }

        List<OrarImportRow> rezultat = new ArrayList<>();
        for (int i = 1; i < randuri.size(); i++) {
            List<String> celule = randuri.get(i);
            if (celule.stream().allMatch(String::isBlank)) {
                continue; // rând gol
            }
            int nr = rezultat.size() + 1;
            if (celule.size() != antet.size()) {
                throw eroare("Rândul " + nr + " are " + celule.size()
                        + " coloane, dar antetul are " + antet.size() + ".");
            }

            String anText = valoare(celule, index, "anStudiu");
            Integer an = null;
            if (!anText.isEmpty()) {
                try {
                    an = Integer.parseInt(anText);
                } catch (NumberFormatException e) {
                    throw eroare("Rândul " + nr + ": anStudiu nu este număr: '" + anText + "'.");
                }
            }

            rezultat.add(new OrarImportRow(
                    valoare(celule, index, "disciplina"),
                    valoare(celule, index, "tip"),
                    valoare(celule, index, "cicluStudii"),
                    an,
                    valoare(celule, index, "grupa"),
                    valoare(celule, index, "sala"),
                    valoare(celule, index, "cadruDidactic"),
                    valoare(celule, index, "zi"),
                    valoare(celule, index, "interval"),
                    valoare(celule, index, "anUniversitar")));
        }

        if (rezultat.isEmpty()) {
            throw eroare("Fișierul conține doar antetul, fără rânduri de date.");
        }
        return rezultat;
    }

    private String valoare(List<String> celule, Map<String, Integer> index, String coloana) {
        return celule.get(index.get(coloana.toLowerCase())).trim();
    }

    /** Excel românesc salvează cu ';', alte programe cu ','. Alegem după antet. */
    private char detecteazaSeparator(String text) {
        int sfarsit = text.indexOf('\n');
        String prima = sfarsit < 0 ? text : text.substring(0, sfarsit);
        long punctVirgula = prima.chars().filter(c -> c == ';').count();
        long virgula = prima.chars().filter(c -> c == ',').count();
        return (virgula > punctVirgula) ? ',' : ';';
    }

    private List<List<String>> citesteRanduri(String text, char sep) {
        List<List<String>> randuri = new ArrayList<>();
        List<String> rand = new ArrayList<>();
        StringBuilder celula = new StringBuilder();
        boolean inGhilimele = false;

        for (int i = 0; i < text.length(); i++) {
            char c = text.charAt(i);
            if (inGhilimele) {
                if (c == '"') {
                    if (i + 1 < text.length() && text.charAt(i + 1) == '"') {
                        celula.append('"');
                        i++;
                    } else {
                        inGhilimele = false;
                    }
                } else {
                    celula.append(c);
                }
            } else if (c == '"') {
                inGhilimele = true;
            } else if (c == sep) {
                rand.add(celula.toString());
                celula.setLength(0);
            } else if (c == '\n' || c == '\r') {
                if (c == '\r' && i + 1 < text.length() && text.charAt(i + 1) == '\n') {
                    i++;
                }
                rand.add(celula.toString());
                celula.setLength(0);
                randuri.add(rand);
                rand = new ArrayList<>();
            } else {
                celula.append(c);
            }
        }
        if (inGhilimele) {
            throw eroare("Fișierul are ghilimele neînchise.");
        }
        if (celula.length() > 0 || !rand.isEmpty()) {
            rand.add(celula.toString());
            randuri.add(rand);
        }
        return randuri;
    }

    private ResponseStatusException eroare(String mesaj) {
        return new ResponseStatusException(HttpStatus.BAD_REQUEST, mesaj);
    }
}
