package com.magi.api;

import com.magi.api.demo.DatosDemo;
import io.zonky.test.db.postgres.embedded.EmbeddedPostgres;
import java.io.IOException;
import java.time.Clock;
import java.time.DayOfWeek;
import java.time.Duration;
import java.time.LocalTime;
import java.time.ZonedDateTime;
import javax.sql.DataSource;
import org.springframework.boot.ApplicationRunner;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Primary;

/**
 * La API con un PostgreSQL de usar y tirar y un centro inventado: {@code ./mvnw spring-boot:test-run}.
 * El reloj se pone a las 10:20 de un día lectivo para que haya guardias en juego a cualquier hora.
 */
public class DevServer {

    public static void main(String[] args) {
        SpringApplication.from(MagiApplication::main).with(Entorno.class).run("--spring.profiles.active=dev");
    }

    @TestConfiguration(proxyBeanMethods = false)
    public static class Entorno {

        @Bean(destroyMethod = "close")
        EmbeddedPostgres postgres() throws IOException {
            return EmbeddedPostgres.start();
        }

        @Bean
        DataSource dataSource(EmbeddedPostgres pg) {
            return pg.getPostgresDatabase();
        }

        @Bean
        @Primary
        Clock relojDeClase(Clock reloj) {
            var ahora = ZonedDateTime.now(reloj);
            var clase = ahora.with(LocalTime.of(10, 20));
            while (clase.getDayOfWeek().compareTo(DayOfWeek.FRIDAY) > 0) clase = clase.plusDays(1);
            return Clock.offset(reloj, Duration.between(ahora, clase));
        }

        @Bean
        ApplicationRunner rellenar(DatosDemo demo) {
            return a -> demo.rellenar();
        }
    }
}
