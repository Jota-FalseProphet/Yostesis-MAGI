package com.magi.api.comun;

import java.time.Duration;
import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties("magi")
public record MagiProperties(Jwt jwt, boolean cookieSegura, String adminPassword, Ausencias ausencias, boolean demo) {
    public record Jwt(String secreto, Duration duracion) {}
    public record Ausencias(boolean automaticas, Duration gracia) {}
}
