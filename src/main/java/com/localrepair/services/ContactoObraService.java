package com.localrepair.services;

import java.util.ArrayList;
import java.util.EnumSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.logging.Logger;

import com.localrepair.config.LoggerConfig;
import com.localrepair.dto.ContactoObraDTO;
import com.localrepair.enums.EstadoSolicitud;
import com.localrepair.enums.RolUsuario;
import com.localrepair.exceptions.AccessDeniedException;
import com.localrepair.exceptions.EntityNotFoundException;
import com.localrepair.models.Cita;
import com.localrepair.models.Usuario;
import com.localrepair.repository.ContactoObraDAO;
import com.localrepair.repository.jdbc.ContactoObraDAOJdbc;
import com.localrepair.security.Rbac;

// Datos del cliente y de la vivienda para el profesional que va a hacer la obra (agenda y Mis obras, V-10 y V-11).
// Son datos personales: solo los ve el profesional asignado a partir de la cita confirmada, o un administrador.
public class ContactoObraService {

    private static final Logger LOG = LoggerConfig.getLogger(ContactoObraService.class);
    // Desde la cita confirmada hasta el final de la obra. Antes no hay profesional asignado y,
    // si la obra se cancela, el profesional ya no necesita los datos del cliente.
    static final Set<EstadoSolicitud> ESTADOS_CON_CONTACTO = EnumSet.of(
        EstadoSolicitud.CITA_CONFIRMADA, EstadoSolicitud.EN_CAMINO, EstadoSolicitud.EN_PROCESO,
        EstadoSolicitud.PENDIENTE_REPUESTO, EstadoSolicitud.FINALIZADO, EstadoSolicitud.PAGADO,
        EstadoSolicitud.EN_DISPUTA);

    private final ContactoObraDAO contactoObraDAO;

    public ContactoObraService() {
        this(new ContactoObraDAOJdbc());
    }

    public ContactoObraService(ContactoObraDAO contactoObraDAO) {
        this.contactoObraDAO = contactoObraDAO;
    }

    public ContactoObraDTO contactoDeSolicitud(int idSolicitud) {
        Usuario u = Rbac.exigirRol(RolUsuario.PROFESIONAL, RolUsuario.ADMINISTRADOR);
        ContactoObraDTO contacto = contactoObraDAO.buscarPorSolicitud(idSolicitud)
            .orElseThrow(() -> new EntityNotFoundException("La obra ya no está disponible."));
        exigirAcceso(u, contacto);
        return contacto;
    }

    public ContactoObraDTO contactoDeCita(int idCita) {
        Usuario u = Rbac.exigirRol(RolUsuario.PROFESIONAL, RolUsuario.ADMINISTRADOR);
        List<ContactoObraDTO> encontrados = contactoObraDAO.listarPorCitas(List.of(idCita));
        if (encontrados.isEmpty()) {
            throw new EntityNotFoundException("La cita ya no está disponible.");
        }
        ContactoObraDTO contacto = encontrados.get(0);
        exigirAcceso(u, contacto);
        return contacto;
    }

    // Para la agenda del mes: los contactos de todas las citas con una sola consulta.
    // Devuelve id de cita -> contacto. Si alguna cita es de otro profesional lanza AccessDeniedException.
    // Las obras ya canceladas se quedan fuera del mapa sin error, para no romper la agenda.
    public Map<Integer, ContactoObraDTO> contactosDeCitas(List<Cita> citas) {
        Usuario u = Rbac.exigirRol(RolUsuario.PROFESIONAL, RolUsuario.ADMINISTRADOR);
        Map<Integer, ContactoObraDTO> porCita = new LinkedHashMap<>();
        if (citas == null || citas.isEmpty()) {
            return porCita;
        }
        List<Integer> ids = new ArrayList<>();
        for (Cita cita : citas) {
            if (!ids.contains(cita.getIdCita())) {
                ids.add(cita.getIdCita());
            }
        }
        for (ContactoObraDTO contacto : contactoObraDAO.listarPorCitas(ids)) {
            if (u.getRol() == RolUsuario.PROFESIONAL) {
                exigirProfesionalAsignado(u, contacto);
                if (!ESTADOS_CON_CONTACTO.contains(contacto.estadoSolicitud())) {
                    continue;
                }
            }
            porCita.put(contacto.idCita(), contacto);
        }
        return porCita;
    }

    private void exigirAcceso(Usuario u, ContactoObraDTO contacto) {
        if (u.getRol() == RolUsuario.ADMINISTRADOR) {
            return;
        }
        exigirProfesionalAsignado(u, contacto);
        if (!ESTADOS_CON_CONTACTO.contains(contacto.estadoSolicitud())) {
            LOG.warning("Acceso denegado: contacto de la solicitud id " + contacto.idSolicitud()
                + " fuera de los estados permitidos");
            throw new AccessDeniedException("Los datos del cliente solo se muestran con la cita confirmada.");
        }
    }

    private void exigirProfesionalAsignado(Usuario u, ContactoObraDTO contacto) {
        if (contacto.idProfesional() == null || contacto.idProfesional() != u.getIdUsuario()) {
            LOG.warning("Acceso denegado: profesional id " + u.getIdUsuario()
                + " pidió el contacto de una obra que no tiene asignada");
            throw new AccessDeniedException("Solo el profesional asignado a esta obra puede ver los datos del cliente.");
        }
    }
}
