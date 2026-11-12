package com.localrepair.views.cliente;

import com.localrepair.controllers.ClienteController;
import com.localrepair.controllers.Resultado;
import com.localrepair.dto.PresupuestoConProfesionalDTO;
import com.localrepair.enums.EstadoSolicitud;
import com.localrepair.models.Cita;
import com.localrepair.models.SolicitudAveria;
import com.localrepair.models.Valoracion;
import com.localrepair.models.Vivienda;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/** Datos que comparten el dashboard y la lista de solicitudes. Se piden solo a traves del controlador. */
record DatosCliente(List<SolicitudAveria> solicitudes, Map<Integer, Vivienda> viviendas,
                    Map<Integer, List<PresupuestoConProfesionalDTO>> presupuestos, Set<Integer> valoradas,
                    List<Cita> citas) {

    /** Se ejecuta fuera del hilo de eventos (dentro de TareaAsync). */
    static Resultado<DatosCliente> cargar(ClienteController ctrl) {
        var rSol = ctrl.misSolicitudes();
        if (rSol.esFallo()) {
            return Resultado.error(rSol.mensaje());
        }
        var rViv = ctrl.listarViviendas();
        if (rViv.esFallo()) {
            return Resultado.error(rViv.mensaje());
        }
        var rCitas = ctrl.misCitas();
        if (rCitas.esFallo()) {
            return Resultado.error(rCitas.mensaje());
        }
        var rVal = ctrl.misValoraciones();
        if (rVal.esFallo()) {
            return Resultado.error(rVal.mensaje());
        }
        Map<Integer, Vivienda> viviendas = new HashMap<>();
        for (Vivienda v : rViv.valor()) {
            viviendas.put(v.getIdVivienda(), v);
        }
        Set<Integer> valoradas = new HashSet<>();
        for (Valoracion v : rVal.valor()) {
            valoradas.add(v.getIdSolicitud());
        }
        Map<Integer, List<PresupuestoConProfesionalDTO>> presupuestos = new HashMap<>();
        for (SolicitudAveria s : rSol.valor()) {
            if (s.getEstado() == EstadoSolicitud.CANCELADO_CLIENTE) {
                continue;
            }
            var rPre = ctrl.compararPresupuestos(s.getIdSolicitud());
            presupuestos.put(s.getIdSolicitud(), rPre.ok() ? rPre.valor() : List.of());
        }
        return Resultado.ok(new DatosCliente(new ArrayList<>(rSol.valor()), viviendas, presupuestos, valoradas,
            rCitas.valor()));
    }

    String nombreVivienda(int idVivienda) {
        Vivienda v = viviendas.get(idVivienda);
        return v == null ? "-" : v.getAlias();
    }

    int numeroPresupuestos(int idSolicitud) {
        return presupuestos.getOrDefault(idSolicitud, List.of()).size();
    }
}
