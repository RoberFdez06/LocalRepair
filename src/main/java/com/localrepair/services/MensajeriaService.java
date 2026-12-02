package com.localrepair.services;

import com.localrepair.config.LoggerConfig;
import com.localrepair.dto.ConversacionDTO;
import com.localrepair.enums.RolUsuario;
import com.localrepair.exceptions.AccessDeniedException;
import com.localrepair.exceptions.EntityNotFoundException;
import com.localrepair.exceptions.ValidationException;
import com.localrepair.models.Mensaje;
import com.localrepair.models.Presupuesto;
import com.localrepair.models.SolicitudAveria;
import com.localrepair.models.Usuario;
import com.localrepair.repository.MensajeDAO;
import com.localrepair.repository.PresupuestoDAO;
import com.localrepair.repository.SolicitudDAO;
import com.localrepair.repository.UsuarioDAO;
import com.localrepair.repository.jdbc.MensajeDAOJdbc;
import com.localrepair.repository.jdbc.PresupuestoDAOJdbc;
import com.localrepair.repository.jdbc.SolicitudDAOJdbc;
import com.localrepair.repository.jdbc.UsuarioDAOJdbc;
import com.localrepair.security.Rbac;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.logging.Logger;

// Mensajes entre cliente y profesional ligados a una solicitud (RF-31).
// Participan solo el cliente dueño de la solicitud y los profesionales que le han enviado un presupuesto,
// esté como esté ese presupuesto. Así el técnico puede leer y contestar antes de que se lo acepten.
public class MensajeriaService {
    private static final Logger LOG = LoggerConfig.getLogger(MensajeriaService.class);

    static final int MAX_CARACTERES = 2000;

    private final MensajeDAO mensajeDAO;
    private final SolicitudDAO solicitudDAO;
    private final PresupuestoDAO presupuestoDAO;
    private final UsuarioDAO usuarioDAO;
    private final NotificacionService notificacionService;

    public MensajeriaService() {
        this(new MensajeDAOJdbc(), new SolicitudDAOJdbc(), new PresupuestoDAOJdbc(), new UsuarioDAOJdbc(),
            new NotificacionService());
    }

    public MensajeriaService(MensajeDAO mensajeDAO, SolicitudDAO solicitudDAO, PresupuestoDAO presupuestoDAO,
                             UsuarioDAO usuarioDAO, NotificacionService notificacionService) {
        this.mensajeDAO = mensajeDAO;
        this.solicitudDAO = solicitudDAO;
        this.presupuestoDAO = presupuestoDAO;
        this.usuarioDAO = usuarioDAO;
        this.notificacionService = notificacionService;
    }

    public Mensaje enviar(int idSolicitud, int idReceptor, String contenido) {
        Usuario emisor = Rbac.exigirRol(RolUsuario.CLIENTE, RolUsuario.PROFESIONAL);
        if (contenido == null || contenido.isBlank()) {
            throw new ValidationException("El mensaje no puede estar vacío.");
        }
        if (contenido.length() > MAX_CARACTERES) {
            throw new ValidationException("El mensaje no puede superar los " + MAX_CARACTERES + " caracteres.");
        }
        SolicitudAveria solicitud = cargarSolicitud(idSolicitud);
        exigirConversacionValida(solicitud, emisor.getIdUsuario(), idReceptor);

        Mensaje m = new Mensaje();
        m.setIdSolicitud(idSolicitud);
        m.setIdEmisor(emisor.getIdUsuario());
        m.setIdReceptor(idReceptor);
        m.setContenido(contenido.trim());
        mensajeDAO.insertar(m);
        notificacionService.notificar(idReceptor, "Mensaje nuevo",
            emisor.getNombre() + " te ha enviado un mensaje sobre la solicitud \"" + solicitud.getTitulo() + "\".");
        LOG.info("Mensaje enviado en solicitud id " + idSolicitud);
        return m;
    }

    // Solo los mensajes entre el usuario actual y el otro participante, del más antiguo al más reciente.
    public List<Mensaje> listarConversacion(int idSolicitud, int idOtroUsuario) {
        Usuario yo = Rbac.exigirRol(RolUsuario.CLIENTE, RolUsuario.PROFESIONAL);
        SolicitudAveria solicitud = cargarSolicitud(idSolicitud);
        exigirConversacionValida(solicitud, yo.getIdUsuario(), idOtroUsuario);
        int idYo = yo.getIdUsuario();
        return mensajeDAO.listarPorSolicitud(idSolicitud).stream()
            .filter(m -> (m.getIdEmisor() == idYo && m.getIdReceptor() == idOtroUsuario)
                || (m.getIdEmisor() == idOtroUsuario && m.getIdReceptor() == idYo))
            .toList();
    }

    // Marca como leídos los mensajes de la solicitud dirigidos al usuario actual.
    public int marcarLeidos(int idSolicitud) {
        Usuario yo = Rbac.exigirRol(RolUsuario.CLIENTE, RolUsuario.PROFESIONAL);
        SolicitudAveria solicitud = cargarSolicitud(idSolicitud);
        if (!esParticipante(solicitud, yo.getIdUsuario())) {
            throw new AccessDeniedException("No participas en esta conversación.");
        }
        return mensajeDAO.marcarLeidos(idSolicitud, yo.getIdUsuario());
    }

    // Marca como leídos solo los mensajes que esa persona envió al usuario actual en la solicitud.
    // El cliente puede hablar con varios técnicos en la misma solicitud y cada conversación lleva su contador.
    public int marcarLeidos(int idSolicitud, int idOtroUsuario) {
        Usuario yo = Rbac.exigirRol(RolUsuario.CLIENTE, RolUsuario.PROFESIONAL);
        SolicitudAveria solicitud = cargarSolicitud(idSolicitud);
        exigirConversacionValida(solicitud, yo.getIdUsuario(), idOtroUsuario);
        return mensajeDAO.marcarLeidosDe(idSolicitud, yo.getIdUsuario(), idOtroUsuario);
    }

    // Total de mensajes sin leer del usuario actual. Lo usa el contador del menú.
    public int contarNoLeidos() {
        Usuario yo = Rbac.exigirRol(RolUsuario.CLIENTE, RolUsuario.PROFESIONAL);
        return mensajeDAO.contarNoLeidosPorConversacion(yo.getIdUsuario()).values().stream()
            .mapToInt(Integer::intValue).sum();
    }

    // Bandeja del usuario actual. Una fila por solicitud y persona con la que puede hablar.
    // Primero las que tienen mensajes sin leer y después las solicitudes más nuevas.
    public List<ConversacionDTO> misConversaciones() {
        Usuario yo = Rbac.exigirRol(RolUsuario.CLIENTE, RolUsuario.PROFESIONAL);
        Map<String, Integer> noLeidos = mensajeDAO.contarNoLeidosPorConversacion(yo.getIdUsuario());
        Map<Integer, String> nombres = new LinkedHashMap<>();
        List<ConversacionDTO> lista = new ArrayList<>();
        if (yo.getRol() == RolUsuario.PROFESIONAL) {
            Map<Integer, Presupuesto> porSolicitud = new LinkedHashMap<>();
            for (Presupuesto p : presupuestoDAO.listarPorProfesional(yo.getIdUsuario())) {
                // Si hay varios presupuestos en la misma solicitud se queda el último.
                porSolicitud.merge(p.getIdSolicitud(), p,
                    (a, b) -> b.getIdPresupuesto() > a.getIdPresupuesto() ? b : a);
            }
            for (Presupuesto p : porSolicitud.values()) {
                solicitudDAO.buscarPorId(p.getIdSolicitud()).ifPresent(s -> lista.add(new ConversacionDTO(
                    s.getIdSolicitud(), s.getTitulo(), s.getEstado(), s.getIdCliente(),
                    nombreDe(s.getIdCliente(), nombres, "Cliente"), p.getEstado(),
                    noLeidos.getOrDefault(MensajeDAO.clave(s.getIdSolicitud(), s.getIdCliente()), 0))));
            }
        } else {
            for (SolicitudAveria s : solicitudDAO.listarPorCliente(yo.getIdUsuario())) {
                Map<Integer, Presupuesto> porTecnico = new LinkedHashMap<>();
                for (Presupuesto p : presupuestoDAO.listarPorSolicitud(s.getIdSolicitud())) {
                    porTecnico.merge(p.getIdProfesional(), p,
                        (a, b) -> b.getIdPresupuesto() > a.getIdPresupuesto() ? b : a);
                }
                for (Presupuesto p : porTecnico.values()) {
                    lista.add(new ConversacionDTO(s.getIdSolicitud(), s.getTitulo(), s.getEstado(),
                        p.getIdProfesional(), nombreDe(p.getIdProfesional(), nombres, "Técnico"), p.getEstado(),
                        noLeidos.getOrDefault(MensajeDAO.clave(s.getIdSolicitud(), p.getIdProfesional()), 0)));
                }
            }
        }
        lista.sort(Comparator.comparing((ConversacionDTO c) -> c.noLeidos() > 0 ? 0 : 1)
            .thenComparing(ConversacionDTO::idSolicitud, Comparator.reverseOrder()));
        return lista;
    }

    private String nombreDe(int idUsuario, Map<Integer, String> cache, String porDefecto) {
        return cache.computeIfAbsent(idUsuario, id -> usuarioDAO.buscarPorId(id)
            .map(u -> (u.getNombre() + " " + (u.getApellidos() == null ? "" : u.getApellidos())).trim())
            .orElse(porDefecto));
    }

    private SolicitudAveria cargarSolicitud(int idSolicitud) {
        return solicitudDAO.buscarPorId(idSolicitud)
            .orElseThrow(() -> new EntityNotFoundException("La solicitud ya no está disponible."));
    }

    // Uno de los dos debe ser el cliente dueño y el otro un profesional con presupuesto en la solicitud.
    private void exigirConversacionValida(SolicitudAveria solicitud, int idEmisor, int idReceptor) {
        if (idEmisor == idReceptor) {
            throw new ValidationException("No puedes enviarte mensajes a ti mismo.");
        }
        int idCliente = solicitud.getIdCliente();
        boolean clienteEnConversacion = idEmisor == idCliente || idReceptor == idCliente;
        int idOtro = idEmisor == idCliente ? idReceptor : idEmisor;
        if (!clienteEnConversacion || !tienePresupuesto(solicitud.getIdSolicitud(), idOtro)) {
            throw new AccessDeniedException("Solo pueden hablar el cliente y un profesional con presupuesto "
                + "en esta solicitud.");
        }
    }

    private boolean esParticipante(SolicitudAveria solicitud, int idUsuario) {
        return idUsuario == solicitud.getIdCliente() || tienePresupuesto(solicitud.getIdSolicitud(), idUsuario);
    }

    private boolean tienePresupuesto(int idSolicitud, int idProfesional) {
        for (Presupuesto p : presupuestoDAO.listarPorSolicitud(idSolicitud)) {
            if (p.getIdProfesional() == idProfesional) {
                return true;
            }
        }
        return false;
    }
}
