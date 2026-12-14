package com.localrepair.services;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.localrepair.dto.TriajeResultadoDTO;
import com.localrepair.enums.NivelUrgencia;
import com.localrepair.enums.RolUsuario;
import com.localrepair.enums.TipoOperacionIA;
import com.localrepair.exceptions.AccessDeniedException;
import com.localrepair.models.AuditoriaIA;
import com.localrepair.models.Usuario;
import com.localrepair.repository.AuditoriaIADAO;
import com.localrepair.security.SessionManager;
import com.localrepair.services.ai.AsistenteIA;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

// RF-27: la tasa de aceptación de la IA tiene que reflejar lo que decide el usuario.
// Antes de este arreglo nadie llamaba a actualizarAceptado y la tasa salía siempre al 100 %.
// Aquí el DAO es un falso con estado y no un mock, para comprobar el resultado final y no las llamadas.
class AceptacionIATest {

    private final DaoEnMemoria dao = new DaoEnMemoria();
    private final AsistenteIA ia = new AsistenteIA() {
        public TriajeResultadoDTO triarAveria(String d) {
            return new TriajeResultadoDTO("Fontanería", NivelUrgencia.NORMAL, List.of("Junta"), true);
        }

        public String redactarPresupuesto(String n) {
            return "Texto formal";
        }

        public String consultarServiBot(String p) {
            return "Respuesta";
        }
    };
    private final AsistenteService service = new AsistenteService(ia, new AuditoriaIAService(dao));

    @AfterEach
    void limpiar() {
        SessionManager.getInstance().cerrarSesion();
    }

    @Test
    void unaSugerenciaSinDecisionNoCuentaComoAceptada() {
        sesion(1, RolUsuario.CLIENTE);

        service.triarAveria("grifo que gotea");

        assertFalse(dao.filas.get(0).isAceptadoPorUsuario());
        assertEquals(0.0, dao.tasaAceptacion());
    }

    @Test
    void laTasaSigueLasDecisionesDelUsuario() {
        sesion(1, RolUsuario.CLIENTE);
        service.triarAveria("grifo que gotea");
        service.registrarDecision(TipoOperacionIA.TRIAJE, true);
        service.triarAveria("enchufe sin luz");
        service.registrarDecision(TipoOperacionIA.TRIAJE, false);

        assertEquals(50.0, dao.tasaAceptacion());
    }

    @Test
    void laDecisionAfectaSoloALaUltimaInteraccionDeEseTipoYDeEseUsuario() {
        sesion(1, RolUsuario.CLIENTE);
        service.triarAveria("primera");
        service.triarAveria("segunda");
        sesion(2, RolUsuario.CLIENTE);
        service.triarAveria("de otro usuario");
        sesion(1, RolUsuario.CLIENTE);

        service.registrarDecision(TipoOperacionIA.TRIAJE, true);

        assertFalse(dao.filas.get(0).isAceptadoPorUsuario());
        assertTrue(dao.filas.get(1).isAceptadoPorUsuario());
        assertFalse(dao.filas.get(2).isAceptadoPorUsuario());
    }

    @Test
    void sinInteraccionPreviaLaDecisionNoHaceNadaNiFalla() {
        sesion(1, RolUsuario.CLIENTE);

        service.registrarDecision(TipoOperacionIA.TRIAJE, true);

        assertTrue(dao.filas.isEmpty());
    }

    @Test
    void cadaRolSoloDecideSobreSuPropiaOperacion() {
        sesion(1, RolUsuario.CLIENTE);
        assertThrows(AccessDeniedException.class,
            () -> service.registrarDecision(TipoOperacionIA.REDACCION_PRESUPUESTO, true));

        sesion(3, RolUsuario.PROFESIONAL);
        assertThrows(AccessDeniedException.class, () -> service.registrarDecision(TipoOperacionIA.TRIAJE, true));
        service.redactarPresupuesto("cambiar grifo");
        service.registrarDecision(TipoOperacionIA.REDACCION_PRESUPUESTO, true);
        assertEquals(100.0, dao.tasaAceptacion());
    }

    private static void sesion(int id, RolUsuario rol) {
        Usuario u = new Usuario();
        u.setIdUsuario(id);
        u.setRol(rol);
        u.setActivo(true);
        SessionManager.getInstance().iniciarSesion(u);
    }

    private static class DaoEnMemoria implements AuditoriaIADAO {
        final List<AuditoriaIA> filas = new ArrayList<>();

        public int insertar(AuditoriaIA a) {
            a.setIdAuditoria(filas.size() + 1);
            filas.add(a);
            return a.getIdAuditoria();
        }

        public List<AuditoriaIA> listar(int limite) {
            return filas;
        }

        public double tasaAceptacion() {
            if (filas.isEmpty()) {
                return 0;
            }
            return 100.0 * filas.stream().filter(AuditoriaIA::isAceptadoPorUsuario).count() / filas.size();
        }

        public boolean actualizarAceptado(int id, boolean aceptado) {
            filas.get(id - 1).setAceptadoPorUsuario(aceptado);
            return true;
        }

        public boolean marcarUltima(int idUsuario, TipoOperacionIA tipo, boolean aceptado) {
            for (int i = filas.size() - 1; i >= 0; i--) {
                AuditoriaIA a = filas.get(i);
                if (a.getIdUsuario() == idUsuario && a.getTipoOperacion() == tipo) {
                    a.setAceptadoPorUsuario(aceptado);
                    return true;
                }
            }
            return false;
        }
    }
}
