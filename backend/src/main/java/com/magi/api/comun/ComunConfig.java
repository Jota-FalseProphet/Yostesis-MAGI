package com.magi.api.comun;

import java.time.Clock;
import java.time.ZoneId;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
class ComunConfig {
    /** La hora del centro. El servidor va en UTC: con su reloj los fichajes salían con una o dos horas menos. */
    @Bean
    Clock reloj() {
        return Clock.system(ZoneId.of("Europe/Madrid"));
    }
}
