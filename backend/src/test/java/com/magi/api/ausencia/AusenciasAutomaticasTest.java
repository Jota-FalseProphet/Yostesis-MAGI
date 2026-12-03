package com.magi.api.ausencia;

import static org.assertj.core.api.Assertions.assertThat;

import com.magi.api.DevServer;
import com.magi.api.comun.MagiProperties;
import java.time.Clock;
import java.time.LocalDate;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.annotation.Transactional;

@SpringBootTest
@ActiveProfiles("dev")
@Import(DevServer.Entorno.class)
@Transactional
class AusenciasAutomaticasTest {

    @Autowired JdbcClient db;
    @Autowired Clock reloj;
    @Autowired MagiProperties props;

    @Test
    void apuntaSoloAQuienTeniaClaseYNoHaFichado() {
        LocalDate hoy = LocalDate.now(reloj);
        String presente = db.sql("SELECT document FROM docent ORDER BY id_docent DESC LIMIT 1").query(String.class).single();
        db.sql("DELETE FROM guardies WHERE fecha_guardia = :hoy").param("hoy", hoy).update();
        db.sql("DELETE FROM ausencies_sessio WHERE id_ausencia IN (SELECT id_ausencia FROM ausencies WHERE fecha_ausencia = :hoy)").param("hoy", hoy).update();
        db.sql("DELETE FROM ausencies WHERE fecha_ausencia = :hoy").param("hoy", hoy).update();
        db.sql("INSERT INTO fichajes (fecha, hora_inicio, usuario_id) VALUES (:hoy, '07:55', :dni)").param("hoy", hoy).param("dni", presente).update();

        var tarea = new AusenciasAutomaticas(db, reloj, props);
        tarea.revisar();
        int primera = ausentes(hoy);
        tarea.revisar();

        assertThat(primera).isPositive().isEqualTo(ausentes(hoy));
        assertThat(db.sql("SELECT count(*) FROM ausencies a JOIN docent d USING (id_docent) WHERE fecha_ausencia = :hoy AND d.document = :dni")
                .param("hoy", hoy).param("dni", presente).query(Integer.class).single()).isZero();
    }

    private int ausentes(LocalDate hoy) {
        return db.sql("SELECT count(*) FROM ausencies_sessio s JOIN ausencies a USING (id_ausencia) WHERE fecha_ausencia = :hoy")
                .param("hoy", hoy).query(Integer.class).single();
    }
}
