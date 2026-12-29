package ro.univ.backendorar.config;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.extern.slf4j.Slf4j;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

@Slf4j
public class RateLimitFilter extends OncePerRequestFilter {

    private static final class Fereastra {
        long start;
        int cereri;

        Fereastra(long start) {
            this.start = start;
        }
    }

    private final int limitaGenerala;
    private final int limitaLogin;
    private final long fereastraMs;
    private final Map<String, Fereastra> ferestre = new ConcurrentHashMap<>();

    public RateLimitFilter(int limitaGenerala, int limitaLogin, long fereastraSecunde) {
        this.limitaGenerala = limitaGenerala;
        this.limitaLogin = limitaLogin;
        this.fereastraMs = fereastraSecunde * 1000;
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response,
                                    FilterChain chain) throws ServletException, IOException {
        // cererile preflight CORS nu se numără
        if ("OPTIONS".equalsIgnoreCase(request.getMethod())) {
            chain.doFilter(request, response);
            return;
        }

        String ip = request.getRemoteAddr();
        boolean login = "POST".equalsIgnoreCase(request.getMethod())
                && "/api/auth/login".equals(request.getRequestURI());

        String cheie = (login ? "login:" : "api:") + ip;
        int limita = login ? limitaLogin : limitaGenerala;

        long asteptareSecunde = incearca(cheie, limita);
        if (asteptareSecunde > 0) {
            log.warn("RATE LIMIT depasit ip={} cale={}", ip, request.getRequestURI());
            raspunde429(request, response, asteptareSecunde);
            return;
        }
        chain.doFilter(request, response);
    }

    /** Întoarce 0 dacă cererea e permisă, sau numărul de secunde de așteptat. */
    private long incearca(String cheie, int limita) {
        long acum = System.currentTimeMillis();
        curata(acum);

        Fereastra f = ferestre.computeIfAbsent(cheie, k -> new Fereastra(acum));
        synchronized (f) {
            if (acum - f.start >= fereastraMs) {
                f.start = acum;
                f.cereri = 0;
            }
            if (f.cereri >= limita) {
                long ramas = fereastraMs - (acum - f.start);
                return Math.max(1, (ramas + 999) / 1000);
            }
            f.cereri++;
            return 0;
        }
    }

    /** Șterge ferestrele expirate, ca memoria să nu crească la nesfârșit. */
    private void curata(long acum) {
        if (ferestre.size() > 10_000) {
            ferestre.entrySet().removeIf(e -> acum - e.getValue().start >= fereastraMs);
        }
    }

    private void raspunde429(HttpServletRequest request, HttpServletResponse response,
                             long asteptareSecunde) throws IOException {
        response.setStatus(429);
        response.setHeader("Retry-After", String.valueOf(asteptareSecunde));
        response.setContentType("application/json;charset=UTF-8");
        response.setCharacterEncoding(StandardCharsets.UTF_8.name());
        String cale = request.getRequestURI().replace("\"", "");
        String json = "{\"timestamp\":\"" + Instant.now() + "\","
                + "\"status\":429,"
                + "\"error\":\"Too Many Requests\","
                + "\"message\":\"Prea multe cereri. Reîncearcă peste " + asteptareSecunde + " secunde.\","
                + "\"path\":\"" + cale + "\","
                + "\"detalii\":null}";
        response.getWriter().write(json);
    }
}
