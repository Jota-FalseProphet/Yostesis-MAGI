package com.magi.api.guardia;

import static com.magi.api.comun.Errores.error;

import java.sql.Types;
import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class Guardias {

    /** Una clase sin su docente. {@code estado}: LIBRE, CUBIERTA o PERDIDA (acabó sin nadie). */
    public record Guardia(int idSesion, LocalTime desde, LocalTime hasta, String grupo, String aula,
                          String ausente, String cubre, boolean mia, String estado) {}

    public record Hecha(LocalDate fecha, LocalTime desde, LocalTime hasta, String grupo, String aula,
                        String ausente, String cubre) {}

    private final JdbcClient db;
    private final Clock reloj;

    Guardias(JdbcClient db, Clock reloj) {
        this.db = db;
        this.reloj = reloj;
    }

    public List<Guardia> delDia(LocalDate fecha, String dni) {
        return db.sql("""
                SELECT sh.id_sessio AS id_sesion, sh.hora_desde AS desde, sh.hora_fins AS hasta,
                       gr.nombre AS grupo, al.nombre AS aula,
                       string_agg(DISTINCT concat_ws(' ', d.nom, d.cognom1), ', ') AS ausente,
                       max(nullif(concat_ws(' ', c.nom, c.cognom1), '')) AS cubre,
                       coalesce(bool_or(c.document = :dni), false) AS mia,
                       CASE WHEN count(g.id_guardia) > 0 THEN 'CUBIERTA'
                            WHEN a.fecha_ausencia + sh.hora_fins < CAST(:ahora AS timestamp) THEN 'PERDIDA'
                            ELSE 'LIBRE' END AS estado
                FROM ausencies a
                JOIN ausencies_sessio s ON s.id_ausencia = a.id_ausencia
                JOIN sessions_horari sh ON sh.id_sessio = s.id_sessio
                JOIN docent d ON d.id_docent = a.id_docent
                LEFT JOIN grupo gr ON gr.id_grupo = sh.id_grupo
                LEFT JOIN aula al ON al.id_aula = sh.id_aula
                LEFT JOIN guardies g ON g.id_sessio = sh.id_sessio AND g.fecha_guardia = a.fecha_ausencia
                LEFT JOIN docent c ON c.id_docent = g.docent_assignat
                WHERE a.fecha_ausencia = :fecha
                GROUP BY sh.id_sessio, gr.nombre, al.nombre, a.fecha_ausencia
                ORDER BY sh.hora_desde, gr.nombre
                """).param("fecha", fecha).param("dni", dni).param("ahora", LocalDateTime.now(reloj))
                .query(Guardia.class).list();
    }

    /** Guardias hechas por {@code dni}, o por todo el mundo si es null. */
    public List<Hecha> historico(String dni) {
        return db.sql("""
                SELECT g.fecha_guardia AS fecha, sh.hora_desde AS desde, sh.hora_fins AS hasta,
                       gr.nombre AS grupo, al.nombre AS aula,
                       concat_ws(' ', b.nom, b.cognom1) AS ausente, concat_ws(' ', c.nom, c.cognom1) AS cubre
                FROM guardies g
                JOIN docent c ON c.id_docent = g.docent_assignat
                JOIN docent b ON b.id_docent = g.docent_absent
                JOIN sessions_horari sh ON sh.id_sessio = g.id_sessio
                LEFT JOIN grupo gr ON gr.id_grupo = sh.id_grupo
                LEFT JOIN aula al ON al.id_aula = sh.id_aula
                WHERE CAST(:dni AS text) IS NULL OR c.document = :dni
                ORDER BY g.fecha_guardia DESC, sh.hora_desde DESC LIMIT 300
                """).param("dni", dni, Types.VARCHAR).query(Hecha.class).list();
    }

    @Transactional
    public void cubrir(int idSesion, String dni) {
        LocalDate hoy = LocalDate.now(reloj);
        int yo = db.sql("SELECT id_docent FROM docent WHERE document = :dni")
                .param("dni", dni).query(Integer.class).optional()
                .orElseThrow(() -> error(HttpStatus.FORBIDDEN, "Solo el profesorado puede cubrir guardias"));
        var ausentes = db.sql("""
                SELECT a.id_docent FROM ausencies a JOIN ausencies_sessio s ON s.id_ausencia = a.id_ausencia
                WHERE a.fecha_ausencia = :hoy AND s.id_sessio = :sesion ORDER BY a.id_docent
                """).param("hoy", hoy).param("sesion", idSesion).query(Integer.class).list();
        if (ausentes.isEmpty()) throw error(HttpStatus.NOT_FOUND, "Esa clase no necesita guardia");
        if (ausentes.contains(yo)) throw error(HttpStatus.CONFLICT, "Constas como ausente en esa clase");
        LocalTime fin = db.sql("SELECT hora_fins FROM sessions_horari WHERE id_sessio = :sesion")
                .param("sesion", idSesion).query(LocalTime.class).single();
        if (LocalTime.now(reloj).isAfter(fin)) throw error(HttpStatus.CONFLICT, "Esa clase ya ha terminado");

        // Antes, la última persona en pulsar se quedaba la guardia de otra. Ahora gana la primera.
        int creada = db.sql("""
                INSERT INTO guardies (docent_assignat, docent_absent, id_sessio, fecha_guardia)
                VALUES (:yo, :ausente, :sesion, :hoy) ON CONFLICT DO NOTHING
                """).param("yo", yo).param("ausente", ausentes.get(0)).param("sesion", idSesion)
                .param("hoy", hoy).update();
        if (creada == 0) throw error(HttpStatus.CONFLICT, "Otra persona ya cubre esa guardia");
    }
}
