package com.localrepair.services;

import com.localrepair.config.LoggerConfig;
import com.localrepair.enums.RolUsuario;
import com.localrepair.enums.TipoOperacionIA;
import com.localrepair.exceptions.ValidationException;
import com.localrepair.models.AuditoriaIA;
import com.localrepair.repository.AuditoriaIADAO;
import com.localrepair.repository.jdbc.AuditoriaIADAOJdbc;
import com.localrepair.security.Rbac;
import java.util.List;
import java.util.logging.Logger;

// Registro de auditoría de las interacciones con la IA (RF-27). Lo alimenta AsistenteService.
public class AuditoriaIAService {
    private static final Logger LOG = LoggerConfig.getLogger(AuditoriaIAService.class);

    private final AuditoriaIADAO auditoriaIADAO;

    public AuditoriaIAService() {
        this(new AuditoriaIADAOJdbc());
    }

    public AuditoriaIAService(AuditoriaIADAO auditoriaIADAO) {
        this.auditoriaIADAO = auditoriaIADAO;
    }

    // Uso interno (package-private, sin Rbac): lo llama AsistenteService, que ya comprobó el rol.
    // El prompt ya debe llegar anonimizado (RNF-02).
    void guardar(AuditoriaIA auditoria) {
        if (auditoria == null || auditoria.getTipoOperacion() == null || auditoria.getPromptAnonimizado() == null
            || auditoria.getRespuestaIa() == null) {
            throw new ValidationException("Faltan datos para registrar la interacción con la IA.");
        }
        auditoriaIADAO.insertar(auditoria);
        LOG.info("Auditoría de IA guardada: operación " + auditoria.getTipoOperacion());
    }

    public List<AuditoriaIA> listar(int limite) {
        Rbac.exigirRol(RolUsuario.ADMINISTRADOR);
        if (limite <= 0) {
            throw new ValidationException("El límite debe ser mayor que cero.");
        }
        return auditoriaIADAO.listar(limite);
    }

    // Porcentaje de 0 a 100.
    // El usuario decide si le sirvió la última sugerencia de ese tipo (RF-27). Sin interacción previa no hace nada.
    void registrarDecision(int idUsuario, TipoOperacionIA tipo, boolean aceptada) {
        if (tipo == null) {
            throw new ValidationException("Falta el tipo de operación de IA.");
        }
        if (auditoriaIADAO.marcarUltima(idUsuario, tipo, aceptada)) {
            LOG.info("Decisión sobre la IA guardada: " + tipo + ", " + (aceptada ? "aceptada" : "descartada"));
        }
    }

    public double tasaAceptacion() {
        Rbac.exigirRol(RolUsuario.ADMINISTRADOR);
        return auditoriaIADAO.tasaAceptacion();
    }
}
