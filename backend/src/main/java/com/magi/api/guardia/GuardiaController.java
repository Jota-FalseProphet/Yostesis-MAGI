package com.magi.api.guardia;

import java.security.Principal;
import java.time.Clock;
import java.time.LocalDate;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/guardias")
class GuardiaController {

    private final Guardias guardias;
    private final Clock reloj;

    GuardiaController(Guardias guardias, Clock reloj) {
        this.guardias = guardias;
        this.reloj = reloj;
    }

    @GetMapping
    List<Guardias.Guardia> delDia(@RequestParam(required = false) LocalDate fecha, Principal yo) {
        return guardias.delDia(fecha == null ? LocalDate.now(reloj) : fecha, yo.getName());
    }

    /** Las mías; administración ve las de todo el mundo. */
    @GetMapping("/historico")
    List<Guardias.Hecha> historico(Authentication yo) {
        boolean admin = yo.getAuthorities().stream().anyMatch(a -> a.getAuthority().equals("ROLE_ADMIN"));
        return guardias.historico(admin ? null : yo.getName());
    }

    @PostMapping("/{idSesion}")
    @ResponseStatus(HttpStatus.CREATED)
    void cubrir(@PathVariable int idSesion, Principal yo) {
        guardias.cubrir(idSesion, yo.getName());
    }
}
