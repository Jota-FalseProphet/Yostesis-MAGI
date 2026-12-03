package com.magi.api.auth;

import com.magi.api.comun.MagiProperties;
import org.slf4j.LoggerFactory;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

/** Si «admin» sigue con una contraseña publicada, le pone la de MAGI_ADMIN_PASSWORD. */
@Component
class RescateAdmin implements ApplicationRunner {

    private final Usuarios usuarios;
    private final PasswordEncoder cifrador;
    private final MagiProperties props;

    RescateAdmin(Usuarios usuarios, PasswordEncoder cifrador, MagiProperties props) {
        this.usuarios = usuarios;
        this.cifrador = cifrador;
        this.props = props;
    }

    @Override
    public void run(ApplicationArguments args) {
        if (props.adminPassword() == null || props.adminPassword().isBlank()) return;
        usuarios.buscar("admin")
                .filter(c -> AuthController.PUBLICADAS.stream().anyMatch(p -> cifrador.matches(p, c.password())))
                .ifPresent(c -> {
                    usuarios.cambiarPassword(c.dni(), props.adminPassword());
                    LoggerFactory.getLogger(RescateAdmin.class).info("Contraseña de admin renovada");
                });
    }
}
