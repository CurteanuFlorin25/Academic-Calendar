package ro.univ.backendorar.service;

import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.JwsHeader;
import org.springframework.security.oauth2.jwt.JwtClaimsSet;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.JwtEncoderParameters;
import org.springframework.stereotype.Service;
import ro.univ.backendorar.model.Utilizator;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.List;

@Service
@RequiredArgsConstructor
public class TokenService {

    public record Token(String valoare, Instant expiraLa) {}

    private final JwtEncoder encoder;

    @Value("${app.jwt.expirare-minute:60}")
    private long expirareMinute;

    public Token genereaza(Utilizator utilizator) {
        Instant acum = Instant.now();
        Instant expira = acum.plus(expirareMinute, ChronoUnit.MINUTES);

        JwtClaimsSet claims = JwtClaimsSet.builder()
                .issuer("backend-orar")
                .issuedAt(acum)
                .expiresAt(expira)
                .subject(utilizator.getUsername())
                .claim("roles", List.of(utilizator.getRol().name()))
                .build();

        String jwt = encoder.encode(
                JwtEncoderParameters.from(JwsHeader.with(MacAlgorithm.HS256).build(), claims)
        ).getTokenValue();

        return new Token(jwt, expira);
    }
}
