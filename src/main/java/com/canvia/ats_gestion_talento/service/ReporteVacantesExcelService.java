package com.canvia.ats_gestion_talento.service;

import com.canvia.ats_gestion_talento.entity.Vacante;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.apache.poi.ss.usermodel.*;
import org.apache.poi.ss.util.CellRangeAddress;
import org.apache.poi.ss.util.WorkbookUtil;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class ReporteVacantesExcelService {
    private final VacanteService vacanteService;
    private final PostulacionService postulacionService;

    private static final String[] COLUMNAS = {
        "ID", "Puesto", "Área", "Ubicación", "Modalidad", "Estado",
        "Fecha publicación", "Fecha cierre", "Reclutador", "Correo reclutador", "Postulaciones"
    };

    public byte[] exportar() throws IOException {
        List<Vacante> vacantes = vacanteService.listarTodas();
        long totalPostulaciones = 0;
        long publicadas = 0;
        for (Vacante vacante : vacantes) {
            totalPostulaciones += postulacionService.contarPorVacante(vacante.getIdVacante());
            if ("PUBLICADA".equalsIgnoreCase(vacante.getEstado())) publicadas++;
        }

        try (XSSFWorkbook libro = new XSSFWorkbook();
             ByteArrayOutputStream salida = new ByteArrayOutputStream()) {
            Sheet hoja = libro.createSheet(WorkbookUtil.createSafeSheetName("Directorio de vacantes"));
            hoja.setDisplayGridlines(false);
            hoja.setDefaultRowHeightInPoints(21);

            CellStyle titulo = estilo(libro, "FFFFFF", "172B4D", true, 20);
            CellStyle subtitulo = estilo(libro, "C8D9F6", "172B4D", false, 11);
            CellStyle kpiEtiqueta = estilo(libro, "51627A", "EAF2FF", true, 11);
            CellStyle kpiValor = estilo(libro, "142944", "EAF2FF", true, 17);
            CellStyle cabecera = estilo(libro, "FFFFFF", "2455A4", true, 11);
            CellStyle impar = estilo(libro, "243247", "FFFFFF", false, 10);
            CellStyle par = estilo(libro, "243247", "F2F6FD", false, 10);
            CellStyle fechaImpar = libro.createCellStyle();
            fechaImpar.cloneStyleFrom(impar);
            fechaImpar.setDataFormat(libro.getCreationHelper().createDataFormat().getFormat("dd/mm/yyyy"));
            CellStyle fechaPar = libro.createCellStyle();
            fechaPar.cloneStyleFrom(par);
            fechaPar.setDataFormat(libro.getCreationHelper().createDataFormat().getFormat("dd/mm/yyyy"));
            CellStyle estadoPublicado = estilo(libro, "107044", "E5F6EA", true, 10);
            CellStyle estadoPausado = estilo(libro, "8C550F", "FFF0D2", true, 10);
            CellStyle estadoCerrado = estilo(libro, "A62E40", "FFE8EC", true, 10);

            Row fila0 = hoja.createRow(0);
            fila0.setHeightInPoints(37);
            hoja.addMergedRegion(new CellRangeAddress(0, 0, 0, 10));
            celda(fila0, 0, "CANVIA ATS  |  DIRECTORIO DE VACANTES", titulo);
            pintarRango(fila0, 1, 10, titulo);

            Row fila1 = hoja.createRow(1);
            fila1.setHeightInPoints(27);
            hoja.addMergedRegion(new CellRangeAddress(1, 1, 0, 10));
            celda(fila1, 0, "Reporte de oportunidades laborales  ·  Generado: " +
                    LocalDateTime.now().format(DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm")), subtitulo);
            pintarRango(fila1, 1, 10, subtitulo);

            indicador(hoja, 3, 0, 2, "TOTAL VACANTES", vacantes.size(), kpiEtiqueta, kpiValor);
            indicador(hoja, 3, 4, 6, "PUBLICADAS", publicadas, kpiEtiqueta, kpiValor);
            indicador(hoja, 3, 8, 10, "POSTULACIONES", totalPostulaciones, kpiEtiqueta, kpiValor);

            final int encabezadoFila = 7;
            Row encabezado = hoja.createRow(encabezadoFila);
            encabezado.setHeightInPoints(30);
            for (int col = 0; col < COLUMNAS.length; col++) {
                celda(encabezado, col, COLUMNAS[col], cabecera);
            }

            int filaNumero = encabezadoFila + 1;
            for (Vacante v : vacantes) {
                Row fila = hoja.createRow(filaNumero++);
                fila.setHeightInPoints(25);
                CellStyle cuerpo = fila.getRowNum() % 2 == 0 ? par : impar;
                CellStyle fecha = fila.getRowNum() % 2 == 0 ? fechaPar : fechaImpar;
                var reclutador = v.getReclutador();
                numero(fila, 0, v.getIdVacante(), cuerpo);
                celda(fila, 1, v.getTitulo(), cuerpo);
                celda(fila, 2, v.getArea(), cuerpo);
                celda(fila, 3, v.getUbicacion(), cuerpo);
                celda(fila, 4, v.getModalidad(), cuerpo);
                String estado = v.getEstado() == null ? "" : v.getEstado();
                celda(fila, 5, estado, "PUBLICADA".equalsIgnoreCase(estado) ? estadoPublicado :
                        "PAUSADA".equalsIgnoreCase(estado) ? estadoPausado :
                        "CERRADA".equalsIgnoreCase(estado) ? estadoCerrado : cuerpo);
                fecha(fila, 6, v.getFechaPublicacion(), fecha);
                fecha(fila, 7, v.getFechaCierre(), fecha);
                celda(fila, 8, reclutador == null ? "" :
                        reclutador.getNombres() + " " + reclutador.getApellidos(), cuerpo);
                celda(fila, 9, reclutador == null ? "" : reclutador.getCorreo(), cuerpo);
                numero(fila, 10, postulacionService.contarPorVacante(v.getIdVacante()), cuerpo);
            }

            int[] anchos = {11, 46, 28, 25, 17, 18, 22, 20, 28, 37, 20};
            for (int i = 0; i < anchos.length; i++) hoja.setColumnWidth(i, anchos[i] * 256);
            hoja.createFreezePane(0, encabezadoFila + 1);
            // Al menos una fila de datos es necesaria para que el rango de filtros sea válido.
            hoja.setAutoFilter(new CellRangeAddress(encabezadoFila, Math.max(encabezadoFila + 1, filaNumero - 1), 0, 10));
            hoja.setPrintGridlines(false);
            hoja.setFitToPage(true);
            hoja.getPrintSetup().setLandscape(true);
            libro.write(salida);
            return salida.toByteArray();
        }
    }

    private static CellStyle estilo(Workbook libro, String colorFuente, String fondo, boolean negrita, int puntos) {
        org.apache.poi.xssf.usermodel.XSSFCellStyle estilo = (org.apache.poi.xssf.usermodel.XSSFCellStyle) libro.createCellStyle();
        estilo.setFillForegroundColor(new org.apache.poi.xssf.usermodel.XSSFColor(
            java.awt.Color.decode("#" + fondo), null));
        estilo.setFillPattern(FillPatternType.SOLID_FOREGROUND);
        estilo.setVerticalAlignment(VerticalAlignment.CENTER);
        estilo.setAlignment(HorizontalAlignment.LEFT);
        estilo.setIndention((short) 1);
        Font font = libro.createFont();
        font.setBold(negrita);
        font.setFontHeightInPoints((short) puntos);
        ((org.apache.poi.xssf.usermodel.XSSFFont) font).setColor(
            new org.apache.poi.xssf.usermodel.XSSFColor(java.awt.Color.decode("#" + colorFuente), null));
        estilo.setFont(font);
        return estilo;
    }

    private static void indicador(Sheet hoja, int inicio, int colInicial, int colFinal, String etiqueta,
                                  long valor, CellStyle etiquetaEstilo, CellStyle valorEstilo) {
        Row titulos = hoja.getRow(inicio) == null ? hoja.createRow(inicio) : hoja.getRow(inicio);
        Row valores = hoja.getRow(inicio + 1) == null ? hoja.createRow(inicio + 1) : hoja.getRow(inicio + 1);
        titulos.setHeightInPoints(24);
        valores.setHeightInPoints(40);
        hoja.addMergedRegion(new CellRangeAddress(inicio, inicio, colInicial, colFinal));
        hoja.addMergedRegion(new CellRangeAddress(inicio + 1, inicio + 1, colInicial, colFinal));
        celda(titulos, colInicial, etiqueta, etiquetaEstilo);
        celda(valores, colInicial, String.valueOf(valor), valorEstilo);
        pintarRango(titulos, colInicial + 1, colFinal, etiquetaEstilo);
        pintarRango(valores, colInicial + 1, colFinal, valorEstilo);
    }

    private static void pintarRango(Row fila, int desde, int hasta, CellStyle estilo) {
        for (int col = desde; col <= hasta; col++) {
            fila.createCell(col).setCellStyle(estilo);
        }
    }

    private static void celda(Row fila, int col, String valor, CellStyle estilo) {
        Cell c = fila.createCell(col);
        // Los valores de usuario se guardan como texto, nunca como fórmulas.
        c.setCellValue(valor == null ? "" : valor);
        c.setCellStyle(estilo);
    }

    private static void numero(Row fila, int col, long valor, CellStyle estilo) {
        Cell c = fila.createCell(col);
        c.setCellValue((double) valor);
        c.setCellStyle(estilo);
    }

    private static void fecha(Row fila, int col, LocalDate valor, CellStyle estilo) {
        Cell c = fila.createCell(col);
        if (valor != null) c.setCellValue(valor);
        c.setCellStyle(estilo);
    }
}
