package com.localrepair.controllers;

import com.localrepair.dto.AcreditacionPendienteDTO;
import com.localrepair.dto.ContactoObraDTO;
import com.localrepair.dto.DetalleDisputaDTO;
import com.localrepair.dto.MetricasDashboardDTO;
import com.localrepair.enums.EstadoCuenta;
import com.localrepair.enums.PeriodoDashboard;
import com.localrepair.enums.RolUsuario;
import com.localrepair.models.AuditoriaAdmin;
import com.localrepair.models.AuditoriaIA;
import com.localrepair.models.Cancelacion;
import com.localrepair.models.Reprogramacion;
import com.localrepair.services.CancelacionService;
import com.localrepair.models.CategoriaServicio;
import com.localrepair.models.Profesional;
import com.localrepair.models.SolicitudAveria;
import com.localrepair.models.Usuario;
import com.localrepair.models.Valoracion;
import com.localrepair.services.AcreditacionService;
import com.localrepair.services.AdminService;
import com.localrepair.services.AuditoriaIAService;
import com.localrepair.services.CategoriaService;
import com.localrepair.services.ContactoObraService;
import com.localrepair.services.DisputaService;
import com.localrepair.services.PagoService;
import com.localrepair.services.PenalizacionService;
import com.localrepair.services.SolicitudService;
import com.localrepair.services.ValoracionService;
import java.math.BigDecimal;
import java.util.List;

public class AdminController {
    private final AcreditacionService acreditacionService;
    private final CategoriaService categoriaService;
    private final AdminService adminService;
    private final PenalizacionService penalizacionService;
    private final PagoService pagoService;
    private final AuditoriaIAService auditoriaIAService;
    private final ValoracionService valoracionService;
    private final SolicitudService solicitudService;
    private final ContactoObraService contactoObraService;
    private final DisputaService disputaService;
    // Solo para leer las reprogramaciones del expediente. Igual en todos los constructores.
    private final CancelacionService cancelacionService = new CancelacionService();

    public AdminController(AcreditacionService acreditacionService, CategoriaService categoriaService,
                           AdminService adminService, PenalizacionService penalizacionService,
                           PagoService pagoService, AuditoriaIAService auditoriaIAService,
                           ValoracionService valoracionService, SolicitudService solicitudService,
                           ContactoObraService contactoObraService, DisputaService disputaService) {
        this.acreditacionService = acreditacionService;
        this.categoriaService = categoriaService;
        this.adminService = adminService;
        this.penalizacionService = penalizacionService;
        this.pagoService = pagoService;
        this.auditoriaIAService = auditoriaIAService;
        this.valoracionService = valoracionService;
        this.solicitudService = solicitudService;
        this.contactoObraService = contactoObraService;
        this.disputaService = disputaService;
    }

    // Constructor anterior, sin SolicitudService, ContactoObraService ni DisputaService: crea unos por defecto.
    public AdminController(AcreditacionService acreditacionService, CategoriaService categoriaService,
                           AdminService adminService, PenalizacionService penalizacionService,
                           PagoService pagoService, AuditoriaIAService auditoriaIAService,
                           ValoracionService valoracionService) {
        this(acreditacionService, categoriaService, adminService, penalizacionService, pagoService,
            auditoriaIAService, valoracionService, new SolicitudService(), new ContactoObraService(),
            new DisputaService());
    }

    // Constructor anterior, sin ValoracionService: crea uno por defecto.
    public AdminController(AcreditacionService acreditacionService, CategoriaService categoriaService,
                           AdminService adminService, PenalizacionService penalizacionService,
                           PagoService pagoService, AuditoriaIAService auditoriaIAService) {
        this(acreditacionService, categoriaService, adminService, penalizacionService, pagoService,
            auditoriaIAService, new ValoracionService());
    }

    // Acreditaciones

    public Resultado<List<AcreditacionPendienteDTO>> listarPendientes() {
        return Resultado.ejecutar(acreditacionService::listarPendientes);
    }

    public Resultado<Void> aprobar(int idAcreditacion, String motivoOpcional) {
        return Resultado.ejecutarVoid(() -> acreditacionService.aprobar(idAcreditacion, motivoOpcional));
    }

    public Resultado<Void> rechazar(int idAcreditacion, String motivo) {
        return Resultado.ejecutarVoid(() -> acreditacionService.rechazar(idAcreditacion, motivo));
    }

    public Resultado<Void> pedirReenvio(int idAcreditacion, String motivo) {
        return Resultado.ejecutarVoid(() -> acreditacionService.pedirReenvio(idAcreditacion, motivo));
    }

    // Categorías

    public Resultado<List<CategoriaServicio>> listarCategorias() {
        return Resultado.ejecutar(categoriaService::listar);
    }

    public Resultado<CategoriaServicio> crearCategoria(String nombre, String descripcion,
                                                       BigDecimal porcentajeComision, boolean requiereLicencia) {
        return Resultado.ejecutar(() -> categoriaService.crear(nombre, descripcion, porcentajeComision,
            requiereLicencia));
    }

    public Resultado<CategoriaServicio> actualizarCategoria(int idCategoria, String nombre, String descripcion,
                                                            BigDecimal porcentajeComision, boolean requiereLicencia) {
        return Resultado.ejecutar(() -> categoriaService.actualizar(idCategoria, nombre, descripcion,
            porcentajeComision, requiereLicencia));
    }

    public Resultado<Void> eliminarCategoria(int idCategoria) {
        return Resultado.ejecutarVoid(() -> categoriaService.eliminar(idCategoria));
    }

    // Cuentas

    // rol null = todos los usuarios.
    public Resultado<List<Usuario>> listarUsuarios(RolUsuario rol) {
        return Resultado.ejecutar(() -> adminService.listarUsuarios(rol));
    }

    public Resultado<Void> suspender(int idUsuario, String motivo) {
        return Resultado.ejecutarVoid(() -> adminService.suspenderUsuario(idUsuario, motivo));
    }

    public Resultado<Void> activar(int idUsuario, String motivo) {
        return Resultado.ejecutarVoid(() -> adminService.activarUsuario(idUsuario, motivo));
    }

    // filtro null = todos los estados.
    public Resultado<List<Profesional>> listarCuentasProfesionales(EstadoCuenta filtro) {
        return Resultado.ejecutar(() -> penalizacionService.listarCuentasProfesionales(filtro));
    }

    public Resultado<Void> reactivar(int idProfesional, String motivo) {
        return Resultado.ejecutarVoid(() -> penalizacionService.reactivar(idProfesional, motivo));
    }

    public Resultado<Void> congelar(int idProfesional, String motivo) {
        return Resultado.ejecutarVoid(() -> penalizacionService.congelar(idProfesional, motivo));
    }

    public Resultado<Void> bloquear(int idProfesional, String motivo) {
        return Resultado.ejecutarVoid(() -> penalizacionService.bloquear(idProfesional, motivo));
    }

    public Resultado<List<AuditoriaAdmin>> listarExpedientes(int limite) {
        return Resultado.ejecutar(() -> penalizacionService.listarExpedientes(limite));
    }

    public Resultado<List<AuditoriaAdmin>> listarAuditoriaAdmin(int limite) {
        return Resultado.ejecutar(() -> adminService.listarAuditoriaAdmin(limite));
    }

    // Expediente del profesional: cancelaciones (RF-18) y valoraciones (RN-04)

    public Resultado<List<Cancelacion>> listarCancelacionesDeProfesional(int idProfesional) {
        return Resultado.ejecutar(() -> penalizacionService.listarCancelacionesDeProfesional(idProfesional));
    }

    // Cambios de fecha que el técnico hizo con menos de 24 horas y causa justificada (RF-18).
    public Resultado<List<Reprogramacion>> listarReprogramacionesJustificadas(int idProfesional) {
        return Resultado.ejecutar(() -> cancelacionService.listarReprogramacionesJustificadas(idProfesional));
    }

    public Resultado<Void> revisarCancelacion(int idCancelacion, boolean justificada, String motivo) {
        return Resultado.ejecutarVoid(() -> penalizacionService.revisarCancelacion(idCancelacion, justificada,
            motivo));
    }

    public Resultado<List<Valoracion>> valoracionesDeProfesional(int idProfesional) {
        return Resultado.ejecutar(() -> valoracionService.valoracionesDeProfesional(idProfesional));
    }

    // Disputas

    public Resultado<List<SolicitudAveria>> listarDisputas() {
        return Resultado.ejecutar(pagoService::listarDisputas);
    }

    public Resultado<DetalleDisputaDTO> detalleDisputa(int idSolicitud) {
        return Resultado.ejecutar(() -> disputaService.detalle(idSolicitud));
    }

    // Límite del motivo de una disputa, para que la vista lo pueda avisar antes de enviar.
    public int maxMotivoDisputa() {
        return PagoService.MAX_MOTIVO_DISPUTA;
    }

    public Resultado<Void> resolverDisputa(int idSolicitud, boolean reembolsar, String motivo) {
        return Resultado.ejecutarVoid(() -> pagoService.resolverDisputa(idSolicitud, reembolsar, motivo));
    }

    // Para mediar: fotos de la avería y datos de contacto del cliente.
    public Resultado<List<String>> fotosDe(int idSolicitud) {
        return Resultado.ejecutar(() -> solicitudService.fotosDe(idSolicitud));
    }

    public Resultado<ContactoObraDTO> contactoDeSolicitud(int idSolicitud) {
        return Resultado.ejecutar(() -> contactoObraService.contactoDeSolicitud(idSolicitud));
    }

    // Dashboard y auditoría de IA

    public Resultado<MetricasDashboardDTO> obtenerMetricas(PeriodoDashboard periodo) {
        return Resultado.ejecutar(() -> adminService.obtenerMetricas(periodo));
    }

    public Resultado<List<AuditoriaIA>> listarAuditoriaIA(int limite) {
        return Resultado.ejecutar(() -> auditoriaIAService.listar(limite));
    }

    public Resultado<Double> tasaAceptacion() {
        return Resultado.ejecutar(auditoriaIAService::tasaAceptacion);
    }
}
