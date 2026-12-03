package com.magi.api.ausencia;

import static com.magi.api.comun.Errores.error;

import java.time.LocalDate;
import java.time.LocalTime;
import java.time.format.TextStyle;
import java.util.List;
import java.util.Locale;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class Ausencias {

    public enum Motivo { BAJA_MEDICA, PERMISO, OTROS }

    public record Sesion(int id, LocalTime desde, LocalTime hasta, String grupo) {}

    private static final List<String> LETRAS = List.of("L", "M", "X", "J", "V", "S", "D");

    private final JdbcClient db;

    Ausencias(JdbcClient db) {
        this.db = db;
    }

    /** El horario guarda el día como «L» o como «Lunes», según de dónde se importó. */
    static List<String> claves(LocalDate fecha) {
        String nombre = fecha.getDayOfWeek().getDisplayName(TextStyle.FULL, Locale.forLanguageTag("es"));
        return List.of(LETRAS.get(fecha.getDayOfWeek().getValue() - 1),
                nombre.substring(0, 1).toUpperCase() + nombre.substring(1));
    }

    public List<Sesion> sesiones(int idDocente, LocalDate fecha) {
        return db.sql("""
                SELECT sh.id_sessio AS id, sh.hora_desde AS desde, sh.hora_fins AS hasta, g.nombre AS grupo
                FROM docent_sessio ds JOIN sessions_horari sh ON sh.id_sessio = ds.id_sessio
                LEFT JOIN grupo g ON g.id_grupo = sh.id_grupo
                WHERE ds.id_docent = :docente AND sh.dia_setmana IN (:dias) ORDER BY sh.hora_desde
                """).param("docente", idDocente).param("dias", claves(fecha)).query(Sesion.class).list();
    }

    @Transactional
    public int registrar(int idDocente, LocalDate fecha, Motivo motivo, boolean diaCompleto, List<Integer> elegidas) {
        var propias = sesiones(idDocente, fecha).stream().map(Sesion::id).toList();
        // Antes el día completo no apuntaba ninguna clase y nadie veía esas guardias.
        var sesiones = diaCompleto ? propias : elegidas == null ? List.<Integer>of() : elegidas;
        if (!diaCompleto && sesiones.isEmpty()) throw error(HttpStatus.BAD_REQUEST, "Elige al menos una clase");
        if (!propias.containsAll(sesiones)) throw error(HttpStatus.BAD_REQUEST, "Hay clases que no son de ese docente");

        int id = db.sql("""
                INSERT INTO ausencies (id_docent, fecha_ausencia, is_full_day, motivo)
                VALUES (:docente, :fecha, :completo, :motivo) ON CONFLICT DO NOTHING RETURNING id_ausencia
                """).param("docente", idDocente).param("fecha", fecha).param("completo", diaCompleto)
                .param("motivo", motivo.name()).query(Integer.class).optional()
                .orElseThrow(() -> error(HttpStatus.CONFLICT, "Ya hay una ausencia de ese docente para ese día"));
        sesiones.stream().distinct().forEach(s ->
                db.sql("INSERT INTO ausencies_sessio (id_ausencia, id_sessio) VALUES (:id, :sesion)")
                        .param("id", id).param("sesion", s).update());
        return id;
    }
}
