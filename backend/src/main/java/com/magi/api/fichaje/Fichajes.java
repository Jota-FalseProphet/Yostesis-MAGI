package com.magi.api.fichaje;

import static com.magi.api.comun.Errores.error;

import java.time.Clock;
import java.time.Duration;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.temporal.ChronoUnit;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class Fichajes {

    public record Tramo(LocalTime entrada, LocalTime salida) {}

    /** {@code segundos} incluye el tramo abierto hasta ahora; si {@code dentro}, el cliente sigue contando. */
    public record Hoy(boolean dentro, long segundos, List<Tramo> tramos) {}

    public record Dia(LocalDate fecha, long segundos) {}

    private final JdbcClient db;
    private final Clock reloj;

    Fichajes(JdbcClient db, Clock reloj) {
        this.db = db;
        this.reloj = reloj;
    }

    public Hoy hoy(String dni) {
        var tramos = db.sql("""
                SELECT hora_inicio AS entrada, hora_fin AS salida FROM fichajes
                WHERE usuario_id = :dni AND fecha = :hoy ORDER BY hora_inicio
                """).param("dni", dni).param("hoy", LocalDate.now(reloj)).query(Tramo.class).list();
        LocalTime ahora = ahora();
        long segundos = tramos.stream()
                .mapToLong(t -> Math.max(0, Duration.between(t.entrada(), t.salida() == null ? ahora : t.salida()).toSeconds()))
                .sum();
        return new Hoy(tramos.stream().anyMatch(t -> t.salida() == null), segundos, tramos);
    }

    /** Horas cerradas de cada día, incluidos los días sin fichar. */
    public List<Dia> dias(String dni, LocalDate desde, LocalDate hasta) {
        return db.sql("""
                SELECT d::date AS fecha, coalesce(sum(extract(epoch FROM f.hora_fin - f.hora_inicio)), 0)::bigint AS segundos
                FROM generate_series(CAST(:desde AS date), CAST(:hasta AS date), interval '1 day') d
                LEFT JOIN fichajes f ON f.fecha = d::date AND f.usuario_id = :dni AND f.hora_fin > f.hora_inicio
                GROUP BY d ORDER BY d
                """).param("dni", dni).param("desde", desde).param("hasta", hasta).query(Dia.class).list();
    }

    @Transactional
    public Hoy entrar(String dni) {
        bloquear(dni);
        if (hoy(dni).dentro()) throw error(HttpStatus.CONFLICT, "Ya tienes la jornada iniciada");
        db.sql("INSERT INTO fichajes (fecha, hora_inicio, usuario_id) VALUES (:hoy, :ahora, :dni)")
                .param("hoy", LocalDate.now(reloj)).param("ahora", ahora()).param("dni", dni).update();
        return hoy(dni);
    }

    @Transactional
    public Hoy salir(String dni) {
        bloquear(dni);
        int cerrados = db.sql("""
                UPDATE fichajes SET hora_fin = CAST(:ahora AS time), total = CAST(:ahora AS time) - hora_inicio
                WHERE usuario_id = :dni AND fecha = :hoy AND hora_fin IS NULL
                """).param("hoy", LocalDate.now(reloj)).param("ahora", ahora()).param("dni", dni).update();
        if (cerrados == 0) throw error(HttpStatus.CONFLICT, "No tienes la jornada iniciada");
        return hoy(dni);
    }

    /** Dos toques seguidos al botón no pueden abrir dos tramos. */
    private void bloquear(String dni) {
        db.sql("SELECT dni FROM usuarios WHERE dni = :dni FOR UPDATE").param("dni", dni).query(String.class).single();
    }

    private LocalTime ahora() {
        return LocalTime.now(reloj).truncatedTo(ChronoUnit.SECONDS);
    }
}
