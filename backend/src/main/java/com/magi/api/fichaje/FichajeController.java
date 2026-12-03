package com.magi.api.fichaje;

import java.security.Principal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/fichajes")
class FichajeController {

    private final Fichajes fichajes;

    FichajeController(Fichajes fichajes) {
        this.fichajes = fichajes;
    }

    @GetMapping("/hoy")
    Fichajes.Hoy hoy(Principal yo) {
        return fichajes.hoy(yo.getName());
    }

    @PostMapping("/entrada")
    Fichajes.Hoy entrar(Principal yo) {
        return fichajes.entrar(yo.getName());
    }

    @PostMapping("/salida")
    Fichajes.Hoy salir(Principal yo) {
        return fichajes.salir(yo.getName());
    }
}
