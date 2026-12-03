package com.magi.api.ausencia;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/ausencias")
@PreAuthorize("hasRole('ADMIN')")
class AusenciaController {

    record Nueva(@NotNull(message = "Elige un docente") Integer idDocente,
                 @NotNull(message = "Elige una fecha") LocalDate fecha,
                 @NotNull(message = "Elige un motivo") Ausencias.Motivo motivo,
                 boolean diaCompleto, List<Integer> sesiones) {}

    private final Ausencias ausencias;

    AusenciaController(Ausencias ausencias) {
        this.ausencias = ausencias;
    }

    @GetMapping("/sesiones")
    List<Ausencias.Sesion> sesiones(@RequestParam int idDocente, @RequestParam LocalDate fecha) {
        return ausencias.sesiones(idDocente, fecha);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    Map<String, Integer> registrar(@Valid @RequestBody Nueva n) {
        return Map.of("id", ausencias.registrar(n.idDocente(), n.fecha(), n.motivo(), n.diaCompleto(), n.sesiones()));
    }
}
