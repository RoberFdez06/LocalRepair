package com.localrepair.services;

import com.localrepair.config.LoggerConfig;
import com.localrepair.enums.RolUsuario;
import com.localrepair.exceptions.EntityNotFoundException;
import com.localrepair.exceptions.ReferencedEntityException;
import com.localrepair.exceptions.ValidationException;
import com.localrepair.models.Usuario;
import com.localrepair.models.Vivienda;
import com.localrepair.repository.ViviendaDAO;
import com.localrepair.repository.jdbc.ViviendaDAOJdbc;
import com.localrepair.security.Rbac;
import com.localrepair.util.Validador;
import java.util.List;
import java.util.logging.Logger;

// Viviendas del cliente (RF-04, CU-04). Un cliente solo toca sus propias viviendas.
public class ViviendaService {
    private static final Logger LOG = LoggerConfig.getLogger(ViviendaService.class);

    private final ViviendaDAO viviendaDAO;

    public ViviendaService() {
        this(new ViviendaDAOJdbc());
    }

    public ViviendaService(ViviendaDAO viviendaDAO) {
        this.viviendaDAO = viviendaDAO;
    }

    public Vivienda crear(String alias, String direccion, String codigoPostal, String poblacion,
                          String notasAcceso) {
        Usuario cliente = Rbac.exigirRol(RolUsuario.CLIENTE);
        Vivienda v = new Vivienda();
        v.setIdCliente(cliente.getIdUsuario());
        rellenar(v, alias, direccion, codigoPostal, poblacion, notasAcceso);
        viviendaDAO.insertar(v);
        LOG.info("Vivienda creada: id " + v.getIdVivienda() + ", cliente id " + cliente.getIdUsuario());
        return v;
    }

    public Vivienda editar(int idVivienda, String alias, String direccion, String codigoPostal, String poblacion,
                           String notasAcceso) {
        Usuario cliente = Rbac.exigirRol(RolUsuario.CLIENTE);
        Vivienda v = obtenerPropia(idVivienda, cliente);
        rellenar(v, alias, direccion, codigoPostal, poblacion, notasAcceso);
        viviendaDAO.actualizar(v);
        LOG.info("Vivienda actualizada: id " + idVivienda);
        return v;
    }

    public void eliminar(int idVivienda) {
        Usuario cliente = Rbac.exigirRol(RolUsuario.CLIENTE);
        obtenerPropia(idVivienda, cliente);
        try {
            viviendaDAO.eliminar(idVivienda);
        } catch (ReferencedEntityException e) {
            // La FK con solicitudes impide borrarla.
            throw new ValidationException("No se puede eliminar una vivienda con solicitudes.", e);
        }
        LOG.info("Vivienda eliminada: id " + idVivienda);
    }

    public List<Vivienda> listarMisViviendas() {
        Usuario cliente = Rbac.exigirRol(RolUsuario.CLIENTE);
        return viviendaDAO.listarPorCliente(cliente.getIdUsuario());
    }

    private Vivienda obtenerPropia(int idVivienda, Usuario cliente) {
        Vivienda v = viviendaDAO.buscarPorId(idVivienda)
            .orElseThrow(() -> new EntityNotFoundException("La vivienda ya no está disponible."));
        Rbac.exigirPropietario(cliente, v.getIdCliente());
        return v;
    }

    private void rellenar(Vivienda v, String alias, String direccion, String codigoPostal, String poblacion,
                          String notasAcceso) {
        Validador.exigirNoVacio("alias", alias);
        Validador.exigirNoVacio("dirección", direccion);
        Validador.exigirNoVacio("código postal", codigoPostal);
        Validador.exigirNoVacio("población", poblacion);
        v.setAlias(alias.trim());
        v.setDireccion(direccion.trim());
        v.setCodigoPostal(codigoPostal.trim());
        v.setPoblacion(poblacion.trim());
        v.setNotasAcceso(notasAcceso);
    }
}
