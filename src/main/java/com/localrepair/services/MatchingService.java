package com.localrepair.services;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;

import com.localrepair.dto.RecomendacionDTO;
import com.localrepair.dto.TrabajoProfesionalDTO;
import com.localrepair.enums.RolUsuario;
import com.localrepair.exceptions.EntityNotFoundException;
import com.localrepair.models.Profesional;
import com.localrepair.models.SolicitudAveria;
import com.localrepair.models.Usuario;
import com.localrepair.models.Vivienda;
import com.localrepair.repository.CitaDAO;
import com.localrepair.repository.ProfesionalDAO;
import com.localrepair.repository.SolicitudDAO;
import com.localrepair.repository.ViviendaDAO;
import com.localrepair.repository.jdbc.CitaDAOJdbc;
import com.localrepair.repository.jdbc.ProfesionalDAOJdbc;
import com.localrepair.repository.jdbc.SolicitudDAOJdbc;
import com.localrepair.repository.jdbc.ViviendaDAOJdbc;
import com.localrepair.security.Rbac;

// Servicio de Matching y recomendación de profesionales (RF-20, CU-18).
// Evalúa cercanía de código postal, disponibilidad de agenda, valoración media y tasa de éxito (fórmula explicable en Java).
// Tasa de éxito: terminados bien / (terminados bien + cancelaciones injustificadas del técnico + disputas perdidas).
public class MatchingService {

    private static final int TOP_RECOMENDADOS = 3;
    // Coma decimal en el texto del motivo, como el resto de la app.
    private static final Locale ES = Locale.forLanguageTag("es-ES");
    private static final double PUNTOS_EXITO_MAX = 10.0;
    private static final double PUNTOS_EXITO_SIN_HISTORIAL = 5.0;

    private final ProfesionalDAO profesionalDAO;
    private final SolicitudDAO solicitudDAO;
    private final ViviendaDAO viviendaDAO;
    private final CitaDAO citaDAO;

    public MatchingService() {
        this(new ProfesionalDAOJdbc(), new SolicitudDAOJdbc(), new ViviendaDAOJdbc(), new CitaDAOJdbc());
    }

    public MatchingService(ProfesionalDAO profesionalDAO, SolicitudDAO solicitudDAO,
                           ViviendaDAO viviendaDAO, CitaDAO citaDAO) {
        this.profesionalDAO = Objects.requireNonNull(profesionalDAO);
        this.solicitudDAO = Objects.requireNonNull(solicitudDAO);
        this.viviendaDAO = Objects.requireNonNull(viviendaDAO);
        this.citaDAO = Objects.requireNonNull(citaDAO);
    }

    public List<RecomendacionDTO> recomendarParaSolicitud(int idSolicitud) {
        Usuario cliente = Rbac.exigirRol(RolUsuario.CLIENTE);
        SolicitudAveria solicitud = solicitudDAO.buscarPorId(idSolicitud)
            .orElseThrow(() -> new EntityNotFoundException("La solicitud ya no está disponible."));
        Rbac.exigirPropietario(cliente, solicitud.getIdCliente());

        Vivienda vivienda = viviendaDAO.buscarPorId(solicitud.getIdVivienda())
            .orElseThrow(() -> new EntityNotFoundException("La vivienda ya no está disponible."));

        return calcularRecomendaciones(solicitud.getIdCategoria(), vivienda.getCodigoPostal());
    }

    public List<RecomendacionDTO> calcularRecomendaciones(int idCategoria, String cpCliente) {
        List<Profesional> candidatos = profesionalDAO.listarActivosAcreditadosEnCategoria(idCategoria);
        if (candidatos.isEmpty()) {
            return List.of();
        }

        LocalDate hoy = LocalDate.now();
        LocalDate finVentana = hoy.plusDays(3);

        // Una sola consulta con las citas próximas de todos los candidatos (antes era una por profesional).
        List<Integer> ids = candidatos.stream().map(Profesional::getIdUsuario).toList();
        Map<Integer, Integer> citasPorProfesional = citaDAO.contarCitasPorProfesionalEntre(ids, hoy, finVentana);

        // Tasa de éxito: trabajos terminados bien frente a fallos del técnico. También una sola consulta.
        Map<Integer, Integer> bienPorProfesional = new HashMap<>();
        Map<Integer, Integer> malPorProfesional = new HashMap<>();
        for (TrabajoProfesionalDTO t : solicitudDAO.listarTrabajosDeProfesionales(ids)) {
            switch (t.estado()) {
                // Una disputa ganada por el técnico también acaba en PAGADO.
                case FINALIZADO, PAGADO -> bienPorProfesional.merge(t.idProfesional(), 1, Integer::sum);
                // Vale lo que diga ahora la cancelación (el administrador puede haberla corregido).
                case CANCELADO_PRO -> {
                    if (t.cancelacionProfesionalInjustificada()) {
                        malPorProfesional.merge(t.idProfesional(), 1, Integer::sum);
                    }
                }
                // Sin cancelación del cliente, la obra solo llega aquí si el administrador reembolsó
                // una disputa (PagoService.resolverDisputa): disputa perdida por el técnico.
                case CANCELADO_CLIENTE -> {
                    if (!t.canceladaPorCliente()) {
                        malPorProfesional.merge(t.idProfesional(), 1, Integer::sum);
                    }
                }
                // Obras abiertas o en disputa: todavía no cuentan.
                default -> { }
            }
        }

        List<PuntuacionCandidato> puntuados = new ArrayList<>();
        for (Profesional pro : candidatos) {
            double puntosCercania = 0.0;
            Double distanciaKm = 50.0;
            String cpPro = pro.getCodigoPostalBase() == null ? "" : pro.getCodigoPostalBase().trim();
            String cpCli = cpCliente == null ? "" : cpCliente.trim();

            if (!cpPro.isEmpty() && !cpCli.isEmpty()) {
                if (cpPro.equals(cpCli)) {
                    puntosCercania = 40.0;
                    distanciaKm = 2.0;
                } else if (cpPro.length() >= 3 && cpCli.length() >= 3 && cpPro.substring(0, 3).equals(cpCli.substring(0, 3))) {
                    puntosCercania = 25.0;
                    distanciaKm = 12.0;
                } else if (cpPro.length() >= 2 && cpCli.length() >= 2 && cpPro.substring(0, 2).equals(cpCli.substring(0, 2))) {
                    puntosCercania = 10.0;
                    distanciaKm = 30.0;
                }
            }

            BigDecimal media = Optional.ofNullable(pro.getPuntuacionMedia()).orElse(BigDecimal.valueOf(3.0));
            double puntosValoracion = (media.doubleValue() / 5.0) * 30.0;

            int citasProximas = citasPorProfesional.getOrDefault(pro.getIdUsuario(), 0);
            double puntosDisponibilidad = citasProximas <= 2 ? 20.0 : (citasProximas <= 5 ? 10.0 : 0.0);

            double puntosExito = puntosExito(bienPorProfesional.getOrDefault(pro.getIdUsuario(), 0),
                malPorProfesional.getOrDefault(pro.getIdUsuario(), 0));

            double scoreFinal = BigDecimal.valueOf(puntosCercania + puntosValoracion + puntosDisponibilidad + puntosExito)
                .setScale(1, RoundingMode.HALF_UP)
                .doubleValue();

            String motivo = String.format(ES,
                "Cercanía: %.1f pts | Reputación: %.1f pts | Disponibilidad: %.1f pts | Éxito: %.1f pts",
                puntosCercania, puntosValoracion, puntosDisponibilidad, puntosExito);

            String nombreCompleto = pro.getNombre() + " " + (pro.getApellidos() == null ? "" : pro.getApellidos()).trim();
            puntuados.add(new PuntuacionCandidato(pro.getIdUsuario(), nombreCompleto, media, distanciaKm, scoreFinal, motivo));
        }

        return puntuados.stream()
            .sorted(Comparator.comparingDouble(PuntuacionCandidato::score).reversed())
            .limit(TOP_RECOMENDADOS)
            .map(p -> new RecomendacionDTO(p.id(), p.nombre(), p.media(), p.distancia(), p.score(), p.motivo()))
            .toList();
    }

    // éxito = bien / (bien + mal). Sin ningún trabajo cerrado se da la mitad de los puntos.
    static double puntosExito(int terminadosBien, int fallos) {
        int cerrados = terminadosBien + fallos;
        if (cerrados == 0) {
            return PUNTOS_EXITO_SIN_HISTORIAL;
        }
        return (double) terminadosBien / cerrados * PUNTOS_EXITO_MAX;
    }

    private record PuntuacionCandidato(int id, String nombre, BigDecimal media, Double distancia, double score, String motivo) {
    }
}
