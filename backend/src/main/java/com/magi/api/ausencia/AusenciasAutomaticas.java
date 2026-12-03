package com.magi.api.ausencia;

import com.magi.api.comun.MagiProperties;
import java.time.Clock;
import java.time.LocalDateTime;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

/**
 * Apunta como ausente a quien tenía clase y no ha fichado. La versión anterior comparaba «Lunes» con
 * «L» y no encontraba nunca a nadie. Apagado por defecto: MAGI_AUSENCIAS_AUTO=true para usarlo.
 */
@Component
@ConditionalOnProperty("magi.ausencias.automaticas")
class AusenciasAutomaticas {

    private static final Logger LOG = LoggerFactory.getLogger(AusenciasAutomaticas.class);

    private final JdbcClient db;
    private final Clock reloj;
    private final MagiProperties props;

    AusenciasAutomaticas(JdbcClient db, Clock reloj, MagiProperties props) {
        this.db = db;
        this.reloj = reloj;
        this.props = props;
    }

    @Scheduled(fixedDelayString = "PT1M")
    @Transactional
    void revisar() {
        // La gracia se resta a fecha y hora juntas: pasada la medianoche mira aún el día anterior.
        LocalDateTime limite = LocalDateTime.now(reloj).minus(props.ausencias().gracia());
        int nuevas = db.sql("""
                WITH faltan AS (
                  SELECT ds.id_docent, ds.id_sessio
                  FROM docent_sessio ds
                  JOIN sessions_horari sh ON sh.id_sessio = ds.id_sessio
                  JOIN docent d ON d.id_docent = ds.id_docent
                  WHERE sh.dia_setmana IN (:dias) AND sh.hora_desde <= :hora
                    AND NOT EXISTS (SELECT 1 FROM fichajes f
                                    WHERE f.usuario_id = d.document AND f.fecha = :dia AND f.hora_inicio <= sh.hora_fins
                                      AND coalesce(f.hora_fin, sh.hora_fins) >= sh.hora_desde)
                ), creadas AS (
                  INSERT INTO ausencies (id_docent, fecha_ausencia, is_full_day, motivo)
                  SELECT DISTINCT id_docent, CAST(:dia AS date), false, 'OTROS' FROM faltan
                  ON CONFLICT (id_docent, fecha_ausencia) DO UPDATE SET id_docent = EXCLUDED.id_docent
                  RETURNING id_ausencia, id_docent
                )
                INSERT INTO ausencies_sessio (id_ausencia, id_sessio)
                SELECT c.id_ausencia, f.id_sessio FROM creadas c JOIN faltan f ON f.id_docent = c.id_docent
                ON CONFLICT DO NOTHING
                """).param("dias", Ausencias.claves(limite.toLocalDate())).param("dia", limite.toLocalDate())
                .param("hora", limite.toLocalTime()).update();
        if (nuevas > 0) LOG.info("Clases sin docente detectadas: {}", nuevas);
    }
}
