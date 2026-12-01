package com.localrepair.repository;

import com.localrepair.models.Cita;
import com.localrepair.models.Pago;
import com.localrepair.models.Presupuesto;
import com.localrepair.models.SolicitudAveria;
import java.util.List;

// Solo para los datos de demostración: guarda trabajos ya terminados con sus fechas pasadas.
// Los DAOs normales usan la fecha de hoy, por eso hace falta este.
public interface HistoricoDemoDAO {

    // Las cuatro filas de un trabajo terminado, con las fechas y estados que se quieren guardar.
    record TrabajoTerminado(SolicitudAveria solicitud, Presupuesto presupuesto, Cita cita, Pago pago) {
    }

    // Guarda todos los trabajos en una sola transacción. O se guardan todos o ninguno.
    // Rellena los id de los objetos.
    void insertarTrabajosTerminados(List<TrabajoTerminado> trabajos);
}
