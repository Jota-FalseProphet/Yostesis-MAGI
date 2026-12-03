package com.magi.api.auth;

import static com.magi.api.comun.Errores.error;

import java.time.Duration;
import java.time.Instant;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import org.springframework.http.HttpStatus;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

/** Tras ocho fallos seguidos desde la misma IP y usuario, hay que esperar diez minutos. */
@Component
class FrenoLogin {

    private static final int MAXIMO = 8;
    private static final Duration ESPERA = Duration.ofMinutes(10);

    private record Fallos(int cuantos, Instant ultimo) {
        boolean caducado() {
            return ultimo.plus(ESPERA).isBefore(Instant.now());
        }
    }

    private final Map<String, Fallos> fallos = new ConcurrentHashMap<>();

    void comprobar(String origen) {
        var f = fallos.get(origen);
        if (f != null && !f.caducado() && f.cuantos() >= MAXIMO) {
            throw error(HttpStatus.TOO_MANY_REQUESTS, "Demasiados intentos. Prueba dentro de unos minutos");
        }
    }

    void fallo(String origen) {
        fallos.merge(origen, new Fallos(1, Instant.now()),
                (a, b) -> a.caducado() ? b : new Fallos(a.cuantos() + 1, b.ultimo()));
    }

    void acierto(String origen) {
        fallos.remove(origen);
    }

    @Scheduled(fixedDelay = 600_000)
    void limpiar() {
        fallos.values().removeIf(Fallos::caducado);
    }
}
