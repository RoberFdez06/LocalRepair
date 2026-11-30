package com.localrepair.services;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import com.localrepair.dto.FichaSolicitudDTO;
import com.localrepair.dto.PasoObraDTO;
import com.localrepair.dto.PasoObraDTO.Situacion;
import com.localrepair.enums.EstadoCita;
import com.localrepair.enums.EstadoPago;
import com.localrepair.enums.EstadoSolicitud;
import com.localrepair.enums.RolUsuario;
import com.localrepair.exceptions.EntityNotFoundException;
import com.localrepair.models.Cita;
import com.localrepair.models.Pago;
import com.localrepair.models.Presupuesto;
import com.localrepair.models.SolicitudAveria;
import com.localrepair.models.Usuario;
import com.localrepair.repository.CategoriaDAO;
import com.localrepair.repository.CitaDAO;
import com.localrepair.repository.PagoDAO;
import com.localrepair.repository.PresupuestoDAO;
import com.localrepair.repository.SolicitudDAO;
import com.localrepair.repository.UsuarioDAO;
import com.localrepair.repository.ViviendaDAO;
import com.localrepair.repository.jdbc.CategoriaDAOJdbc;
import com.localrepair.repository.jdbc.CitaDAOJdbc;
import com.localrepair.repository.jdbc.PagoDAOJdbc;
import com.localrepair.repository.jdbc.PresupuestoDAOJdbc;
import com.localrepair.repository.jdbc.SolicitudDAOJdbc;
import com.localrepair.repository.jdbc.UsuarioDAOJdbc;
import com.localrepair.repository.jdbc.ViviendaDAOJdbc;
import com.localrepair.security.Rbac;

// Ficha de seguimiento de una solicitud para el cliente dueño (CU-06, CU-07, CU-10 y CU-16).
// Junta en un solo objeto lo que el cliente necesita: estado, pasos de la obra, cita y profesional.
public class FichaSolicitudService {

    // Pasos normales de la obra, en orden, con su nombre para el cliente.
    static final List<EstadoSolicitud> ORDEN = List.of(EstadoSolicitud.SOLICITUD_ABIERTA,
        EstadoSolicitud.PRESUPUESTADA, EstadoSolicitud.CITA_CONFIRMADA, EstadoSolicitud.EN_CAMINO,
        EstadoSolicitud.EN_PROCESO, EstadoSolicitud.FINALIZADO, EstadoSolicitud.PAGADO);
    static final List<String> NOMBRES = List.of("Publicada", "Presupuestada", "Cita confirmada", "En camino",
        "En proceso", "Finalizada", "Pagada");
    static final String NOMBRE_PAUSA = "En proceso, en pausa por un repuesto";

    private final SolicitudDAO solicitudDAO;
    private final ViviendaDAO viviendaDAO;
    private final CategoriaDAO categoriaDAO;
    private final PresupuestoDAO presupuestoDAO;
    private final CitaDAO citaDAO;
    private final UsuarioDAO usuarioDAO;
    private final PagoDAO pagoDAO;

    public FichaSolicitudService() {
        this(new SolicitudDAOJdbc(), new ViviendaDAOJdbc(), new CategoriaDAOJdbc(), new PresupuestoDAOJdbc(),
            new CitaDAOJdbc(), new UsuarioDAOJdbc(), new PagoDAOJdbc());
    }

    public FichaSolicitudService(SolicitudDAO solicitudDAO, ViviendaDAO viviendaDAO, CategoriaDAO categoriaDAO,
                                 PresupuestoDAO presupuestoDAO, CitaDAO citaDAO, UsuarioDAO usuarioDAO,
                                 PagoDAO pagoDAO) {
        this.solicitudDAO = solicitudDAO;
        this.viviendaDAO = viviendaDAO;
        this.categoriaDAO = categoriaDAO;
        this.presupuestoDAO = presupuestoDAO;
        this.citaDAO = citaDAO;
        this.usuarioDAO = usuarioDAO;
        this.pagoDAO = pagoDAO;
    }

    // Solo el cliente dueño de la solicitud. Otro cliente recibe AccessDeniedException.
    public FichaSolicitudDTO fichaDe(int idSolicitud) {
        Usuario cliente = Rbac.exigirRol(RolUsuario.CLIENTE);
        SolicitudAveria s = solicitudDAO.buscarPorId(idSolicitud)
            .orElseThrow(() -> new EntityNotFoundException("La solicitud ya no está disponible."));
        Rbac.exigirPropietario(cliente, s.getIdCliente());

        String vivienda = viviendaDAO.buscarPorId(s.getIdVivienda()).map(v -> v.getAlias()).orElse("-");
        String categoria = categoriaDAO.buscarPorId(s.getIdCategoria()).map(c -> c.getNombreCategoria()).orElse("-");

        Optional<Presupuesto> aceptado = presupuestoDAO.buscarAceptadoPorSolicitud(idSolicitud);
        Cita cita = aceptado.flatMap(p -> citaDAO.buscarPorPresupuesto(p.getIdPresupuesto())).orElse(null);
        String profesional = aceptado.map(p -> nombreProfesional(p.getIdProfesional())).orElse(null);
        BigDecimal importe = aceptado.map(Presupuesto::getImporteTotal).orElse(null);
        boolean hayPresupuestos = aceptado.isPresent() || !presupuestoDAO.listarPorSolicitud(idSolicitud).isEmpty();

        List<PasoObraDTO> pasos = pasos(s.getEstado(), ultimoPasoAlcanzado(cita, aceptado.isPresent(),
            hayPresupuestos));
        Pago pago = aceptado.flatMap(p -> pagoDAO.buscarPorPresupuesto(p.getIdPresupuesto())).orElse(null);
        return new FichaSolicitudDTO(s.getIdSolicitud(), s.getTitulo(), s.getDescripcion(), s.getUrgencia(),
            s.getEstado(), s.getFechaCreacion(), vivienda, categoria, pasos, aviso(s.getEstado()),
            cita == null ? null : cita.getFechaIntervencion(), cita == null ? null : cita.getHoraInicio(),
            cita == null ? null : cita.getHoraFin(), cita != null && cita.getEstado() == EstadoCita.CANCELADA,
            profesional, importe, pago == null ? null : pago.getEstado(),
            pago == null ? null : pago.getImporteBruto(),
            pago != null && pago.tieneAdelanto() ? pago.getImporteAdelanto() : null,
            pago != null && pago.getEstado() == EstadoPago.REEMBOLSADO ? pago.getImporteReembolsado() : null);
    }

    // Marca cada paso como hecho, actual, pendiente o detenido según el estado de la solicitud.
    // ultimoAlcanzado solo se usa si la obra está cancelada o en disputa, porque no se guarda el historial de estados.
    static List<PasoObraDTO> pasos(EstadoSolicitud estado, int ultimoAlcanzado) {
        boolean interrumpida = estado == EstadoSolicitud.CANCELADO_CLIENTE || estado == EstadoSolicitud.CANCELADO_PRO
            || estado == EstadoSolicitud.EN_DISPUTA;
        boolean enPausa = estado == EstadoSolicitud.PENDIENTE_REPUESTO;
        int actual = enPausa ? ORDEN.indexOf(EstadoSolicitud.EN_PROCESO) : ORDEN.indexOf(estado);
        List<PasoObraDTO> pasos = new ArrayList<>();
        for (int i = 0; i < ORDEN.size(); i++) {
            Situacion sit;
            if (interrumpida) {
                sit = i <= ultimoAlcanzado ? Situacion.HECHO : Situacion.DETENIDO;
            } else if (estado == EstadoSolicitud.PAGADO || i < actual) {
                sit = Situacion.HECHO;
            } else if (i == actual) {
                sit = Situacion.ACTUAL;
            } else {
                sit = Situacion.PENDIENTE;
            }
            String nombre = enPausa && i == actual ? NOMBRE_PAUSA : NOMBRES.get(i);
            pasos.add(new PasoObraDTO(nombre, sit));
        }
        return pasos;
    }

    // Hasta dónde llegó una obra cancelada o en disputa. La cita avanza con la obra (EstadoObraService).
    private static int ultimoPasoAlcanzado(Cita cita, boolean hayAceptado, boolean hayPresupuestos) {
        if (cita != null && cita.getEstado() == EstadoCita.COMPLETADA) {
            return ORDEN.indexOf(EstadoSolicitud.FINALIZADO);
        }
        if (cita != null && cita.getEstado() == EstadoCita.EN_EJECUCION) {
            return ORDEN.indexOf(EstadoSolicitud.EN_PROCESO);
        }
        if (cita != null || hayAceptado) {
            return ORDEN.indexOf(EstadoSolicitud.CITA_CONFIRMADA);
        }
        return hayPresupuestos ? ORDEN.indexOf(EstadoSolicitud.PRESUPUESTADA) : 0;
    }

    private static String aviso(EstadoSolicitud estado) {
        if (estado == null) {
            return null;
        }
        return switch (estado) {
            case PENDIENTE_REPUESTO -> "Obra en pausa: el técnico espera un repuesto y seguirá cuando lo tenga.";
            case CANCELADO_CLIENTE -> "Cancelaste esta solicitud. La obra no seguirá.";
            case CANCELADO_PRO -> "El profesional canceló esta obra. La obra no seguirá.";
            case EN_DISPUTA -> "Hay una disputa abierta. Un administrador revisa el caso "
                + "y lo que queda del pago sigue retenido.";
            default -> null;
        };
    }

    private String nombreProfesional(int idProfesional) {
        return usuarioDAO.buscarPorId(idProfesional).map(u -> u.getNombre() + " " + u.getApellidos())
            .orElse("Profesional no disponible");
    }
}
