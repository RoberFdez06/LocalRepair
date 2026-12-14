package com.localrepair.controllers;

import com.localrepair.dto.FichaSolicitudDTO;
import com.localrepair.dto.FranjaDTO;
import com.localrepair.dto.HistorialViviendaDTO;
import com.localrepair.dto.PresupuestoConProfesionalDTO;
import com.localrepair.dto.RecomendacionDTO;
import com.localrepair.dto.TriajeResultadoDTO;
import com.localrepair.enums.EstadoCita;
import com.localrepair.enums.EstadoPresupuesto;
import com.localrepair.exceptions.EntityNotFoundException;
import com.localrepair.models.Cancelacion;
import com.localrepair.models.CategoriaServicio;
import com.localrepair.models.Cita;
import com.localrepair.models.Pago;
import com.localrepair.models.Presupuesto;
import com.localrepair.models.SolicitudAveria;
import com.localrepair.models.Valoracion;
import com.localrepair.models.Vivienda;
import com.localrepair.services.AgendaService;
import com.localrepair.services.CancelacionService;
import com.localrepair.services.CategoriaService;
import com.localrepair.services.FichaSolicitudService;
import com.localrepair.services.MatchingService;
import com.localrepair.services.PagoService;
import com.localrepair.services.PdfService;
import com.localrepair.services.PresupuestoService;
import com.localrepair.services.SolicitudService;
import com.localrepair.services.ValoracionService;
import com.localrepair.services.ViviendaService;
import java.nio.file.Path;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;
import java.util.Map;
import java.util.Optional;

public class ClienteController {
    // Días tras terminar la obra en que el pago se libera solo si el cliente no dice nada.
    public static final int DIAS_LIBERACION_AUTOMATICA = PagoService.DIAS_LIBERACION_AUTOMATICA;

    private final ViviendaService viviendaService;
    private final SolicitudService solicitudService;
    private final CategoriaService categoriaService;
    private final PresupuestoService presupuestoService;
    private final AgendaService agendaService;
    private final PagoService pagoService;
    private final ValoracionService valoracionService;
    private final CancelacionService cancelacionService;
    private final MatchingService matchingService;
    private final PdfService pdfService;
    private final FichaSolicitudService fichaService;

    public ClienteController(ViviendaService viviendaService, SolicitudService solicitudService,
                             CategoriaService categoriaService, PresupuestoService presupuestoService,
                             AgendaService agendaService, PagoService pagoService,
                             ValoracionService valoracionService, CancelacionService cancelacionService,
                             MatchingService matchingService, PdfService pdfService,
                             FichaSolicitudService fichaService) {
        this.viviendaService = viviendaService;
        this.solicitudService = solicitudService;
        this.categoriaService = categoriaService;
        this.presupuestoService = presupuestoService;
        this.agendaService = agendaService;
        this.pagoService = pagoService;
        this.valoracionService = valoracionService;
        this.cancelacionService = cancelacionService;
        this.matchingService = matchingService;
        this.pdfService = pdfService;
        this.fichaService = fichaService;
    }

    // Viviendas

    public Resultado<List<Vivienda>> listarViviendas() {
        return Resultado.ejecutar(viviendaService::listarMisViviendas);
    }

    public Resultado<Vivienda> crearVivienda(String alias, String direccion, String codigoPostal, String poblacion,
                                             String notasAcceso) {
        return Resultado.ejecutar(() -> viviendaService.crear(alias, direccion, codigoPostal, poblacion, notasAcceso));
    }

    public Resultado<Vivienda> editarVivienda(int idVivienda, String alias, String direccion, String codigoPostal,
                                              String poblacion, String notasAcceso) {
        return Resultado.ejecutar(() -> viviendaService.editar(idVivienda, alias, direccion, codigoPostal,
            poblacion, notasAcceso));
    }

    public Resultado<Void> eliminarVivienda(int idVivienda) {
        return Resultado.ejecutarVoid(() -> viviendaService.eliminar(idVivienda));
    }

    // Solicitudes

    public Resultado<SolicitudAveria> registrarSolicitud(SolicitudAveria solicitud, List<Path> adjuntos) {
        return Resultado.ejecutar(() -> solicitudService.registrarSolicitud(solicitud, adjuntos));
    }

    // Si el valor es null, el asistente no está disponible y la vista sigue en modo manual.
    public Resultado<TriajeResultadoDTO> sugerirTriaje(String descripcion) {
        return Resultado.ejecutar(() -> solicitudService.sugerirTriaje(descripcion));
    }

    public Resultado<Void> valorarSugerenciaTriaje(boolean aceptada) {
        return Resultado.ejecutarVoid(() -> solicitudService.valorarSugerenciaTriaje(aceptada));
    }

    // RF-20: Matching de profesionales recomendados
    public Resultado<List<RecomendacionDTO>> recomendarProfesionales(int idSolicitud) {
        return Resultado.ejecutar(() -> matchingService.recomendarParaSolicitud(idSolicitud));
    }

    public Resultado<List<SolicitudAveria>> misSolicitudes() {
        return Resultado.ejecutar(solicitudService::misSolicitudes);
    }

    public Resultado<SolicitudAveria> obtenerSolicitud(int idSolicitud) {
        return Resultado.ejecutar(() -> solicitudService.obtener(idSolicitud));
    }

    // Ficha de seguimiento: estado, pasos de la obra, cita y profesional.
    public Resultado<FichaSolicitudDTO> fichaSolicitud(int idSolicitud) {
        return Resultado.ejecutar(() -> fichaService.fichaDe(idSolicitud));
    }

    // Rutas de las fotos de la avería que siguen en disco (puede volver vacía).
    public Resultado<List<String>> fotosDe(int idSolicitud) {
        return Resultado.ejecutar(() -> solicitudService.fotosDe(idSolicitud));
    }

    public Resultado<Void> exportarExpediente(int idVivienda, java.nio.file.Path destino) {
        return Resultado.ejecutarVoid(() -> pdfService.exportarExpediente(idVivienda, destino));
    }

    public Resultado<Void> exportarFactura(int idVivienda, int idSolicitud, java.nio.file.Path destino) {
        return Resultado.ejecutarVoid(() -> pdfService.exportarFactura(idVivienda, idSolicitud, destino));
    }

    public Resultado<List<HistorialViviendaDTO>> libroTecnico(int idVivienda) {
        return Resultado.ejecutar(() -> solicitudService.libroTecnico(idVivienda));
    }

    public Resultado<List<CategoriaServicio>> listarCategorias() {
        return Resultado.ejecutar(categoriaService::listar);
    }

    // Comparador de presupuestos

    public Resultado<List<PresupuestoConProfesionalDTO>> compararPresupuestos(int idSolicitud) {
        return Resultado.ejecutar(() -> presupuestoService.compararPresupuestos(idSolicitud));
    }

    // Reserva de cita

    public Resultado<List<FranjaDTO>> franjasLibres(int idProfesional, LocalDate fecha) {
        return Resultado.ejecutar(() -> agendaService.franjasLibres(idProfesional, fecha));
    }

    public Resultado<Cita> reservarCita(int idPresupuesto, LocalDate fecha, LocalTime inicio, LocalTime fin) {
        return Resultado.ejecutar(() -> agendaService.reservarCita(idPresupuesto, fecha, inicio, fin));
    }

    public Resultado<List<Cita>> misCitas() {
        return Resultado.ejecutar(agendaService::misCitas);
    }

    // Cita programada de la solicitud, la del presupuesto aceptado. Falla si no hay ninguna que se pueda cambiar.
    public Resultado<Cita> citaDeSolicitud(int idSolicitud) {
        return Resultado.ejecutar(() -> {
            Presupuesto aceptado = presupuestoService.compararPresupuestos(idSolicitud).stream()
                .map(PresupuestoConProfesionalDTO::presupuesto)
                .filter(p -> p.getEstado() == EstadoPresupuesto.ACEPTADO).findFirst()
                .orElseThrow(() -> new EntityNotFoundException(
                    "No se encuentra el presupuesto aceptado de esta solicitud."));
            return agendaService.misCitas().stream()
                .filter(c -> c.getIdPresupuesto() == aceptado.getIdPresupuesto()
                    && c.getEstado() == EstadoCita.PROGRAMADA)
                .findFirst().orElseThrow(() -> new EntityNotFoundException(
                    "Esta solicitud no tiene una cita programada que se pueda cambiar."));
        });
    }

    // Pago

    public Resultado<Pago> registrarPago(int idPresupuesto) {
        return Resultado.ejecutar(() -> pagoService.registrarPago(idPresupuesto));
    }

    // Solicitudes con cita y presupuesto aceptado que aún no tienen pago. Clave: id de la solicitud.
    public Resultado<Map<Integer, Presupuesto>> pendientesDePago() {
        return Resultado.ejecutar(pagoService::pendientesDePago);
    }

    public Resultado<Void> confirmarConformidad(int idSolicitud) {
        return Resultado.ejecutarVoid(() -> pagoService.confirmarConformidad(idSolicitud));
    }

    // Límite del motivo de una disputa, para que la vista lo pueda avisar antes de enviar.
    public int maxMotivoDisputa() {
        return PagoService.MAX_MOTIVO_DISPUTA;
    }

    public Resultado<Void> abrirDisputa(int idSolicitud, String motivo) {
        return Resultado.ejecutarVoid(() -> pagoService.abrirDisputa(idSolicitud, motivo));
    }

    public Resultado<Optional<Pago>> obtenerPago(int idPresupuesto) {
        return Resultado.ejecutar(() -> pagoService.obtenerPago(idPresupuesto));
    }

    // Valoraciones

    public Resultado<Valoracion> valorar(int idSolicitud, int puntuacion, String comentario) {
        return Resultado.ejecutar(() -> valoracionService.valorar(idSolicitud, puntuacion, comentario));
    }

    public Resultado<List<Valoracion>> misValoraciones() {
        return Resultado.ejecutar(valoracionService::misValoraciones);
    }

    // Cancelación y reprogramación

    public Resultado<Cancelacion> cancelar(int idSolicitud, String motivo) {
        return Resultado.ejecutar(() -> cancelacionService.cancelarComoCliente(idSolicitud, motivo));
    }

    public Resultado<Cita> reprogramar(int idSolicitud, LocalDate nuevaFecha, LocalTime nuevoInicio,
                                       LocalTime nuevoFin) {
        return Resultado.ejecutar(() -> cancelacionService.reprogramarCita(idSolicitud, nuevaFecha, nuevoInicio,
            nuevoFin));
    }

    // Franjas de la misma duración que la cita, para moverla a otro día u hora.
    public Resultado<List<FranjaDTO>> franjasParaReprogramar(int idSolicitud, LocalDate fecha) {
        return Resultado.ejecutar(() -> cancelacionService.franjasParaReprogramar(idSolicitud, fecha));
    }
}
