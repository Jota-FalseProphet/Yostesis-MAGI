package com.magi.api.auth;

import static com.magi.api.comun.Errores.error;

import com.magi.api.comun.MagiProperties;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import java.security.Principal;
import java.time.Duration;
import java.util.Set;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseCookie;
import org.springframework.http.ResponseEntity;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/auth")
class AuthController {

    /** Contraseñas que estuvieron en el repositorio público: ya no sirven para entrar. */
    static final Set<String> PUBLICADAS = Set.of("admin", "1234", "changeme");

    record Login(@NotBlank(message = "Escribe tu usuario") String dni,
                 @NotBlank(message = "Escribe tu contraseña") String password) {}

    record Sesion(String token, Usuario usuario) {}

    record CambioPassword(@NotBlank(message = "Escribe tu contraseña actual") String actual,
                          @Size(min = 8, max = 64, message = "La nueva contraseña necesita entre 8 y 64 caracteres")
                          @NotBlank(message = "Escribe la nueva contraseña") String nueva) {}

    private final Usuarios usuarios;
    private final Tokens tokens;
    private final PasswordEncoder cifrador;
    private final MagiProperties props;
    private final FrenoLogin freno;

    AuthController(Usuarios usuarios, Tokens tokens, PasswordEncoder cifrador, MagiProperties props, FrenoLogin freno) {
        this.usuarios = usuarios;
        this.tokens = tokens;
        this.cifrador = cifrador;
        this.props = props;
        this.freno = freno;
    }

    @PostMapping("/login")
    ResponseEntity<Sesion> login(@Valid @RequestBody Login datos, HttpServletRequest peticion) {
        String dni = datos.dni().trim();
        String origen = peticion.getRemoteAddr() + "|" + dni.toUpperCase();
        freno.comprobar(origen);
        var cuenta = usuarios.buscar(dni)
                .filter(c -> cifrador.matches(datos.password(), c.password()))
                .orElse(null);
        if (cuenta == null) {
            freno.fallo(origen);
            throw error(HttpStatus.UNAUTHORIZED, "Usuario o contraseña incorrectos");
        }
        freno.acierto(origen);
        if (PUBLICADAS.contains(datos.password())) {
            throw error(HttpStatus.FORBIDDEN, "Esa contraseña se hizo pública. Pide una nueva a administración");
        }
        return conCookie(cuenta);
    }

    @PostMapping("/logout")
    ResponseEntity<Void> logout() {
        return ResponseEntity.noContent().header(HttpHeaders.SET_COOKIE, cookie("", Duration.ZERO)).build();
    }

    @GetMapping("/yo")
    Usuario yo(Principal yo) {
        return usuarios.buscar(yo.getName()).orElseThrow().usuario();
    }

    @PutMapping("/password")
    @ResponseStatus(HttpStatus.OK)
    ResponseEntity<Sesion> cambiar(@Valid @RequestBody CambioPassword datos, Principal yo) {
        var cuenta = usuarios.buscar(yo.getName()).orElseThrow();
        if (!cifrador.matches(datos.actual(), cuenta.password())) {
            throw error(HttpStatus.BAD_REQUEST, "La contraseña actual no es correcta");
        }
        usuarios.cambiarPassword(cuenta.dni(), datos.nueva());
        return conCookie(usuarios.buscar(cuenta.dni()).orElseThrow()); // el token anterior ya no vale
    }

    private ResponseEntity<Sesion> conCookie(Usuarios.Cuenta cuenta) {
        String token = tokens.emitir(cuenta);
        return ResponseEntity.ok()
                .header(HttpHeaders.SET_COOKIE, cookie(token, props.jwt().duracion()))
                .body(new Sesion(token, cuenta.usuario()));
    }

    private String cookie(String valor, Duration vida) {
        return ResponseCookie.from(Tokens.COOKIE, valor)
                .httpOnly(true).secure(props.cookieSegura()).sameSite("Strict").path("/api").maxAge(vida)
                .build().toString();
    }
}
