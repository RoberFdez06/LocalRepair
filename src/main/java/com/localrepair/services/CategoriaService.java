package com.localrepair.services;

import com.localrepair.config.LoggerConfig;
import com.localrepair.enums.RolUsuario;
import com.localrepair.exceptions.DuplicateKeyException;
import com.localrepair.exceptions.EntityNotFoundException;
import com.localrepair.exceptions.ReferencedEntityException;
import com.localrepair.exceptions.ValidationException;
import com.localrepair.models.CategoriaServicio;
import com.localrepair.models.Usuario;
import com.localrepair.repository.CategoriaDAO;
import com.localrepair.repository.jdbc.CategoriaDAOJdbc;
import com.localrepair.security.Rbac;
import com.localrepair.util.Validador;
import java.math.BigDecimal;
import java.util.List;
import java.util.logging.Logger;

// Categorías de servicio y comisiones (RF-29, CU-22, RN-03). Solo el administrador las modifica.
public class CategoriaService {
    private static final Logger LOG = LoggerConfig.getLogger(CategoriaService.class);

    private final CategoriaDAO categoriaDAO;
    private volatile List<CategoriaServicio> cacheCategorias;

    public CategoriaService() {
        this(new CategoriaDAOJdbc());
    }

    public CategoriaService(CategoriaDAO categoriaDAO) {
        this.categoriaDAO = categoriaDAO;
    }

    // O1: Caché en memoria con doble comprobación para evitar consultas repetidas a MySQL.
    public List<CategoriaServicio> listar() {
        Rbac.exigirRol(RolUsuario.CLIENTE, RolUsuario.PROFESIONAL, RolUsuario.ADMINISTRADOR);
        if (cacheCategorias == null) {
            synchronized (this) {
                if (cacheCategorias == null) {
                    cacheCategorias = List.copyOf(categoriaDAO.listar());
                }
            }
        }
        return cacheCategorias;
    }

    public synchronized void invalidarCache() {
        cacheCategorias = null;
    }

    public CategoriaServicio crear(String nombre, String descripcion, BigDecimal porcentajeComision,
                                   boolean requiereLicencia) {
        Usuario admin = Rbac.exigirRol(RolUsuario.ADMINISTRADOR);
        CategoriaServicio c = new CategoriaServicio();
        validarYRellenar(c, nombre, descripcion, porcentajeComision, requiereLicencia);
        if (categoriaDAO.buscarPorNombre(c.getNombreCategoria()).isPresent()) {
            throw new DuplicateKeyException("Ya existe una categoría con ese nombre.");
        }
        categoriaDAO.insertar(c);
        invalidarCache();
        LOG.info("Categoría creada: id " + c.getIdCategoria() + " por admin id " + admin.getIdUsuario());
        return c;
    }

    public CategoriaServicio actualizar(int idCategoria, String nombre, String descripcion,
                                        BigDecimal porcentajeComision, boolean requiereLicencia) {
        Usuario admin = Rbac.exigirRol(RolUsuario.ADMINISTRADOR);
        CategoriaServicio c = categoriaDAO.buscarPorId(idCategoria)
            .orElseThrow(() -> new EntityNotFoundException("La categoría ya no existe."));
        validarYRellenar(c, nombre, descripcion, porcentajeComision, requiereLicencia);
        var otra = categoriaDAO.buscarPorNombre(c.getNombreCategoria());
        if (otra.isPresent() && otra.get().getIdCategoria() != idCategoria) {
            throw new DuplicateKeyException("Ya existe una categoría con ese nombre.");
        }
        categoriaDAO.actualizar(c);
        invalidarCache();
        LOG.info("Categoría actualizada: id " + idCategoria + " por admin id " + admin.getIdUsuario());
        return c;
    }

    public void eliminar(int idCategoria) {
        Usuario admin = Rbac.exigirRol(RolUsuario.ADMINISTRADOR);
        categoriaDAO.buscarPorId(idCategoria)
            .orElseThrow(() -> new EntityNotFoundException("La categoría ya no existe."));
        try {
            categoriaDAO.eliminar(idCategoria);
            invalidarCache();
        } catch (ReferencedEntityException e) {
            // La FK con solicitudes impide borrarla.
            throw new ValidationException("No se puede eliminar una categoría con solicitudes.", e);
        }
        LOG.info("Categoría eliminada: id " + idCategoria + " por admin id " + admin.getIdUsuario());
    }

    private void validarYRellenar(CategoriaServicio c, String nombre, String descripcion, BigDecimal porcentaje,
                                  boolean requiereLicencia) {
        Validador.exigirNoVacio("nombre de la categoría", nombre);
        Validador.exigirRango("porcentaje de comisión", porcentaje, BigDecimal.ZERO, new BigDecimal("100"));
        c.setNombreCategoria(nombre.trim());
        c.setDescripcion(descripcion);
        c.setPorcentajeComision(porcentaje);
        c.setRequiereLicencia(requiereLicencia);
    }
}
