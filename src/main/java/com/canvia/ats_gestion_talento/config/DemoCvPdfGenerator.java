package com.canvia.ats_gestion_talento.config;

import java.awt.Color;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import java.util.UUID;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.pdmodel.PDPage;
import org.apache.pdfbox.pdmodel.PDPageContentStream;
import org.apache.pdfbox.pdmodel.common.PDRectangle;
import org.apache.pdfbox.pdmodel.font.PDFont;
import org.apache.pdfbox.pdmodel.font.PDType1Font;

/**
 * Generador exclusivo de CV ficticios del DemoDataInitializer.
 * Mantiene el contenido como texto seleccionable para el escáner ATS.
 * Los CV reales de los usuarios no pasan por este generador.
 */
final class DemoCvPdfGenerator {
    private static final PDFont REGULAR = PDType1Font.HELVETICA;
    private static final PDFont BOLD = PDType1Font.HELVETICA_BOLD;
    private static final PDFont ITALIC = PDType1Font.HELVETICA_OBLIQUE;
    private static final Color NAVY = new Color(25, 60, 98);
    private static final Color BLUE = new Color(22, 105, 166);
    private static final Color MUTED = new Color(91, 106, 124);
    private static final Color LIGHT_BLUE = new Color(232, 240, 249);
    private static final Color GRID = new Color(211, 223, 236);
    private static final float MARGIN = 52f;

    private DemoCvPdfGenerator() { }

    static Path generar(String textoOriginal, String tituloVacante) {
        String[] lineas = textoOriginal == null ? new String[0] : textoOriginal.split("\\R");
        String nombre = lineas.length > 0 ? lineas[0].trim() : "Candidato de demostración";
        String conocimientos = "Java, SQL, REST API";
        for (String linea : lineas) {
            String prefijo = "Experiencia y conocimientos:";
            if (linea.startsWith(prefijo)) {
                conocimientos = linea.substring(prefijo.length()).trim().replaceAll("\\.$", "");
                break;
            }
        }
        List<String> habilidades = Arrays.stream(conocimientos.split(","))
                .map(String::trim).filter(s -> !s.isBlank()).toList();
        if (habilidades.isEmpty()) habilidades = List.of("Java", "SQL");

        Path carpeta = Path.of("uploads", "cvs").toAbsolutePath().normalize();
        Path archivo = carpeta.resolve("demo-v2-" + UUID.randomUUID() + ".pdf");
        try {
            Files.createDirectories(carpeta);
            try (PDDocument documento = new PDDocument()) {
                PDPage pagina = new PDPage(PDRectangle.A4);
                documento.addPage(pagina);
                try (PDPageContentStream canvas = new PDPageContentStream(documento, pagina)) {
                    dibujarCv(canvas, pagina.getMediaBox(), nombre, tituloVacante, habilidades);
                }
                documento.save(archivo.toFile());
            }
            return archivo;
        } catch (IOException | RuntimeException ex) {
            try { Files.deleteIfExists(archivo); } catch (IOException ignored) { }
            throw new IllegalStateException("No se pudo generar el CV de demostración.", ex);
        }
    }

    private static void dibujarCv(PDPageContentStream canvas, PDRectangle area,
                                  String nombre, String vacante, List<String> habilidades) throws IOException {
        float ancho = area.getWidth();
        float y = area.getHeight() - 64;
        String nombreVisible = normalizar(nombre).toUpperCase(Locale.ROOT);
        float tamanoNombre = 20;
        while (tamanoNombre > 14 && medir(nombreVisible, BOLD, tamanoNombre) > ancho - 2 * MARGIN) {
            tamanoNombre -= 1;
        }
        escribirCentrado(canvas, nombreVisible, BOLD, tamanoNombre, NAVY, ancho, y);
        y -= 27;
        String subtitulo = "Postulante en formación | " + (vacante == null ? "Vacante de prueba ATS" : vacante);
        List<String> subtitulos = partir(subtitulo, REGULAR, 10f, ancho - 2 * MARGIN);
        for (String linea : subtitulos.subList(0, Math.min(subtitulos.size(), 2))) {
            escribirCentrado(canvas, linea, REGULAR, 10f, MUTED, ancho, y);
            y -= 15;
        }
        escribirCentrado(canvas, "Lima, Perú | CV ficticio para pruebas del sistema Canvia ATS",
                REGULAR, 9f, MUTED, ancho, y - 4);
        y -= 32;
        linea(canvas, MARGIN, y, ancho - MARGIN, y, GRID, 1f);
        y -= 29;

        titulo(canvas, "PERFIL PROFESIONAL", y);
        y -= 24;
        String perfil = "Estudiante y postulante en formación que desarrolla competencias "
                + "mediante ejercicios académicos y proyectos de software. "
                + "Conocimientos prácticos asociados al perfil solicitado: "
                + String.join(", ", habilidades) + ".";
        y = parrafo(canvas, perfil, MARGIN, y, ancho - 2 * MARGIN,
                REGULAR, 10f, 15.5f, new Color(44, 54, 66));
        y -= 19;

        titulo(canvas, "HABILIDADES TÉCNICAS", y);
        y -= 18;
        float anchoTabla = ancho - MARGIN * 2;
        float columna = 142f;
        float altoFila = 30f;
        fondo(canvas, MARGIN, y - altoFila, anchoTabla, altoFila, LIGHT_BLUE);
        escribir(canvas, "Área", MARGIN + 13, y - 19, BOLD, 9.3f, NAVY);
        escribir(canvas, "Conocimientos", MARGIN + columna + 13, y - 19, BOLD, 9.3f, NAVY);
        borde(canvas, MARGIN, y - altoFila, anchoTabla, altoFila, GRID);
        linea(canvas, MARGIN + columna, y - altoFila, MARGIN + columna, y, GRID, .65f);
        y -= altoFila;
        List<String> visibles = habilidades.size() > 7 ? habilidades.subList(0, 7) : habilidades;
        int indice = 0;
        for (String habilidad : visibles) {
            indice++;
            if (indice % 2 == 0) fondo(canvas, MARGIN, y - altoFila, anchoTabla, altoFila, new Color(248, 250, 253));
            String categoria = categoria(habilidad, indice);
            escribir(canvas, categoria, MARGIN + 13, y - 19, REGULAR, 9f, new Color(50, 60, 75));
            escribir(canvas, ajustar(normalizar(habilidad), REGULAR, 9.5f, anchoTabla - columna - 24),
                    MARGIN + columna + 13, y - 19, BOLD, 9.5f, new Color(43, 51, 62));
            borde(canvas, MARGIN, y - altoFila, anchoTabla, altoFila, GRID);
            linea(canvas, MARGIN + columna, y - altoFila, MARGIN + columna, y, GRID, .65f);
            y -= altoFila;
        }
        y -= 31;

        titulo(canvas, "PROYECTOS Y EXPERIENCIA FORMATIVA", y);
        y -= 24;
        escribir(canvas, "Proyecto académico de aplicación", MARGIN, y, BOLD, 10.5f, NAVY);
        y -= 17;
        y = parrafo(canvas, "Participación en ejercicios de análisis, diseño e implementación "
                + "de soluciones informáticas para necesidades simuladas de una organización.",
                MARGIN, y, anchoTabla, REGULAR, 9.5f, 14f, new Color(44, 54, 66));
        y -= 13;
        escribir(canvas, "Prácticas de herramientas técnicas", MARGIN, y, BOLD, 10.5f, NAVY);
        y -= 17;
        y = parrafo(canvas, "Aplicación formativa de conocimientos técnicos y "
                + "documentación de resultados en actividades académicas.",
                MARGIN, y, anchoTabla, REGULAR, 9.5f, 14f, new Color(44, 54, 66));

        // Pie identificable para que nadie confunda estos documentos con un CV real.
        linea(canvas, MARGIN, 73, ancho - MARGIN, 73, GRID, .8f);
        escribirCentrado(canvas, "Documento de demostración. No acredita experiencia laboral real.",
                ITALIC, 8.2f, MUTED, ancho, 56);
    }

    private static String categoria(String habilidad, int indice) {
        String valor = habilidad.toLowerCase(Locale.ROOT);
        if (valor.contains("sql") || valor.contains("base de datos")) return "Bases de datos";
        if (valor.contains("selenium") || valor.contains("junit") || valor.contains("qa")
                || valor.contains("testing")) return "Pruebas y calidad";
        if (valor.contains("docker") || valor.contains("linux") || valor.contains("aws")
                || valor.contains("cloud") || valor.contains("kubernetes") || valor.contains("ci cd")) return "Infraestructura";
        if (valor.contains("rest") || valor.contains("api")) return "Servicios y APIs";
        if (valor.contains("java") || valor.contains("python") || valor.contains("spring")
                || valor.contains("django")) return "Desarrollo";
        return "Competencia " + indice;
    }

    private static void titulo(PDPageContentStream c, String texto, float y) throws IOException {
        escribir(c, texto, MARGIN, y, BOLD, 11.3f, BLUE);
    }

    private static float parrafo(PDPageContentStream c, String texto, float x, float y,
                                 float ancho, PDFont fuente, float tam, float interlineado,
                                 Color color) throws IOException {
        for (String linea : partir(texto, fuente, tam, ancho)) {
            escribir(c, linea, x, y, fuente, tam, color);
            y -= interlineado;
        }
        return y;
    }

    private static List<String> partir(String texto, PDFont fuente, float tam, float ancho) throws IOException {
        List<String> lineas = new ArrayList<>();
        StringBuilder actual = new StringBuilder();
        for (String palabra : normalizar(texto).split("\\s+")) {
            if (palabra.isEmpty()) continue;
            String propuesta = actual.length() == 0 ? palabra : actual + " " + palabra;
            if (actual.length() > 0 && medir(propuesta, fuente, tam) > ancho) {
                lineas.add(actual.toString());
                actual.setLength(0);
                actual.append(palabra);
            } else {
                actual.setLength(0);
                actual.append(propuesta);
            }
        }
        if (actual.length() > 0) lineas.add(actual.toString());
        return lineas;
    }

    private static void escribirCentrado(PDPageContentStream c, String texto, PDFont fuente,
                                         float tam, Color color, float ancho, float y) throws IOException {
        String visible = normalizar(texto);
        float x = (ancho - medir(visible, fuente, tam)) / 2f;
        escribir(c, visible, Math.max(MARGIN, x), y, fuente, tam, color);
    }

    private static void escribir(PDPageContentStream c, String texto, float x, float y,
                                 PDFont fuente, float tam, Color color) throws IOException {
        c.setNonStrokingColor(color);
        c.beginText();
        c.setFont(fuente, tam);
        c.newLineAtOffset(x, y);
        c.showText(normalizar(texto));
        c.endText();
    }

    private static String ajustar(String texto, PDFont fuente, float tam, float maxAncho) throws IOException {
        if (medir(texto, fuente, tam) <= maxAncho) return texto;
        String salida = texto;
        while (salida.length() > 4 && medir(salida + "...", fuente, tam) > maxAncho) {
            salida = salida.substring(0, salida.length() - 1);
        }
        return salida + "...";
    }

    private static float medir(String texto, PDFont fuente, float tam) throws IOException {
        return fuente.getStringWidth(normalizar(texto)) * tam / 1000f;
    }

    private static String normalizar(String texto) {
        if (texto == null) return "";
        StringBuilder salida = new StringBuilder();
        for (char caracter : texto.replace('\u2013', '-').replace('\u2014', '-')
                .replace('\u2018', '\'').replace('\u2019', '\'').toCharArray()) {
            if (Character.isISOControl(caracter)) continue;
            try {
                REGULAR.getStringWidth(String.valueOf(caracter));
                salida.append(caracter);
            } catch (IOException | IllegalArgumentException ex) {
                salida.append(' ');
            }
        }
        return salida.toString();
    }

    private static void fondo(PDPageContentStream c, float x, float y, float ancho,
                              float alto, Color color) throws IOException {
        c.setNonStrokingColor(color);
        c.addRect(x, y, ancho, alto);
        c.fill();
    }

    private static void borde(PDPageContentStream c, float x, float y, float ancho,
                              float alto, Color color) throws IOException {
        c.setStrokingColor(color);
        c.setLineWidth(.6f);
        c.addRect(x, y, ancho, alto);
        c.stroke();
    }

    private static void linea(PDPageContentStream c, float x1, float y1, float x2,
                              float y2, Color color, float grosor) throws IOException {
        c.setStrokingColor(color);
        c.setLineWidth(grosor);
        c.moveTo(x1, y1);
        c.lineTo(x2, y2);
        c.stroke();
    }
}