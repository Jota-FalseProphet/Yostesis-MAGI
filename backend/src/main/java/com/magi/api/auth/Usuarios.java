package com.magi.api.auth;

import java.util.Optional;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Repository;

@Repository
public class Usuarios {

    public record Cuenta(String dni, String nombre, String password, String rol) {
        public Usuario usuario() {
            return new Usuario(dni, nombre, "ADMIN".equals(rol));
        }

        /** Cambia con la contraseña: los tokens emitidos antes dejan de valer. */
        String huella() {
            return Integer.toHexString(password.hashCode());
        }
    }

    private final JdbcClient db;
    private final PasswordEncoder cifrador;

    Usuarios(JdbcClient db, PasswordEncoder cifrador) {
        this.db = db;
        this.cifrador = cifrador;
    }

    public Optional<Cuenta> buscar(String dni) {
        return db.sql("SELECT dni, nombre, coalesce(password, '!') AS password, rol FROM usuarios WHERE upper(dni) = upper(:dni)")
                .param("dni", dni).query(Cuenta.class).optional();
    }

    public boolean cambiarPassword(String dni, String nueva) {
        return db.sql("UPDATE usuarios SET password = :hash WHERE dni = :dni")
                .param("hash", cifrador.encode(nueva)).param("dni", dni).update() == 1;
    }
}
