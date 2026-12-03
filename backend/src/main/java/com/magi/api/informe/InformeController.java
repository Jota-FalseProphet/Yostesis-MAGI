package com.magi.api.informe;

import java.io.IOException;
import java.util.List;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/informes")
@PreAuthorize("hasRole('ADMIN')")
class InformeController {

    private final Informes informes;

    InformeController(Informes informes) {
        this.informes = informes;
    }

    @GetMapping("/faltas")
    List<Informes.Fila> faltas(Informes.Filtro f) {
        return informes.faltas(f);
    }

    @GetMapping("/faltas.pdf")
    ResponseEntity<byte[]> pdf(Informes.Filtro f) {
        return fichero(informes.pdf(f), f, "pdf", MediaType.APPLICATION_PDF);
    }

    @GetMapping("/faltas.xlsx")
    ResponseEntity<byte[]> excel(Informes.Filtro f) throws IOException {
        return fichero(informes.excel(f), f, "xlsx",
                MediaType.parseMediaType("application/vnd.openxmlformats-officedocument.spreadsheetml.sheet"));
    }

    private static ResponseEntity<byte[]> fichero(byte[] datos, Informes.Filtro f, String ext, MediaType tipo) {
        var nombre = "faltas_" + f.desde() + "_" + f.hasta() + "." + ext;
        return ResponseEntity.ok().contentType(tipo)
                .header(HttpHeaders.CONTENT_DISPOSITION, ContentDisposition.attachment().filename(nombre).build().toString())
                .body(datos);
    }
}
