package com.magi.api.demo;

import java.time.Clock;
import java.time.LocalDate;
import java.util.Map;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RestController;

/** Rellena los últimos 60 días con ausencias, guardias y fichajes al azar. Solo existe con MAGI_DEMO=true. */
@RestController
@ConditionalOnProperty("magi.demo")
public class DatosDemo {

    private final JdbcClient db;
    private final Clock reloj;

    public DatosDemo(JdbcClient db, Clock reloj) {
        this.db = db;
        this.reloj = reloj;
    }

    @PostMapping("/api/demo")
    @PreAuthorize("hasRole('ADMIN')")
    @Transactional
    public Map<String, Integer> generar() {
        return rellenar();
    }

    @Transactional
    public Map<String, Integer> rellenar() {
        int ausencias = ejecutar("""
                INSERT INTO ausencies (id_docent, fecha_ausencia, is_full_day, motivo)
                SELECT id_docent, dia, random() < 0.4, (ARRAY['BAJA_MEDICA','PERMISO','OTROS'])[1 + floor(random() * 3)::int]
                FROM (SELECT d.id_docent, dia::date AS dia, row_number() OVER (PARTITION BY dia ORDER BY random()) AS n
                      FROM docent d CROSS JOIN generate_series(CAST(:hoy AS date) - 60, CAST(:hoy AS date) + 3, interval '1 day') dia
                      WHERE extract(isodow FROM dia) < 6) t
                WHERE n <= 3
                ON CONFLICT DO NOTHING
                """);
        ejecutar("""
                INSERT INTO ausencies_sessio (id_ausencia, id_sessio)
                SELECT a.id_ausencia, sh.id_sessio
                FROM ausencies a
                JOIN docent_sessio ds ON ds.id_docent = a.id_docent
                JOIN sessions_horari sh ON sh.id_sessio = ds.id_sessio
                 AND sh.dia_setmana = substr('LMXJVSD', extract(isodow FROM a.fecha_ausencia)::int, 1)
                WHERE a.fecha_ausencia >= CAST(:hoy AS date) - 60
                ON CONFLICT DO NOTHING
                """);
        int guardias = ejecutar("""
                INSERT INTO guardies (docent_assignat, docent_absent, id_sessio, fecha_guardia)
                SELECT c.id_docent, a.id_docent, s.id_sessio, a.fecha_ausencia
                FROM ausencies a
                JOIN ausencies_sessio s ON s.id_ausencia = a.id_ausencia
                CROSS JOIN LATERAL (SELECT d.id_docent FROM docent d
                                    WHERE NOT EXISTS (SELECT 1 FROM ausencies x WHERE x.id_docent = d.id_docent
                                                      AND x.fecha_ausencia = a.fecha_ausencia)
                                    ORDER BY md5(d.id_docent::text || s.id_sessio || a.fecha_ausencia) LIMIT 1) c
                WHERE a.fecha_ausencia BETWEEN CAST(:hoy AS date) - 60 AND CAST(:hoy AS date) AND random() < 0.75
                  AND (a.fecha_ausencia < :hoy OR random() < 0.4)
                ON CONFLICT DO NOTHING
                """);
        int fichajes = ejecutar("""
                INSERT INTO fichajes (fecha, hora_inicio, hora_fin, usuario_id, total)
                SELECT dia, entra, sale, dni, sale - entra
                FROM (SELECT dia::date AS dia, u.dni, time '07:50' + random() * interval '20 minutes' AS entra,
                             time '14:00' + random() * interval '60 minutes' AS sale
                      FROM usuarios u CROSS JOIN generate_series(CAST(:hoy AS date) - 60, CAST(:hoy AS date) - 1, interval '1 day') dia
                      WHERE extract(isodow FROM dia) < 6 AND random() < 0.95) t
                WHERE NOT EXISTS (SELECT 1 FROM fichajes f WHERE f.usuario_id = t.dni AND f.fecha = t.dia)
                """);
        return Map.of("ausencias", ausencias, "guardias", guardias, "fichajes", fichajes);
    }

    private int ejecutar(String sql) {
        return db.sql(sql).param("hoy", LocalDate.now(reloj)).update();
    }
}
