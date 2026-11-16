package com.localrepair.services;

import java.io.IOException;
import java.io.OutputStream;
import java.math.BigDecimal;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Locale;

import com.lowagie.text.Document;
import com.lowagie.text.DocumentException;
import com.lowagie.text.Element;
import com.lowagie.text.Font;
import com.lowagie.text.FontFactory;
import com.lowagie.text.Paragraph;
import com.lowagie.text.pdf.PdfPCell;
import com.lowagie.text.pdf.PdfPTable;
import com.lowagie.text.pdf.PdfWriter;
import com.localrepair.dto.HistorialViviendaDTO;
import com.localrepair.enums.RolUsuario;
import com.localrepair.exceptions.EntityNotFoundException;
import com.localrepair.exceptions.ValidationException;
import com.localrepair.models.Usuario;
import com.localrepair.models.Vivienda;
import com.localrepair.repository.SolicitudDAO;
import com.localrepair.repository.ViviendaDAO;
import com.localrepair.repository.jdbc.SolicitudDAOJdbc;
import com.localrepair.repository.jdbc.ViviendaDAOJdbc;
import com.localrepair.security.Rbac;

// Exporta a PDF el expediente de una vivienda y la factura simplificada de una intervención (RF-09, RF-11).
// Solo el cliente dueño de la vivienda puede exportar. No se guarda nada en la base de datos.
public class PdfService {

    private static final Font TITULO = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 16);
    private static final Font NEGRITA = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 10);
    private static final Font NORMAL = FontFactory.getFont(FontFactory.HELVETICA, 10);
    private static final DateTimeFormatter FECHA = DateTimeFormatter.ofPattern("dd/MM/yyyy");

    private final ViviendaDAO viviendaDAO;
    private final SolicitudDAO solicitudDAO;

    public PdfService() {
        this(new ViviendaDAOJdbc(), new SolicitudDAOJdbc());
    }

    public PdfService(ViviendaDAO viviendaDAO, SolicitudDAO solicitudDAO) {
        this.viviendaDAO = viviendaDAO;
        this.solicitudDAO = solicitudDAO;
    }

    public void exportarExpediente(int idVivienda, Path destino) {
        Usuario cliente = Rbac.exigirRol(RolUsuario.CLIENTE);
        Vivienda v = buscarVivienda(cliente, idVivienda);
        List<HistorialViviendaDTO> historial = solicitudDAO.historialPorVivienda(idVivienda);

        escribir(destino, doc -> {
            doc.add(new Paragraph("Expediente técnico de la vivienda", TITULO));
            doc.add(new Paragraph(v.getAlias() + " - " + v.getDireccion() + ", " + v.getCodigoPostal()
                + (v.getPoblacion() == null ? "" : " " + v.getPoblacion()), NORMAL));
            doc.add(new Paragraph(" "));
            if (historial.isEmpty()) {
                doc.add(new Paragraph("Esta vivienda todavía no tiene intervenciones registradas.", NORMAL));
                return;
            }
            PdfPTable tabla = new PdfPTable(new float[] {2f, 4f, 3f, 2f, 2f});
            tabla.setWidthPercentage(100);
            for (String cab : new String[] {"Fecha", "Avería", "Profesional", "Materiales", "Total"}) {
                tabla.addCell(celda(cab, NEGRITA, Element.ALIGN_LEFT));
            }
            BigDecimal total = BigDecimal.ZERO;
            for (HistorialViviendaDTO h : historial) {
                tabla.addCell(celda(fecha(h), NORMAL, Element.ALIGN_LEFT));
                tabla.addCell(celda(h.solicitud().getTitulo(), NORMAL, Element.ALIGN_LEFT));
                tabla.addCell(celda(h.nombreProfesional() == null ? "-" : h.nombreProfesional(), NORMAL,
                    Element.ALIGN_LEFT));
                tabla.addCell(celda(euros(h.costeMateriales()), NORMAL, Element.ALIGN_RIGHT));
                tabla.addCell(celda(euros(h.importeTotal()), NORMAL, Element.ALIGN_RIGHT));
                if (h.importeTotal() != null) {
                    total = total.add(h.importeTotal());
                }
            }
            doc.add(tabla);
            doc.add(new Paragraph(" "));
            doc.add(new Paragraph("Inversión total: " + euros(total), NEGRITA));
        });
    }

    public void exportarFactura(int idVivienda, int idSolicitud, Path destino) {
        Usuario cliente = Rbac.exigirRol(RolUsuario.CLIENTE);
        Vivienda v = buscarVivienda(cliente, idVivienda);
        HistorialViviendaDTO h = solicitudDAO.historialPorVivienda(idVivienda).stream()
            .filter(x -> x.solicitud().getIdSolicitud() == idSolicitud)
            .findFirst()
            .orElseThrow(() -> new EntityNotFoundException("La intervención ya no está disponible."));

        escribir(destino, doc -> {
            doc.add(new Paragraph("Factura simplificada", TITULO));
            doc.add(new Paragraph("Nº de servicio: " + idSolicitud + "   Fecha: " + fecha(h), NORMAL));
            doc.add(new Paragraph("Vivienda: " + v.getAlias() + " - " + v.getDireccion(), NORMAL));
            doc.add(new Paragraph("Profesional: " + (h.nombreProfesional() == null ? "-" : h.nombreProfesional()),
                NORMAL));
            doc.add(new Paragraph(" "));
            doc.add(new Paragraph("Concepto: " + h.solicitud().getTitulo(), NORMAL));
            doc.add(new Paragraph("Materiales: " + euros(h.costeMateriales()), NORMAL));
            doc.add(new Paragraph("Total: " + euros(h.importeTotal()), NEGRITA));
        });
    }

    private Vivienda buscarVivienda(Usuario cliente, int idVivienda) {
        Vivienda v = viviendaDAO.buscarPorId(idVivienda)
            .orElseThrow(() -> new EntityNotFoundException("La vivienda ya no está disponible."));
        Rbac.exigirPropietario(cliente, v.getIdCliente());
        return v;
    }

    private interface Contenido {
        void rellenar(Document doc) throws DocumentException;
    }

    private static void escribir(Path destino, Contenido contenido) {
        if (destino == null) {
            throw new ValidationException("Falta el archivo de destino.");
        }
        Document doc = new Document();
        try (OutputStream out = Files.newOutputStream(destino)) {
            PdfWriter.getInstance(doc, out);
            doc.open();
            contenido.rellenar(doc);
            doc.close();
        } catch (IOException | DocumentException e) {
            throw new ValidationException("No se pudo crear el PDF.", e);
        }
    }

    private static PdfPCell celda(String texto, Font fuente, int alineacion) {
        PdfPCell c = new PdfPCell(new Paragraph(texto == null ? "" : texto, fuente));
        c.setHorizontalAlignment(alineacion);
        c.setPadding(4f);
        return c;
    }

    private static String fecha(HistorialViviendaDTO h) {
        return h.solicitud().getFechaCreacion() == null ? "-" : h.solicitud().getFechaCreacion().format(FECHA);
    }

    private static String euros(BigDecimal importe) {
        return String.format(Locale.forLanguageTag("es-ES"), "%,.2f €", importe == null ? BigDecimal.ZERO : importe);
    }
}
