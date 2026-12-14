package com.localrepair.controllers;

import com.localrepair.dto.ContactoObraDTO;
import com.localrepair.dto.FiltroMarketplaceDTO;
import com.localrepair.dto.FranjaDTO;
import com.localrepair.dto.PresupuestoDTO;
import com.localrepair.dto.ResumenMarketplaceDTO;
import com.localrepair.enums.EstadoCita;
import com.localrepair.enums.EstadoPresupuesto;
import com.localrepair.enums.EstadoSolicitud;
import com.localrepair.enums.RolUsuario;
import com.localrepair.exceptions.AIServiceUnavailableException;
import com.localrepair.models.AcreditacionProfesional;
import com.localrepair.models.Cancelacion;
import com.localrepair.models.CategoriaServicio;
import com.localrepair.models.Cita;
import com.localrepair.models.Pago;
import com.localrepair.models.Presupuesto;
import com.localrepair.models.SolicitudAveria;
import com.localrepair.models.Usuario;
import com.localrepair.models.Valoracion;
import com.localrepair.security.Rbac;
import com.localrepair.services.AcreditacionService;
import com.localrepair.services.AgendaService;
import com.localrepair.services.AsistenteService;
import com.localrepair.services.CancelacionService;
import com.localrepair.services.CategoriaService;
import com.localrepair.services.ContactoObraService;
import com.localrepair.services.EstadoObraService;
import com.localrepair.services.FranjaHoraria;
import com.localrepair.services.PresupuestoService;
import com.localrepair.services.SolicitudService;
import com.localrepair.services.UsuarioService;
import com.localrepair.services.ValoracionService;
import com.localrepair.services.ai.AsistenteIA;
import java.math.BigDecimal;
import java.nio.file.Path;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.YearMonth;
import java.util.List;
import java.util.Map;
import java.util.Optional;

public class ProfesionalController {
    // Jornada de la agenda. La vista la lee de aquí para pintar el mismo horario que valida el servicio.
    public static final LocalTime INICIO_JORNADA = FranjaHoraria.INICIO_JORNADA;
    public static final LocalTime FIN_JORNADA = FranjaHoraria.FIN_JORNADA;

    private static final String MENSAJE_MODO_MANUAL =
        "El asistente no está disponible ahora. Puedes continuar en modo manual; no se ha perdido nada de lo escrito.";

    private final UsuarioService usuarioService;
    private final AcreditacionService acreditacionService;
    private final CategoriaService categoriaService;
    private final SolicitudService solicitudService;
    private final PresupuestoService presupuestoService;
    private final AgendaService agendaService;
    private final EstadoObraService estadoObraService;
    private final CancelacionService cancelacionService;
    private final ValoracionService valoracionService;
    private final AsistenteService asistenteService;
    private final ContactoObraService contactoObraService;

    public ProfesionalController(UsuarioService usuarioService, AcreditacionService acreditacionService,
                                 CategoriaService categoriaService, SolicitudService solicitudService,
                                 PresupuestoService presupuestoService, AgendaService agendaService,
                                 EstadoObraService estadoObraService, CancelacionService cancelacionService,
                                 ValoracionService valoracionService, AsistenteService asistenteService,
                                 ContactoObraService contactoObraService) {
        this.usuarioService = usuarioService;
        this.acreditacionService = acreditacionService;
        this.categoriaService = categoriaService;
        this.solicitudService = solicitudService;
        this.presupuestoService = presupuestoService;
        this.agendaService = agendaService;
        this.estadoObraService = estadoObraService;
        this.cancelacionService = cancelacionService;
        this.valoracionService = valoracionService;
        this.asistenteService = asistenteService;
        this.contactoObraService = contactoObraService;
    }

    // Constructor anterior, sin ContactoObraService: crea uno por defecto.
    public ProfesionalController(UsuarioService usuarioService, AcreditacionService acreditacionService,
                                 CategoriaService categoriaService, SolicitudService solicitudService,
                                 PresupuestoService presupuestoService, AgendaService agendaService,
                                 EstadoObraService estadoObraService, CancelacionService cancelacionService,
                                 ValoracionService valoracionService, AsistenteService asistenteService) {
        this(usuarioService, acreditacionService, categoriaService, solicitudService, presupuestoService,
            agendaService, estadoObraService, cancelacionService, valoracionService, asistenteService,
            new ContactoObraService());
    }

    // Constructor anterior: envuelve el asistente en un AsistenteService (que audita las llamadas).
    public ProfesionalController(UsuarioService usuarioService, AcreditacionService acreditacionService,
                                 CategoriaService categoriaService, SolicitudService solicitudService,
                                 PresupuestoService presupuestoService, AgendaService agendaService,
                                 EstadoObraService estadoObraService, CancelacionService cancelacionService,
                                 ValoracionService valoracionService, AsistenteIA asistente) {
        this(usuarioService, acreditacionService, categoriaService, solicitudService, presupuestoService,
            agendaService, estadoObraService, cancelacionService, valoracionService, new AsistenteService(asistente));
    }

    // Perfil profesional

    public Resultado<Usuario> obtenerPerfilProfesional() {
        return Resultado.ejecutar(usuarioService::obtenerPerfil);
    }

    public Resultado<Usuario> actualizarPerfilProfesional(String nombre, String apellidos, BigDecimal tarifaHoraBase,
                                                          Integer radioCoberturaKm, String codigoPostalBase) {
        return Resultado.ejecutar(() -> usuarioService.actualizarPerfil(nombre, apellidos, null, null,
            tarifaHoraBase, radioCoberturaKm, codigoPostalBase));
    }

    // Acreditaciones

    public Resultado<AcreditacionProfesional> solicitarAcreditacion(int idCategoria, String numeroLicencia,
                                                                    Path documento) {
        return Resultado.ejecutar(() -> acreditacionService.solicitarAcreditacion(idCategoria, numeroLicencia,
            documento));
    }

    public Resultado<List<AcreditacionProfesional>> misAcreditaciones() {
        return Resultado.ejecutar(acreditacionService::misAcreditaciones);
    }

    public Resultado<List<CategoriaServicio>> listarCategorias() {
        return Resultado.ejecutar(categoriaService::listar);
    }

    // Marketplace

    public Resultado<List<ResumenMarketplaceDTO>> listarMarketplace(FiltroMarketplaceDTO filtro) {
        return Resultado.ejecutar(() -> solicitudService.listarMarketplace(filtro));
    }

    public Resultado<SolicitudAveria> obtenerSolicitud(int idSolicitud) {
        return Resultado.ejecutar(() -> solicitudService.obtener(idSolicitud));
    }

    // true si la avería está en la zona de cobertura del profesional (CU-14).
    public Resultado<Boolean> estaEnMiZona(int idSolicitud) {
        return Resultado.ejecutar(() -> solicitudService.estaEnMiZona(idSolicitud));
    }

    // Rutas de las fotos de la avería que siguen en disco (puede volver vacía).
    public Resultado<List<String>> fotosDe(int idSolicitud) {
        return Resultado.ejecutar(() -> solicitudService.fotosDe(idSolicitud));
    }

    // Datos del cliente y de la vivienda de una obra asignada (nombre, teléfono, dirección, notas de acceso).

    public Resultado<ContactoObraDTO> contactoDeSolicitud(int idSolicitud) {
        return Resultado.ejecutar(() -> contactoObraService.contactoDeSolicitud(idSolicitud));
    }

    public Resultado<ContactoObraDTO> contactoDeCita(int idCita) {
        return Resultado.ejecutar(() -> contactoObraService.contactoDeCita(idCita));
    }

    // Una sola consulta para todas las citas del mes. Clave: id de la cita.
    public Resultado<Map<Integer, ContactoObraDTO>> contactosDeCitas(List<Cita> citas) {
        return Resultado.ejecutar(() -> contactoObraService.contactosDeCitas(citas));
    }

    // Presupuestos

    public Resultado<Presupuesto> calcularVistaPrevia(BigDecimal horas, BigDecimal tarifa, BigDecimal materiales,
                                                      int idCategoria) {
        return Resultado.ejecutar(() -> presupuestoService.calcularVistaPrevia(horas, tarifa, materiales,
            idCategoria));
    }

    public Resultado<Presupuesto> emitirPresupuesto(PresupuestoDTO dto) {
        return Resultado.ejecutar(() -> presupuestoService.emitirPresupuesto(dto));
    }

    // Si el asistente falla, el error invita al modo manual y la vista conserva las notas.
    public Resultado<String> redactarConAsistente(String notas) {
        return Resultado.ejecutar(() -> {
            try {
                return presupuestoService.redactarConAsistente(notas);
            } catch (AIServiceUnavailableException e) {
                throw new AIServiceUnavailableException(MENSAJE_MODO_MANUAL);
            }
        });
    }

    public Resultado<Void> valorarRedaccion(boolean aceptada) {
        return Resultado.ejecutarVoid(() -> presupuestoService.valorarRedaccion(aceptada));
    }

    public Resultado<List<Presupuesto>> misPresupuestos() {
        return Resultado.ejecutar(presupuestoService::misPresupuestos);
    }

    // Agenda

    public Resultado<List<Cita>> miAgenda(LocalDate fecha) {
        return Resultado.ejecutar(() -> agendaService.miAgenda(fecha));
    }

    public Resultado<List<Cita>> miAgendaMes(java.time.YearMonth mes) {
        return Resultado.ejecutar(() -> agendaService.miAgendaMes(mes));
    }

    // Cita no cancelada de cada obra con presupuesto aceptado, desde el mes pasado hasta dentro de un año.
    // Clave: id de la solicitud.
    public Resultado<Map<Integer, Cita>> citasDeMisObras() {
        return Resultado.ejecutar(() -> {
            Map<Integer, Integer> solicitudPorPresupuesto = new java.util.HashMap<>();
            for (Presupuesto p : presupuestoService.misPresupuestos()) {
                if (p.getEstado() == EstadoPresupuesto.ACEPTADO) {
                    solicitudPorPresupuesto.put(p.getIdPresupuesto(), p.getIdSolicitud());
                }
            }
            Map<Integer, Cita> citas = new java.util.HashMap<>();
            YearMonth hoy = YearMonth.now();
            for (int i = -1; i <= 12; i++) {
                for (Cita c : agendaService.miAgendaMes(hoy.plusMonths(i))) {
                    Integer idSolicitud = solicitudPorPresupuesto.get(c.getIdPresupuesto());
                    if (idSolicitud != null && c.getEstado() != EstadoCita.CANCELADA) {
                        citas.put(idSolicitud, c);
                    }
                }
            }
            return citas;
        });
    }

    public Resultado<List<FranjaDTO>> franjasLibres(int idProfesional, LocalDate fecha) {
        return Resultado.ejecutar(() -> agendaService.franjasLibres(idProfesional, fecha));
    }

    // Obras

    public Resultado<List<SolicitudAveria>> misObrasActivas() {
        return Resultado.ejecutar(estadoObraService::misObrasActivas);
    }

    public Resultado<List<EstadoSolicitud>> siguientesEstadosValidos(EstadoSolicitud actual) {
        return Resultado.ejecutar(() -> estadoObraService.siguientesEstadosValidos(actual));
    }

    public Resultado<SolicitudAveria> avanzarEstado(int idSolicitud, EstadoSolicitud nuevo) {
        return Resultado.ejecutar(() -> estadoObraService.avanzarEstado(idSolicitud, nuevo));
    }

    // Vacío si el cliente aún no ha pagado.
    public Resultado<Optional<Pago>> pagoDeObra(int idSolicitud) {
        return Resultado.ejecutar(() -> estadoObraService.pagoDeMiObra(idSolicitud));
    }

    // Cancelación y reprogramación

    public Resultado<Cancelacion> cancelarComoProfesional(int idSolicitud, String motivo, boolean justificada) {
        return Resultado.ejecutar(() -> cancelacionService.cancelarComoProfesional(idSolicitud, motivo,
            justificada));
    }

    public Resultado<Cita> reprogramar(int idSolicitud, LocalDate nuevaFecha, LocalTime nuevoInicio,
                                       LocalTime nuevoFin) {
        return Resultado.ejecutar(() -> cancelacionService.reprogramarCita(idSolicitud, nuevaFecha, nuevoInicio,
            nuevoFin));
    }

    // Con causa justificada el técnico puede mover la cita aunque falten menos de 24 horas (RF-18).
    public Resultado<Cita> reprogramar(int idSolicitud, LocalDate nuevaFecha, LocalTime nuevoInicio,
                                       LocalTime nuevoFin, String motivo, boolean justificada) {
        return Resultado.ejecutar(() -> cancelacionService.reprogramarCita(idSolicitud, nuevaFecha, nuevoInicio,
            nuevoFin, motivo, justificada));
    }

    public Resultado<List<FranjaDTO>> franjasParaReprogramar(int idSolicitud, LocalDate fecha) {
        return Resultado.ejecutar(() -> cancelacionService.franjasParaReprogramar(idSolicitud, fecha));
    }

    // Valoraciones recibidas por el profesional de la sesión

    public Resultado<List<Valoracion>> misValoracionesRecibidas() {
        return Resultado.ejecutar(() -> {
            Usuario u = Rbac.exigirRol(RolUsuario.PROFESIONAL);
            return valoracionService.valoracionesDeProfesional(u.getIdUsuario());
        });
    }

    // ServiBot (RF-22, CU-20). AsistenteService comprueba el rol, valida la pregunta y guarda la auditoría.
    public Resultado<String> consultarServiBot(String pregunta) {
        return Resultado.ejecutar(() -> {
            try {
                return asistenteService.consultarServiBot(pregunta);
            } catch (AIServiceUnavailableException e) {
                throw new AIServiceUnavailableException(MENSAJE_MODO_MANUAL);
            }
        });
    }
}
