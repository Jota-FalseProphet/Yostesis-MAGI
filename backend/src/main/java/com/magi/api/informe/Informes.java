package com.magi.api.informe;

import static com.magi.api.comun.Errores.error;

import com.lowagie.text.Document;
import com.lowagie.text.Font;
import com.lowagie.text.PageSize;
import com.lowagie.text.Paragraph;
import com.lowagie.text.Phrase;
import com.lowagie.text.pdf.PdfPCell;
import com.lowagie.text.pdf.PdfPTable;
import com.lowagie.text.pdf.PdfWriter;
import java.awt.Color;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.sql.Types;
import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import org.dhatim.fastexcel.Workbook;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Service;

@Service
class Informes {

    record Fila(LocalDate fecha, LocalTime desde, LocalTime hasta, String docente, String grupo, String cubre) {}

    record Filtro(LocalDate desde, LocalDate hasta, Integer idDocente, Integer idGrupo) {}

    private static final DateTimeFormatter DIA = DateTimeFormatter.ofPattern("dd/MM/yyyy");
    private static final List<String> COLUMNAS = List.of("Fecha", "Hora", "Docente", "Grupo", "Guardia");

    private final JdbcClient db;
    private final Clock reloj;

    Informes(JdbcClient db, Clock reloj) {
        this.db = db;
        this.reloj = reloj;
    }

    List<Fila> faltas(Filtro f) {
        if (f.desde() == null || f.hasta() == null || f.hasta().isBefore(f.desde())
                || f.desde().plusDays(400).isBefore(f.hasta())) {
            throw error(HttpStatus.BAD_REQUEST, "El periodo no es válido (como mucho, un curso)");
        }
        return db.sql("""
                SELECT fecha, hora_desde AS desde, hora_fins AS hasta, docente, grupo,
                       nullif(trim(docente_guardia), '') AS cubre
                FROM vw_faltas
                WHERE fecha BETWEEN :desde AND :hasta
                  AND (CAST(:docente AS int) IS NULL OR id_docente = :docente)
                  AND (CAST(:grupo AS int) IS NULL OR id_grupo = :grupo)
                ORDER BY fecha DESC, hora_desde, docente
                """).param("desde", f.desde()).param("hasta", f.hasta())
                .param("docente", f.idDocente(), Types.INTEGER).param("grupo", f.idGrupo(), Types.INTEGER)
                .query(Fila.class).list();
    }

    private List<String> celdas(Fila f) {
        boolean pasada = f.fecha().atTime(f.hasta()).isBefore(LocalDateTime.now(reloj));
        return List.of(f.fecha().format(DIA), f.desde() + " - " + f.hasta(), f.docente(),
                f.grupo() == null ? "" : f.grupo(), f.cubre() != null ? f.cubre() : pasada ? "Sin cubrir" : "Por cubrir");
    }

    byte[] pdf(Filtro filtro) {
        var filas = faltas(filtro);
        var salida = new ByteArrayOutputStream();
        var doc = new Document(PageSize.A4, 36, 36, 40, 36);
        PdfWriter.getInstance(doc, salida);
        doc.open();
        doc.add(new Paragraph("M.A.G.I · Informe de faltas", new Font(Font.HELVETICA, 18, Font.BOLD)));
        var resumen = new Paragraph("Del " + filtro.desde().format(DIA) + " al " + filtro.hasta().format(DIA) + " · "
                + filas.size() + " clases · " + filas.stream().filter(f -> f.cubre() != null).count() + " cubiertas",
                new Font(Font.HELVETICA, 10, Font.NORMAL, Color.GRAY));
        resumen.setSpacingAfter(14);
        doc.add(resumen);

        var tabla = new PdfPTable(new float[] {2, 2.4f, 4, 1.8f, 4});
        tabla.setWidthPercentage(100);
        tabla.setHeaderRows(1);
        COLUMNAS.forEach(c -> tabla.addCell(celda(c, new Font(Font.HELVETICA, 9, Font.BOLD), new Color(255, 201, 19))));
        var normal = new Font(Font.HELVETICA, 9);
        for (int i = 0; i < filas.size(); i++) {
            Color fondo = i % 2 == 0 ? Color.WHITE : new Color(248, 248, 246);
            celdas(filas.get(i)).forEach(t -> tabla.addCell(celda(t, normal, fondo)));
        }
        doc.add(tabla);
        doc.close();
        return salida.toByteArray();
    }

    private static PdfPCell celda(String texto, Font fuente, Color fondo) {
        var celda = new PdfPCell(new Phrase(texto, fuente));
        celda.setBackgroundColor(fondo);
        celda.setBorderColor(new Color(230, 230, 226));
        celda.setPadding(5);
        return celda;
    }

    byte[] excel(Filtro filtro) throws IOException {
        var filas = faltas(filtro);
        var salida = new ByteArrayOutputStream();
        try (var libro = new Workbook(salida, "MAGI", "2.0")) {
            var hoja = libro.newWorksheet("Faltas");
            for (int c = 0; c < COLUMNAS.size(); c++) {
                hoja.value(0, c, COLUMNAS.get(c));
                hoja.width(c, c == 2 || c == 4 ? 32 : 16);
            }
            hoja.range(0, 0, 0, COLUMNAS.size() - 1).style().bold().fillColor("FFC913").set();
            hoja.freezePane(0, 1);
            for (int f = 0; f < filas.size(); f++) {
                var celdas = celdas(filas.get(f));
                for (int c = 0; c < celdas.size(); c++) hoja.value(f + 1, c, celdas.get(c));
            }
        }
        return salida.toByteArray();
    }
}
