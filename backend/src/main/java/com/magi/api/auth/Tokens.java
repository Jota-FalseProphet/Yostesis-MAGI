package com.magi.api.auth;

import com.magi.api.comun.MagiProperties;
import com.nimbusds.jose.jwk.source.ImmutableSecret;
import java.nio.charset.StandardCharsets;
import java.security.SecureRandom;
import java.time.Instant;
import javax.crypto.SecretKey;
import javax.crypto.spec.SecretKeySpec;
import org.slf4j.LoggerFactory;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.JwsHeader;
import org.springframework.security.oauth2.jwt.JwtClaimsSet;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.oauth2.jwt.JwtEncoderParameters;
import org.springframework.security.oauth2.jwt.NimbusJwtDecoder;
import org.springframework.security.oauth2.jwt.NimbusJwtEncoder;

/** Firma y verifica las sesiones (JWT HS256). */
@Configuration
public class Tokens {

    static final String COOKIE = "magi_sesion";
    static final String HUELLA = "h";

    private final MagiProperties.Jwt config;
    private final SecretKey clave;

    Tokens(MagiProperties props) {
        this.config = props.jwt();
        byte[] bytes = config.secreto().getBytes(StandardCharsets.UTF_8);
        if (bytes.length == 0) {
            LoggerFactory.getLogger(Tokens.class)
                    .warn("MAGI_JWT_SECRET sin definir: las sesiones se cerrarán al reiniciar");
            bytes = new byte[32];
            new SecureRandom().nextBytes(bytes);
        } else if (bytes.length < 32) {
            throw new IllegalStateException("MAGI_JWT_SECRET necesita al menos 32 caracteres");
        }
        this.clave = new SecretKeySpec(bytes, "HmacSHA256");
    }

    String emitir(Usuarios.Cuenta cuenta) {
        Instant ahora = Instant.now();
        var claims = JwtClaimsSet.builder()
                .subject(cuenta.dni())
                .issuedAt(ahora)
                .expiresAt(ahora.plus(config.duracion()))
                .claim(HUELLA, cuenta.huella())
                .build();
        return new NimbusJwtEncoder(new ImmutableSecret<>(clave))
                .encode(JwtEncoderParameters.from(JwsHeader.with(MacAlgorithm.HS256).build(), claims))
                .getTokenValue();
    }

    @Bean
    JwtDecoder verificador() {
        return NimbusJwtDecoder.withSecretKey(clave).macAlgorithm(MacAlgorithm.HS256).build();
    }
}
