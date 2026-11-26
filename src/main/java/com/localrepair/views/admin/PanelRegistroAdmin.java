package com.localrepair.views.admin;

import com.localrepair.models.AuditoriaAdmin;
import com.localrepair.views.ContextoApp;
import com.localrepair.views.components.Dialogos;
import com.localrepair.views.components.Etiqueta;
import com.localrepair.views.components.TablaFiltrable;
import com.localrepair.views.components.TareaAsync;
import java.awt.BorderLayout;
import java.util.ArrayList;
import java.util.List;
import javax.swing.BorderFactory;
import javax.swing.JPanel;

/** Pestana "Registro de acciones" de V-13: auditoria de las decisiones administrativas. */
class PanelRegistroAdmin extends JPanel {
    private static final int LIMITE = 200;

    private final ContextoApp contexto;
    private final TablaFiltrable tabla = new TablaFiltrable("Fecha", "Acción", "Admin", "Usuario afectado", "Motivo");
    private final Etiqueta aviso = Etiqueta.tenue("Cargando registro...");

    PanelRegistroAdmin(ContextoApp contexto) {
        super(new BorderLayout(0, 10));
        this.contexto = contexto;
        setOpaque(false);
        setBorder(BorderFactory.createEmptyBorder(12, 0, 0, 0));
        tabla.setPlaceholderFiltro("Filtrar por acción, usuario o motivo...");
        tabla.setAnchoColumna(0, 130);
        tabla.setAnchoColumna(1, 180);
        tabla.setAnchoColumna(4, 320);
        add(aviso, BorderLayout.NORTH);
        add(tabla, BorderLayout.CENTER);
    }

    private static String conMayuscula(String texto) {
        return texto.isEmpty() ? texto : Character.toUpperCase(texto.charAt(0)) + texto.substring(1);
    }

    void cargar() {
        TareaAsync.ejecutar(this, "Cargando registro de acciones...",
            () -> contexto.admin().listarAuditoriaAdmin(LIMITE), r -> {
                if (!r.ok()) {
                    Dialogos.error(this, r.mensaje());
                    return;
                }
                List<Object[]> filas = new ArrayList<>();
                for (AuditoriaAdmin a : r.valor()) {
                    filas.add(new Object[] {CeldasAdmin.fecha(a.getFechaRegistro()),
                        a.getAccion() == null ? "-" : conMayuscula(ExpedienteCuenta.nombreAccion(a.getAccion())),
                        a.getIdAdmin() == null ? "Sistema" : "#" + a.getIdAdmin(),
                        a.getIdUsuarioAfectado() == null ? "-" : "#" + a.getIdUsuarioAfectado(),
                        a.getMotivo() == null ? "" : a.getMotivo()});
                }
                tabla.setFilas(filas);
                aviso.setText(filas.isEmpty() ? "Aún no hay acciones registradas."
                    : "Últimas " + filas.size() + " acciones administrativas.");
            });
    }
}
