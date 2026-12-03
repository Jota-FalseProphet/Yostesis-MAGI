package com.magi.api.auth;

import jakarta.servlet.DispatcherType;
import jakarta.servlet.http.HttpServletRequest;
import java.util.List;
import java.util.Set;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.oauth2.server.resource.InvalidBearerTokenException;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.web.util.WebUtils;

@Configuration
@EnableMethodSecurity
class Seguridad {

    private static final Set<String> SOLO_LECTURA = Set.of("GET", "HEAD", "OPTIONS");

    @Bean
    SecurityFilterChain filtros(HttpSecurity http, Usuarios usuarios) throws Exception {
        return http
                .csrf(AbstractHttpConfigurer::disable) // ver token(): la cookie exige la cabecera X-Magi
                .sessionManagement(s -> s.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .authorizeHttpRequests(a -> a
                        .dispatcherTypeMatchers(DispatcherType.ERROR).permitAll()
                        .requestMatchers(HttpMethod.POST, "/api/auth/login", "/api/auth/logout").permitAll()
                        .requestMatchers("/actuator/health/**").permitAll()
                        .anyRequest().authenticated())
                .oauth2ResourceServer(o -> o
                        .bearerTokenResolver(Seguridad::token)
                        .jwt(j -> j.jwtAuthenticationConverter(jwt -> {
                            // Se mira la cuenta en cada petición: un cambio de rol o de contraseña vale al momento.
                            var cuenta = usuarios.buscar(jwt.getSubject())
                                    .filter(c -> c.huella().equals(jwt.getClaimAsString(Tokens.HUELLA)))
                                    .orElseThrow(() -> new InvalidBearerTokenException("Sesión caducada"));
                            var roles = cuenta.usuario().admin()
                                    ? List.of(new SimpleGrantedAuthority("ROLE_ADMIN"))
                                    : List.<SimpleGrantedAuthority>of();
                            return new JwtAuthenticationToken(jwt, roles, cuenta.dni());
                        })))
                .build();
    }

    /**
     * La app manda el token en Authorization; la web, en una cookie HttpOnly. Con cookie, cualquier
     * cambio exige además la cabecera X-Magi, que otra página no puede añadir (protección CSRF).
     */
    private static String token(HttpServletRequest peticion) {
        if (peticion.getRequestURI().matches("/api/auth/log(in|out)")) return null;
        String cabecera = peticion.getHeader(HttpHeaders.AUTHORIZATION);
        if (cabecera != null && cabecera.startsWith("Bearer ")) return cabecera.substring(7);
        var cookie = WebUtils.getCookie(peticion, Tokens.COOKIE);
        if (cookie == null || cookie.getValue().isBlank()) return null;
        boolean segura = SOLO_LECTURA.contains(peticion.getMethod()) || peticion.getHeader("X-Magi") != null;
        return segura ? cookie.getValue() : null;
    }

    @Bean
    static PasswordEncoder cifrador() {
        return new BCryptPasswordEncoder();
    }
}
