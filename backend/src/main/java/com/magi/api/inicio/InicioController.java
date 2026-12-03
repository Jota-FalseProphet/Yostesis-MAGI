package com.magi.api.inicio;

import com.magi.api.fichaje.Fichajes;
import com.magi.api.guardia.Guardias;
import java.security.Principal;
import java.time.Clock;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.util.List;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

/** Todo lo que pinta la pantalla de inicio, en una sola llamada. */
@RestController
class InicioController {

    record Resumen(long libres, long cubiertas, long perdidas, long mias) {}

    record Inicio(LocalDate fecha, Fichajes.Hoy fichaje, List<Fichajes.Dia> semana, Resumen guardias,
                  List<Guardias.Guardia> proximas) {}

    private final Fichajes fichajes;
    private final Guardias guardias;
    private final Clock reloj;

    InicioController(Fichajes fichajes, Guardias guardias, Clock reloj) {
        this.fichajes = fichajes;
        this.guardias = guardias;
        this.reloj = reloj;
    }

    @GetMapping("/api/inicio")
    Inicio inicio(Principal yo) {
        LocalDate hoy = LocalDate.now(reloj);
        LocalDate lunes = hoy.with(DayOfWeek.MONDAY);
        var lista = guardias.delDia(hoy, yo.getName());
        return new Inicio(hoy, fichajes.hoy(yo.getName()), fichajes.dias(yo.getName(), lunes, lunes.plusDays(4)),
                new Resumen(cuenta(lista, "LIBRE"), cuenta(lista, "CUBIERTA"), cuenta(lista, "PERDIDA"),
                        lista.stream().filter(Guardias.Guardia::mia).count()),
                lista.stream().filter(g -> g.mia() || g.estado().equals("LIBRE")).limit(4).toList());
    }

    private static long cuenta(List<Guardias.Guardia> lista, String estado) {
        return lista.stream().filter(g -> g.estado().equals(estado)).count();
    }
}
