package com.localrepair.services;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import com.localrepair.dto.TriajeResultadoDTO;
import com.localrepair.enums.NivelUrgencia;
import com.localrepair.enums.RolUsuario;
import com.localrepair.enums.TipoOperacionIA;
import com.localrepair.exceptions.AIServiceUnavailableException;
import com.localrepair.exceptions.AccessDeniedException;
import com.localrepair.exceptions.ValidationException;
import com.localrepair.models.AuditoriaIA;
import com.localrepair.models.Usuario;
import com.localrepair.security.SessionManager;
import com.localrepair.services.ai.AsistenteIA;
import java.util.List;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

// RF-19, RF-21, RF-22, RF-27, RNF-02 y RNF-14. El asistente de IA es una dependencia externa: se simula para
// provocar que no responda o devuelva un resultado vacío, cosa que el modo mock de la app no hace.
@ExtendWith(MockitoExtension.class)
class AsistenteServiceMockitoTest {

    private static final int ID_USUARIO = 3;

    @Mock
    private AsistenteIA asistente;
    @Mock
    private AuditoriaIAService auditoria;

    private AsistenteService service;

    @BeforeEach
    void preparar() {
        service = new AsistenteService(asistente, auditoria);
    }

    @AfterEach
    void limpiar() {
        SessionManager.getInstance().cerrarSesion();
    }

    @Test
    void siLaIANoEstaDisponibleNoSeGuardaNadaEnLaAuditoria() {
        sesion(RolUsuario.PROFESIONAL);
        when(asistente.consultarServiBot("¿Qué sección lleva un circuito de cocina?"))
            .thenThrow(new AIServiceUnavailableException("sin servicio"));

        assertThrows(AIServiceUnavailableException.class,
            () -> service.consultarServiBot("¿Qué sección lleva un circuito de cocina?"));

        verifyNoInteractions(auditoria);
    }

    @Test
    void siFallaLaAuditoriaElUsuarioSigueRecibiendoLaRespuestaDeLaIA() {
        sesion(RolUsuario.PROFESIONAL);
        when(asistente.redactarPresupuesto("cambiar grifo, 2 h")).thenReturn("Presupuesto formal");
        doThrow(new RuntimeException("base caída")).when(auditoria).guardar(any());

        assertEquals("Presupuesto formal", service.redactarPresupuesto("cambiar grifo, 2 h"));
    }

    @Test
    void laAuditoriaNoGuardaElTextoDelUsuarioSoloUnResumen() {
        sesion(RolUsuario.PROFESIONAL);
        String notas = "Llamar a Marta Pérez, 600112233, calle Real 14";
        when(asistente.redactarPresupuesto(notas)).thenReturn("Texto formal");

        service.redactarPresupuesto(notas);

        ArgumentCaptor<AuditoriaIA> captura = ArgumentCaptor.forClass(AuditoriaIA.class);
        verify(auditoria).guardar(captura.capture());
        AuditoriaIA guardada = captura.getValue();
        assertEquals(TipoOperacionIA.REDACCION_PRESUPUESTO, guardada.getTipoOperacion());
        assertEquals(ID_USUARIO, guardada.getIdUsuario());
        assertFalse(guardada.getPromptAnonimizado().contains("Marta"));
        assertFalse(guardada.getPromptAnonimizado().contains("600112233"));
        assertTrue(guardada.getPromptAnonimizado().contains(notas.length() + " caracteres"));
    }

    @Test
    void unTriajeSinResultadoSeAuditaComoSinResultadoYNoRompe() {
        sesion(RolUsuario.CLIENTE);
        when(asistente.triarAveria("hace un ruido raro")).thenReturn(null);

        assertEquals(null, service.triarAveria("hace un ruido raro"));

        ArgumentCaptor<AuditoriaIA> captura = ArgumentCaptor.forClass(AuditoriaIA.class);
        verify(auditoria).guardar(captura.capture());
        assertEquals("sin resultado", captura.getValue().getRespuestaIa());
    }

    @Test
    void laRespuestaMuyLargaSeRecortaAntesDeGuardarla() {
        sesion(RolUsuario.PROFESIONAL);
        when(asistente.consultarServiBot("duda")).thenReturn("x".repeat(9000));

        service.consultarServiBot("duda");

        ArgumentCaptor<AuditoriaIA> captura = ArgumentCaptor.forClass(AuditoriaIA.class);
        verify(auditoria).guardar(captura.capture());
        assertEquals(4000, captura.getValue().getRespuestaIa().length());
    }

    @Test
    void unTriajeNormalGuardaCategoriaUrgenciaYRepuestos() {
        sesion(RolUsuario.CLIENTE);
        when(asistente.triarAveria("fuga de agua")).thenReturn(
            new TriajeResultadoDTO("Fontanería", NivelUrgencia.EMERGENCIA, List.of("Latiguillo"), true));

        TriajeResultadoDTO r = service.triarAveria("fuga de agua");

        assertEquals("Fontanería", r.categoria());
        ArgumentCaptor<AuditoriaIA> captura = ArgumentCaptor.forClass(AuditoriaIA.class);
        verify(auditoria).guardar(captura.capture());
        assertTrue(captura.getValue().getRespuestaIa().contains("EMERGENCIA"));
    }

    @Test
    void unClienteNoPuedeUsarServiBotNiLaIAHaceNada() {
        sesion(RolUsuario.CLIENTE);

        assertThrows(AccessDeniedException.class, () -> service.consultarServiBot("hola"));

        verifyNoInteractions(asistente, auditoria);
    }

    @Test
    void unaPreguntaMasLargaQueElLimiteSeRechazaSinLlamarALaIA() {
        sesion(RolUsuario.PROFESIONAL);

        assertThrows(ValidationException.class, () -> service.consultarServiBot("a".repeat(1001)));

        verify(asistente, never()).consultarServiBot(any());
    }

    private static void sesion(RolUsuario rol) {
        Usuario u = new Usuario();
        u.setIdUsuario(ID_USUARIO);
        u.setRol(rol);
        u.setActivo(true);
        SessionManager.getInstance().iniciarSesion(u);
    }
}
