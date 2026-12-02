package com.localrepair.services;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.sql.Connection;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import com.localrepair.dto.ContactoObraDTO;
import com.localrepair.dto.FiltroMarketplaceDTO;
import com.localrepair.dto.HistorialViviendaDTO;
import com.localrepair.dto.PresupuestoConProfesionalDTO;
import com.localrepair.dto.ResumenMarketplaceDTO;
import com.localrepair.dto.TrabajoProfesionalDTO;
import com.localrepair.enums.EstadoCita;
import com.localrepair.enums.EstadoCuenta;
import com.localrepair.enums.EstadoPago;
import com.localrepair.enums.EstadoPresupuesto;
import com.localrepair.enums.EstadoSolicitud;
import com.localrepair.enums.RolUsuario;
import com.localrepair.exceptions.DuplicateKeyException;
import com.localrepair.models.AdjuntoSolicitud;
import com.localrepair.models.AuditoriaAdmin;
import com.localrepair.models.Cancelacion;
import com.localrepair.models.CategoriaServicio;
import com.localrepair.models.Cita;
import com.localrepair.models.Cliente;
import com.localrepair.models.Notificacion;
import com.localrepair.models.Pago;
import com.localrepair.models.Presupuesto;
import com.localrepair.models.Profesional;
import com.localrepair.models.Reprogramacion;
import com.localrepair.models.SolicitudAveria;
import com.localrepair.models.TokenRecuperacion;
import com.localrepair.models.Usuario;
import com.localrepair.models.Valoracion;
import com.localrepair.models.Vivienda;
import com.localrepair.repository.AdjuntoDAO;
import com.localrepair.repository.AuditoriaAdminDAO;
import com.localrepair.repository.CancelacionDAO;
import com.localrepair.repository.CategoriaDAO;
import com.localrepair.repository.CitaDAO;
import com.localrepair.repository.ClienteDAO;
import com.localrepair.repository.ContactoObraDAO;
import com.localrepair.repository.NotificacionDAO;
import com.localrepair.repository.PagoDAO;
import com.localrepair.repository.PresupuestoDAO;
import com.localrepair.repository.ProfesionalDAO;
import com.localrepair.repository.ReprogramacionDAO;
import com.localrepair.repository.SolicitudDAO;
import com.localrepair.repository.TokenRecuperacionDAO;
import com.localrepair.repository.UsuarioDAO;
import com.localrepair.repository.ValoracionDAO;
import com.localrepair.repository.ViviendaDAO;

// DAOs falsos en memoria compartidos por las pruebas de casos límite.
// Imitan el contrato de las consultas reales (por ejemplo, el solapamiento o los tokens vigentes) sin MySQL.
final class DaosFalsos {

    private DaosFalsos() {
    }

    static class Solicitudes implements SolicitudDAO {
        final Map<Integer, SolicitudAveria> filas = new HashMap<>();
        final Map<Integer, EstadoSolicitud> estadosGuardados = new HashMap<>();
        final List<SolicitudAveria> finalizadasAntiguas = new ArrayList<>();
        final List<SolicitudAveria> presupuestadasSinVigente = new ArrayList<>();
        // Lo que devuelve listarTrabajosDeProfesionales (filtrado por los ids pedidos).
        final List<TrabajoProfesionalDTO> trabajos = new ArrayList<>();

        void poner(SolicitudAveria s) { filas.put(s.getIdSolicitud(), s); }

        public Optional<SolicitudAveria> buscarPorId(int id) { return Optional.ofNullable(filas.get(id)); }
        public Optional<SolicitudAveria> buscarPorIdParaActualizar(int id, Connection c) { return buscarPorId(id); }
        public boolean actualizarEstado(int id, EstadoSolicitud e, Connection c) { estadosGuardados.put(id, e); return true; }
        public boolean actualizarEstado(int id, EstadoSolicitud e) { estadosGuardados.put(id, e); return true; }
        public int insertar(SolicitudAveria s) { return insertar(s, null); }
        public int insertar(SolicitudAveria s, Connection c) {
            s.setIdSolicitud(filas.size() + 1);
            poner(s);
            return s.getIdSolicitud();
        }
        public List<SolicitudAveria> listarPorEstado(EstadoSolicitud e) {
            return filas.values().stream().filter(s -> s.getEstado() == e).toList();
        }
        public List<SolicitudAveria> listarPorCliente(int id) {
            return filas.values().stream().filter(s -> s.getIdCliente() == id).toList();
        }
        public List<ResumenMarketplaceDTO> listarAbiertasParaProfesional(FiltroMarketplaceDTO f) { return List.of(); }
        public List<ResumenMarketplaceDTO> listarAbiertasParaProfesional(FiltroMarketplaceDTO f, int id) { return List.of(); }
        public List<SolicitudAveria> listarPresupuestadasSinPresupuestoVigente() { return presupuestadasSinVigente; }
        public List<SolicitudAveria> listarFinalizadasAntesDe(LocalDateTime limite) { return finalizadasAntiguas; }
        public List<SolicitudAveria> listarPorEstadoYProfesional(int id, List<EstadoSolicitud> e) { return List.of(); }
        public List<TrabajoProfesionalDTO> listarTrabajosDeProfesionales(List<Integer> ids) {
            return trabajos.stream().filter(t -> ids.contains(t.idProfesional())).toList();
        }
        public List<HistorialViviendaDTO> historialPorVivienda(int id) { return List.of(); }
    }

    static class Presupuestos implements PresupuestoDAO {
        final Map<Integer, Presupuesto> filas = new HashMap<>();
        final Map<Integer, EstadoPresupuesto> estadosGuardados = new HashMap<>();
        int rechazarOtrosLlamadas;
        int caducadosAlMarcar;
        int vigentes;

        void poner(Presupuesto p) { filas.put(p.getIdPresupuesto(), p); }

        public Optional<Presupuesto> buscarPorId(int id) { return Optional.ofNullable(filas.get(id)); }
        public Optional<Presupuesto> buscarPorIdParaActualizar(int id, Connection c) { return buscarPorId(id); }
        public Optional<Presupuesto> buscarAceptadoPorSolicitud(int id) {
            return filas.values().stream()
                .filter(p -> p.getIdSolicitud() == id && p.getEstado() == EstadoPresupuesto.ACEPTADO).findFirst();
        }
        public Optional<Presupuesto> buscarAceptadoPorSolicitud(int id, Connection c) { return buscarAceptadoPorSolicitud(id); }
        public boolean actualizarEstado(int id, EstadoPresupuesto e) { estadosGuardados.put(id, e); return true; }
        public boolean actualizarEstado(int id, EstadoPresupuesto e, Connection c) { return actualizarEstado(id, e); }
        public int rechazarOtros(int idSolicitud, int idAceptado, Connection c) { rechazarOtrosLlamadas++; return 0; }
        public int marcarCaducados() { return caducadosAlMarcar; }
        public int contarVigentesPorSolicitud(int id, Connection c) { return vigentes; }
        public int insertar(Presupuesto p) { return insertar(p, null); }
        public int insertar(Presupuesto p, Connection c) {
            p.setIdPresupuesto(filas.size() + 1);
            poner(p);
            return p.getIdPresupuesto();
        }
        public List<Presupuesto> listarPorSolicitud(int id) {
            return filas.values().stream().filter(p -> p.getIdSolicitud() == id).toList();
        }
        public List<PresupuestoConProfesionalDTO> listarPorSolicitudConProfesional(int id) { return List.of(); }
        public boolean existeActivoDeProfesional(int idSolicitud, int idProfesional) { return false; }
        public boolean existeActivoDeProfesional(int idSolicitud, int idProfesional, Connection c) { return false; }
        public List<Presupuesto> listarPorProfesional(int id) { return List.of(); }
    }

    static class Citas implements CitaDAO {
        final List<Cita> filas = new ArrayList<>();
        final Map<Integer, EstadoCita> estadosGuardados = new HashMap<>();
        int fechaHoraActualizadas;

        // Misma condición que la consulta real: mismo profesional y día, no CANCELADA,
        // y solapa si inicio < hora_fin AND fin > hora_inicio.
        public boolean existeSolapamiento(int idPro, LocalDate f, LocalTime i, LocalTime fn, Connection c) {
            return existeSolapamientoExcluyendo(idPro, f, i, fn, -1, c);
        }
        public boolean existeSolapamientoExcluyendo(int idPro, LocalDate f, LocalTime i, LocalTime fn, int ex,
                                                    Connection c) {
            for (Cita cita : filas) {
                if (cita.getIdCita() != ex && cita.getIdProfesional() == idPro && f.equals(cita.getFechaIntervencion())
                    && cita.getEstado() != EstadoCita.CANCELADA
                    && i.isBefore(cita.getHoraFin()) && fn.isAfter(cita.getHoraInicio())) {
                    return true;
                }
            }
            return false;
        }
        public int guardarConTransaccion(Cita cita, Connection c) {
            cita.setIdCita(filas.size() + 1);
            filas.add(cita);
            return cita.getIdCita();
        }
        public Optional<Cita> buscarPorId(int id) { return filas.stream().filter(c -> c.getIdCita() == id).findFirst(); }
        public Optional<Cita> buscarPorPresupuesto(int id) {
            return filas.stream().filter(c -> c.getIdPresupuesto() == id).findFirst();
        }
        public Optional<Cita> buscarPorPresupuesto(int id, Connection c) { return buscarPorPresupuesto(id); }
        public List<Cita> listarPorProfesional(int id, LocalDate f) {
            return filas.stream().filter(c -> c.getIdProfesional() == id && f.equals(c.getFechaIntervencion())
                && c.getEstado() != EstadoCita.CANCELADA).toList();
        }
        public List<Cita> listarPorProfesionalEntre(int id, LocalDate d, LocalDate h) { return List.of(); }
        public List<Cita> listarPorCliente(int id) { return List.of(); }
        public boolean actualizarEstado(int id, EstadoCita e) { estadosGuardados.put(id, e); return true; }
        public boolean actualizarEstado(int id, EstadoCita e, Connection c) { return actualizarEstado(id, e); }
        public boolean actualizarFechaHora(int id, LocalDate f, LocalTime i, LocalTime fn, Connection c) {
            fechaHoraActualizadas++;
            return true;
        }
    }

    static class Pagos implements PagoDAO {
        final Map<Integer, Pago> porPresupuesto = new HashMap<>();
        final List<Pago> insertados = new ArrayList<>();
        final Map<Integer, EstadoPago> estadosGuardados = new HashMap<>();
        BigDecimal ultimoReembolso;
        int adelantosRegistrados;

        void poner(Pago p) { porPresupuesto.put(p.getIdPresupuesto(), p); }

        public int insertar(Pago p) { return insertar(p, null); }
        public int insertar(Pago p, Connection c) {
            insertados.add(p);
            p.setIdPago(insertados.size());
            poner(p);
            return p.getIdPago();
        }
        public boolean actualizarEstado(int id, EstadoPago e) { estadosGuardados.put(id, e); return true; }
        public boolean actualizarEstado(int id, EstadoPago e, Connection c) { return actualizarEstado(id, e); }
        public boolean reembolsar(int id, BigDecimal importe, Connection c) {
            estadosGuardados.put(id, EstadoPago.REEMBOLSADO);
            ultimoReembolso = importe;
            return true;
        }
        // Como la consulta real: solo guarda si el pago aún no tenía adelanto.
        public boolean registrarAdelanto(int id, BigDecimal importe, Connection c) {
            for (Pago p : porPresupuesto.values()) {
                if (p.getIdPago() == id && p.getFechaAdelanto() == null) {
                    adelantosRegistrados++;
                    p.setImporteAdelanto(importe);
                    p.setFechaAdelanto(LocalDateTime.now());
                    return true;
                }
            }
            return false;
        }
        public Optional<Pago> buscarPorPresupuesto(int id) { return Optional.ofNullable(porPresupuesto.get(id)); }
        public Optional<Pago> buscarPorPresupuesto(int id, Connection c) { return buscarPorPresupuesto(id); }
        public List<Pago> listarPorEstado(EstadoPago e) { return List.of(); }
    }

    static class Profesionales implements ProfesionalDAO {
        final Map<Integer, Profesional> filas = new HashMap<>();
        final List<Profesional> insertados = new ArrayList<>();
        // Lo que devuelve listarActivosAcreditadosEnCategoria, sea cual sea la categoría.
        final List<Profesional> acreditadosEnCategoria = new ArrayList<>();
        boolean acreditado = true;
        int cancelacionesSumadas;
        BigDecimal ultimaMedia;

        void poner(Profesional p) { filas.put(p.getIdUsuario(), p); }

        public Optional<Profesional> buscarPorId(int id) { return Optional.ofNullable(filas.get(id)); }
        public boolean estaAcreditadoEnCategoria(int idProfesional, int idCategoria) { return acreditado; }
        public void insertar(Profesional p) { insertados.add(p); }
        public void insertar(Profesional p, Connection c) { insertados.add(p); }
        public boolean actualizar(Profesional p) { return true; }
        public List<Profesional> listar(EstadoCuenta e) { return List.copyOf(filas.values()); }
        public List<Profesional> listarActivosAcreditadosEnCategoria(int idCategoria) {
            return List.copyOf(acreditadosEnCategoria);
        }
        public boolean actualizarEstadoCuenta(int id, EstadoCuenta e) { filas.get(id).setEstadoCuenta(e); return true; }
        public boolean actualizarEstadoCuenta(int id, EstadoCuenta e, Connection c) { return actualizarEstadoCuenta(id, e); }
        public int congelarSiActiva(int id, Connection c) { return 0; }
        public boolean decrementarCancelaciones(int id, Connection c) { cancelacionesSumadas--; return true; }
        public boolean incrementarCancelaciones(int id) { cancelacionesSumadas++; return true; }
        public boolean incrementarCancelaciones(int id, Connection c) { return incrementarCancelaciones(id); }
        public boolean reiniciarCancelaciones(int id) { cancelacionesSumadas = 0; return true; }
        public boolean reiniciarCancelaciones(int id, Connection c) { return reiniciarCancelaciones(id); }
        public boolean actualizarPuntuacionMedia(int id, BigDecimal p) { ultimaMedia = p; return true; }
        public boolean actualizarPuntuacionMedia(int id, BigDecimal p, Connection c) { return actualizarPuntuacionMedia(id, p); }
    }

    static class Clientes implements ClienteDAO {
        final List<Cliente> insertados = new ArrayList<>();
        final List<Cliente> actualizados = new ArrayList<>();
        final Map<Integer, Cliente> filas = new HashMap<>();
        RuntimeException fallarAlInsertar;

        public void insertar(Cliente c) { insertar(c, null); }
        public void insertar(Cliente c, Connection conn) {
            if (fallarAlInsertar != null) {
                throw fallarAlInsertar;
            }
            insertados.add(c);
        }
        public Optional<Cliente> buscarPorId(int id) { return Optional.ofNullable(filas.get(id)); }
        public boolean actualizar(Cliente c) { actualizados.add(c); return true; }
        public List<Cliente> listar() { return List.of(); }
    }

    static class Usuarios implements UsuarioDAO {
        final Map<String, Usuario> porEmail = new HashMap<>();
        final List<Usuario> insertados = new ArrayList<>();
        final List<String> emailsConsultados = new ArrayList<>();
        final Map<Integer, String> passwordsActualizadas = new HashMap<>();
        RuntimeException fallarAlInsertar;
        // Otra cuenta que entra justo antes del insert y hace saltar la clave única.
        Usuario cuentaSimultanea;
        // Fallo al volver a consultar el NIF después de ese insert.
        RuntimeException fallarAlRevisarNif;

        void poner(Usuario u) { porEmail.put(u.getEmail(), u); }

        public int insertar(Usuario u) { return insertar(u, null); }
        public int insertar(Usuario u, Connection c) {
            if (cuentaSimultanea != null) {
                poner(cuentaSimultanea);
                throw new DuplicateKeyException("Duplicate entry");
            }
            if (fallarAlInsertar != null) {
                throw fallarAlInsertar;
            }
            insertados.add(u);
            u.setIdUsuario(100 + insertados.size());
            return u.getIdUsuario();
        }
        public Optional<Usuario> buscarPorEmail(String email) {
            emailsConsultados.add(email);
            return Optional.ofNullable(porEmail.get(email));
        }
        public Optional<Usuario> buscarPorId(int id) {
            return porEmail.values().stream().filter(u -> u.getIdUsuario() == id).findFirst();
        }
        public boolean existeEmail(String email) {
            emailsConsultados.add(email);
            return porEmail.containsKey(email);
        }
        public boolean existeNif(String nif) {
            if (fallarAlRevisarNif != null && porEmail.containsValue(cuentaSimultanea)) {
                throw fallarAlRevisarNif;
            }
            return porEmail.values().stream().anyMatch(u -> nif.equals(u.getNif()));
        }
        public List<Usuario> listar() { return List.copyOf(porEmail.values()); }
        public List<Usuario> listarPorRol(RolUsuario rol) {
            return porEmail.values().stream().filter(u -> u.getRol() == rol).toList();
        }
        public boolean actualizarActivo(int id, boolean activo) { return true; }
        public boolean actualizarActivo(int id, boolean activo, Connection c) { return true; }
        public boolean actualizarPassword(int id, String hash) { passwordsActualizadas.put(id, hash); return true; }
        public boolean actualizarDatos(Usuario u) { return true; }
    }

    static class Tokens implements TokenRecuperacionDAO {
        final List<TokenRecuperacion> filas = new ArrayList<>();

        public int insertar(TokenRecuperacion t) {
            filas.add(t);
            t.setIdToken(filas.size());
            return t.getIdToken();
        }
        // Igual que la consulta real: sin usar y con fecha_expiracion posterior a NOW().
        public List<TokenRecuperacion> buscarVigentesPorUsuario(int idUsuario) {
            LocalDateTime ahora = LocalDateTime.now();
            return filas.stream().filter(t -> t.getIdUsuario() == idUsuario && !t.isUsado()
                && t.getFechaExpiracion().isAfter(ahora)).toList();
        }
        public boolean marcarUsado(int idToken) {
            filas.stream().filter(t -> t.getIdToken() == idToken).forEach(t -> t.setUsado(true));
            return true;
        }
    }

    static class Cancelaciones implements CancelacionDAO {
        final List<Cancelacion> insertadas = new ArrayList<>();

        public int insertar(Cancelacion c, Connection conn) {
            insertadas.add(c);
            c.setIdCancelacion(insertadas.size());
            return c.getIdCancelacion();
        }
        public int contarInjustificadasProfesionalDesde(int id, LocalDateTime desde) { return 0; }
        public int contarInjustificadasProfesionalDesde(int id, LocalDateTime desde, Connection c) { return 0; }
        public List<Cancelacion> listarPorSolicitud(int id) { return List.of(); }
        public Optional<Cancelacion> buscarPorId(int id) { return Optional.empty(); }
        public List<Cancelacion> listarPorProfesional(int id, int limite) { return List.of(); }
        public boolean actualizarJustificada(int id, boolean justificada, Connection c) { return true; }
    }

    static class Reprogramaciones implements ReprogramacionDAO {
        final List<Reprogramacion> insertadas = new ArrayList<>();

        public int insertar(Reprogramacion r, Connection conn) {
            insertadas.add(r);
            r.setIdReprogramacion(insertadas.size());
            return r.getIdReprogramacion();
        }
        public int contarPorCita(int idCita, Connection conn) {
            return (int) insertadas.stream().filter(r -> r.getIdCita() == idCita).count();
        }
        public List<Reprogramacion> listarJustificadasDeProfesional(int id, int limite) {
            return insertadas.stream().filter(r -> r.getIdUsuario() == id && r.isJustificada()).toList();
        }
    }

    static class Valoraciones implements ValoracionDAO {
        final List<Valoracion> filas = new ArrayList<>();

        public int insertar(Valoracion v) { return insertar(v, null); }
        public int insertar(Valoracion v, Connection c) {
            filas.add(v);
            v.setIdValoracion(filas.size());
            return v.getIdValoracion();
        }
        public List<Valoracion> ultimasDelProfesional(int id, int n) { return List.of(); }
        public List<Valoracion> listarPorProfesional(int id) { return List.of(); }
        public List<Valoracion> listarPorCliente(int id) { return List.of(); }
        public boolean existePorSolicitud(int id) { return filas.stream().anyMatch(v -> v.getIdSolicitud() == id); }
        public BigDecimal promedioDelProfesional(int id) {
            List<Valoracion> suyas = filas.stream().filter(v -> v.getIdProfesional() == id).toList();
            if (suyas.isEmpty()) {
                return BigDecimal.ZERO;
            }
            int suma = suyas.stream().mapToInt(Valoracion::getPuntuacion).sum();
            return BigDecimal.valueOf(suma).divide(BigDecimal.valueOf(suyas.size()), 2, RoundingMode.HALF_UP);
        }
        public BigDecimal promedioDelProfesional(int id, Connection c) { return promedioDelProfesional(id); }
    }

    static class Notificaciones implements NotificacionDAO {
        final List<Notificacion> enviadas = new ArrayList<>();
        // Las que se guardaron sin la conexión de una transacción, que sobreviven a un rollback.
        final List<Notificacion> fueraDeTransaccion = new ArrayList<>();

        public int insertar(Notificacion n) { fueraDeTransaccion.add(n); enviadas.add(n); return enviadas.size(); }
        public int insertar(Notificacion n, Connection c) { enviadas.add(n); return enviadas.size(); }
        public List<Notificacion> listarPorUsuario(int id) { return List.of(); }
        public int contarNoLeidas(int id) { return 0; }
        public boolean marcarLeida(int id) { return true; }
        public int marcarTodasLeidas(int id) { return 0; }
    }

    static class AuditoriasAdmin implements AuditoriaAdminDAO {
        final List<AuditoriaAdmin> insertadas = new ArrayList<>();

        public int insertar(AuditoriaAdmin a) { insertadas.add(a); return insertadas.size(); }
        public int insertar(AuditoriaAdmin a, Connection c) { return insertar(a); }
        public List<AuditoriaAdmin> listar(int limite) { return insertadas; }
        public Optional<LocalDateTime> ultimaFechaAccion(int id, String accion) { return Optional.empty(); }
    }

    static class Contactos implements ContactoObraDAO {
        final List<ContactoObraDTO> filas = new ArrayList<>();
        int consultasPorCitas;

        public Optional<ContactoObraDTO> buscarPorSolicitud(int id) {
            return filas.stream().filter(c -> c.idSolicitud() == id).findFirst();
        }
        public List<ContactoObraDTO> listarPorCitas(List<Integer> ids) {
            consultasPorCitas++;
            return filas.stream().filter(c -> c.idCita() != null && ids.contains(c.idCita())).toList();
        }
    }

    static class Adjuntos implements AdjuntoDAO {
        final List<AdjuntoSolicitud> filas = new ArrayList<>();

        public int insertar(AdjuntoSolicitud a) { filas.add(a); return filas.size(); }
        public int insertar(AdjuntoSolicitud a, Connection c) { return insertar(a); }
        public List<AdjuntoSolicitud> listarPorSolicitud(int id) {
            return filas.stream().filter(a -> a.getIdSolicitud() == id).toList();
        }
    }

    static class Categorias implements CategoriaDAO {
        final Map<Integer, CategoriaServicio> filas = new HashMap<>();

        void poner(CategoriaServicio c) { filas.put(c.getIdCategoria(), c); }

        public int insertar(CategoriaServicio c) { poner(c); return c.getIdCategoria(); }
        public boolean actualizar(CategoriaServicio c) { poner(c); return true; }
        public boolean eliminarSinAcreditaciones(int id) { return filas.remove(id) != null; }
        public Optional<CategoriaServicio> buscarPorId(int id) { return Optional.ofNullable(filas.get(id)); }
        public Optional<CategoriaServicio> buscarPorNombre(String nombre) { return Optional.empty(); }
        public List<CategoriaServicio> listar() { return List.copyOf(filas.values()); }
    }

    static class Viviendas implements ViviendaDAO {
        final Map<Integer, Vivienda> filas = new HashMap<>();

        void poner(Vivienda v) { filas.put(v.getIdVivienda(), v); }

        public int insertar(Vivienda v) { poner(v); return v.getIdVivienda(); }
        public boolean actualizar(Vivienda v) { poner(v); return true; }
        public boolean eliminar(int id) { return filas.remove(id) != null; }
        public Optional<Vivienda> buscarPorId(int id) { return Optional.ofNullable(filas.get(id)); }
        public List<Vivienda> listarPorCliente(int id) {
            return filas.values().stream().filter(v -> v.getIdCliente() == id).toList();
        }
    }

    // PenalizacionService sin DAOs: solo cuenta cuántas veces se le pide evaluar RN-04.
    static class PenalizacionEspia extends PenalizacionService {
        final List<Integer> evaluados = new ArrayList<>();

        PenalizacionEspia() {
            super(null, null, null, null, null, null, null, null, null);
        }

        @Override
        boolean evaluarPenalizacionAutomatica(int idProfesional) {
            evaluados.add(idProfesional);
            return false;
        }
    }
}
