package com.magi.api.docente;

import static com.magi.api.comun.Errores.error;

import com.magi.api.auth.Usuarios;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

/** Altas y contraseñas del profesorado. Solo administración: antes cualquiera podía crearse una cuenta. */
@RestController
@RequestMapping("/api")
@PreAuthorize("hasRole('ADMIN')")
public class DocenteController {

    public record Docente(int id, String dni, String nombre) {}

    public record Grupo(int id, String nombre) {}

    public record Nuevo(
            @NotBlank(message = "Escribe el DNI")
            @Pattern(regexp = "(?i)[XYZ]?[0-9]{7,8}[A-Z]", message = "El DNI no tiene un formato válido") String dni,
            @NotBlank(message = "Escribe el nombre") @Size(max = 60, message = "El nombre es muy largo") String nombre,
            @NotBlank(message = "Escribe los apellidos") @Size(max = 60, message = "Los apellidos son muy largos") String apellidos,
            @NotBlank(message = "Escribe una contraseña")
            @Size(min = 8, max = 64, message = "La contraseña necesita entre 8 y 64 caracteres") String password) {}

    public record Password(
            @NotBlank(message = "Escribe una contraseña")
            @Size(min = 8, max = 64, message = "La contraseña necesita entre 8 y 64 caracteres") String password) {}

    private final JdbcClient db;
    private final Usuarios usuarios;

    public DocenteController(JdbcClient db, Usuarios usuarios) {
        this.db = db;
        this.usuarios = usuarios;
    }

    @GetMapping("/docentes")
    public List<Docente> docentes() {
        return db.sql("""
                SELECT id_docent AS id, document AS dni,
                       coalesce(nullif(concat_ws(' ', nom, cognom1, cognom2), ''), document) AS nombre
                FROM docent ORDER BY nombre
                """).query(Docente.class).list();
    }

    @GetMapping("/grupos")
    public List<Grupo> grupos() {
        return db.sql("SELECT id_grupo AS id, nombre FROM grupo ORDER BY nombre").query(Grupo.class).list();
    }

    @PostMapping("/docentes")
    @ResponseStatus(HttpStatus.CREATED)
    @Transactional
    public void crear(@Valid @RequestBody Nuevo n) {
        String dni = n.dni().toUpperCase();
        if (usuarios.buscar(dni).isPresent()) throw error(HttpStatus.CONFLICT, "Ya hay un usuario con ese DNI");
        // Un trigger crea su ficha de docente a partir del usuario.
        db.sql("INSERT INTO usuarios (dni, nombre, password, rol) VALUES (:dni, :nombre, '!', 'PROFESOR')")
                .param("dni", dni).param("nombre", n.nombre().trim()).update();
        db.sql("UPDATE docent SET nom = :nombre, cognom1 = :apellidos WHERE document = :dni")
                .param("nombre", n.nombre().trim()).param("apellidos", n.apellidos().trim()).param("dni", dni).update();
        usuarios.cambiarPassword(dni, n.password());
    }

    @PutMapping("/docentes/{dni}/password")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void password(@PathVariable String dni, @Valid @RequestBody Password datos) {
        if (!usuarios.cambiarPassword(dni, datos.password())) throw error(HttpStatus.NOT_FOUND, "No existe ese usuario");
    }
}
