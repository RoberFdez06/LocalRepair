package com.localrepair.views.admin;

import com.localrepair.views.components.Scroll;
import com.localrepair.views.components.TextosEnum;
import com.localrepair.controllers.Resultado;
import com.localrepair.enums.EstadoCuenta;
import com.localrepair.models.AuditoriaAdmin;
import com.localrepair.models.Cancelacion;
import com.localrepair.models.Reprogramacion;
import com.localrepair.models.Profesional;
import com.localrepair.models.Usuario;
import com.localrepair.models.Valoracion;
import com.localrepair.views.ContextoApp;
import com.localrepair.views.components.Dialogos;
import com.localrepair.views.components.Etiqueta;
import com.localrepair.views.components.InsigniaEstado;
import com.localrepair.views.components.Tarjeta;
import com.localrepair.views.components.TareaAsync;
import com.localrepair.views.components.Tema;
import java.awt.BorderLayout;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.GridLayout;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.function.BiFunction;
import javax.swing.Box;
import javax.swing.BorderFactory;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JComponent;
import javax.swing.JPanel;
import javax.swing.JScrollPane;

/** Panel derecho de V-13: expediente de una cuenta, historial y acciones disciplinarias (RN-04). */
class ExpedienteCuenta extends Tarjeta {
    private static final int MAX_HISTORIAL = 20;

    private final ContextoApp contexto;
    private final Runnable alCambiar;
    private final JPanel contenido = new ContenidoAncho();
    private int ticket;

    ExpedienteCuenta(ContextoApp contexto, Runnable alCambiar) {
        super(new BorderLayout());
        this.contexto = contexto;
        this.alCambiar = alCambiar;
        contenido.setOpaque(false);
        contenido.setLayout(new BoxLayout(contenido, BoxLayout.Y_AXIS));
        JScrollPane scroll = new JScrollPane(contenido, JScrollPane.VERTICAL_SCROLLBAR_AS_NEEDED,
            JScrollPane.HORIZONTAL_SCROLLBAR_NEVER);
        Scroll.configurar(scroll);
        scroll.setBorder(null);
        scroll.setOpaque(false);
        scroll.getViewport().setOpaque(false);
        add(scroll, BorderLayout.CENTER);
        setPreferredSize(new Dimension(400, 400));
        mostrar(null, List.of());
    }

    /** Muestra el expediente de un usuario (null = nada seleccionado). */
    void mostrar(Usuario usuario, List<AuditoriaAdmin> acciones) {
        ticket++;
        contenido.removeAll();
        if (usuario == null) {
            contenido.add(izq(Etiqueta.tenue("Selecciona una cuenta para ver su expediente.")));
        } else {
            Profesional pro = usuario instanceof Profesional p ? p : null;
            construirCabecera(usuario, pro);
            if (pro != null) {
                construirDisparador(pro, acciones);
                construirHistorial(pro);
                construirResolucion(pro);
            }
            construirAcceso(usuario);
        }
        contenido.revalidate();
        contenido.repaint();
    }

    private void construirCabecera(Usuario u, Profesional pro) {
        JPanel fila = new JPanel(new BorderLayout());
        fila.setOpaque(false);
        fila.add(Etiqueta.codigo("Expediente #" + u.getIdUsuario()), BorderLayout.WEST);
        JComponent insignia;
        if (!u.isActivo()) {
            insignia = new CeldasAdmin.PastillaTexto("Suspendido", Tema::rojoUrgencia);
        } else if (pro != null) {
            insignia = new CeldasAdmin.PastillaTexto(TextosEnum.cuenta(pro.getEstadoCuenta()),
                InsigniaEstado.color(pro.getEstadoCuenta()));
        } else {
            insignia = new CeldasAdmin.PastillaTexto("Activo", Tema::verde);
        }
        JPanel der = new JPanel(new FlowLayout(FlowLayout.RIGHT, 0, 0));
        der.setOpaque(false);
        der.add(insignia);
        fila.add(der, BorderLayout.EAST);
        contenido.add(ancho(fila));
        contenido.add(Box.createVerticalStrut(6));
        contenido.add(izq(Etiqueta.titulo((u.getNombre() + " " + u.getApellidos()).trim())));
        contenido.add(izq(Etiqueta.codigo(TextosEnum.rol(u.getRol()) + " · " + u.getEmail())));
        contenido.add(Box.createVerticalStrut(10));
    }

    private void construirDisparador(Profesional pro, List<AuditoriaAdmin> acciones) {
        AuditoriaAdmin ultima = acciones.stream()
            .filter(a -> a.getIdUsuarioAfectado() != null && a.getIdUsuarioAfectado() == pro.getIdUsuario())
            .max(Comparator.comparing(AuditoriaAdmin::getFechaRegistro,
                Comparator.nullsFirst(Comparator.naturalOrder())))
            .orElse(null);
        if (ultima == null && pro.getEstadoCuenta() == EstadoCuenta.ACTIVO) {
            contenido.add(izq(Etiqueta.tenue("Sin incidencias: la cuenta no cumple ningún criterio de congelación automática.")));
            contenido.add(Box.createVerticalStrut(10));
            return;
        }
        String texto;
        if (ultima == null) {
            texto = "Motivo: sin expediente registrado.";
        } else {
            texto = "Motivo: " + nombreAccion(ultima.getAccion())
                + (ultima.getMotivo() == null || ultima.getMotivo().isBlank() ? "" : " · " + ultima.getMotivo());
        }
        Etiqueta lbl = new Etiqueta("<html><div style='width:280px'>" + escapar(texto) + "</div></html>",
            Etiqueta.Estilo.NORMAL);
        contenido.add(ancho(CeldasAdmin.caja(Tema::naranja, lbl)));
        contenido.add(Box.createVerticalStrut(4));
        contenido.add(izq(new Etiqueta("<html><div style=\"width:280px\">Criterios: 3 valoraciones seguidas "
            + "&lt; 2,0 o 2 cancelaciones injustificadas en 7 días</div></html>", Etiqueta.Estilo.PEQUENA)));
        contenido.add(Box.createVerticalStrut(10));
    }

    private void construirHistorial(Profesional pro) {
        contenido.add(izq(Etiqueta.seccion("HISTORIAL DE VALORACIONES, CANCELACIONES Y CAMBIOS URGENTES")));
        contenido.add(Box.createVerticalStrut(6));
        JPanel zona = new JPanel() {
            @Override
            public Dimension getMaximumSize() {
                return new Dimension(Integer.MAX_VALUE, getPreferredSize().height);
            }
        };
        zona.setOpaque(false);
        zona.setAlignmentX(Component.LEFT_ALIGNMENT);
        zona.setLayout(new BoxLayout(zona, BoxLayout.Y_AXIS));
        zona.add(izq(Etiqueta.tenue("Cargando historial...")));
        contenido.add(zona);
        contenido.add(Box.createVerticalStrut(10));

        int mio = ticket;
        int id = pro.getIdUsuario();
        TareaAsync.ejecutarSilencioso(() -> contexto.admin().valoracionesDeProfesional(id), rv ->
            TareaAsync.ejecutarSilencioso(() -> contexto.admin().listarCancelacionesDeProfesional(id), rc ->
                TareaAsync.ejecutarSilencioso(() -> contexto.admin().listarReprogramacionesJustificadas(id), rr -> {
                    if (mio != ticket) {
                        return;
                    }
                    zona.removeAll();
                    if (!rv.ok() || !rc.ok()) {
                        zona.add(izq(Etiqueta.tenue(!rv.ok() ? rv.mensaje() : rc.mensaje())));
                    } else {
                        // Si fallan las reprogramaciones se enseña el resto igual.
                        rellenarHistorial(zona, rv.valor(), rc.valor(), rr.ok() ? rr.valor() : List.of());
                    }
                    zona.revalidate();
                    zona.repaint();
                })));
    }

    /** Panel que se ajusta al ancho del visor para que el contenido nunca desborde en horizontal. */
    private static final class ContenidoAncho extends JPanel implements javax.swing.Scrollable {
        @Override
        public Dimension getPreferredScrollableViewportSize() {
            return getPreferredSize();
        }

        @Override
        public int getScrollableUnitIncrement(java.awt.Rectangle r, int o, int d) {
            return 16;
        }

        @Override
        public int getScrollableBlockIncrement(java.awt.Rectangle r, int o, int d) {
            return 64;
        }

        @Override
        public boolean getScrollableTracksViewportWidth() {
            return true;
        }

        @Override
        public boolean getScrollableTracksViewportHeight() {
            return false;
        }
    }

    private record Entrada(LocalDateTime fecha, JComponent componente) {
    }

    private void rellenarHistorial(JPanel zona, List<Valoracion> valoraciones, List<Cancelacion> cancelaciones,
                                   List<Reprogramacion> reprogramaciones) {
        List<Entrada> entradas = new ArrayList<>();
        for (Valoracion v : valoraciones) {
            entradas.add(new Entrada(v.getFechaValoracion(), filaValoracion(v)));
        }
        for (Cancelacion c : cancelaciones) {
            entradas.add(new Entrada(c.getFechaCancelacion(), filaCancelacion(c)));
        }
        for (Reprogramacion r : reprogramaciones) {
            entradas.add(new Entrada(r.getFechaReprogramacion(), filaReprogramacion(r)));
        }
        entradas.sort(Comparator.comparing(Entrada::fecha, Comparator.nullsFirst(Comparator.naturalOrder()))
            .reversed());
        if (entradas.isEmpty()) {
            zona.add(izq(Etiqueta.tenue("Sin valoraciones ni cancelaciones.")));
            return;
        }
        int n = 0;
        for (Entrada e : entradas) {
            if (n++ == MAX_HISTORIAL) {
                zona.add(izq(Etiqueta.codigo("Se muestran las " + MAX_HISTORIAL + " más recientes.")));
                break;
            }
            zona.add(e.componente());
            zona.add(Box.createVerticalStrut(6));
        }
    }

    private JComponent filaValoracion(Valoracion v) {
        boolean baja = v.getPuntuacion() < 2;
        String comentario = v.getComentario() == null || v.getComentario().isBlank() ? "" : " · «"
            + recortar(v.getComentario()) + "»";
        return filaHistorial(v.getFechaValoracion(), "Valoración", baja ? Tema.rojoUrgencia() : Tema.verde(),
            v.getPuntuacion() + " de 5 estrellas" + (baja ? " (baja)" : "") + comentario, null);
    }

    private JComponent filaCancelacion(Cancelacion c) {
        String estado = c.isJustificada() ? "justificada" : "injustificada";
        String antelacion = c.getHorasAntelacion() == null ? ""
            : " con " + c.getHorasAntelacion().stripTrailingZeros().toPlainString() + " h de antelación";
        String motivo = c.getMotivo() == null || c.getMotivo().isBlank() ? "" : " · " + recortar(c.getMotivo());
        String texto = "Cancelada" + antelacion + " (solicitud #" + c.getIdSolicitud() + ") · " + estado + motivo;
        JButton marcar = new JButton(c.isJustificada() ? "Marcar injustificada" : "Marcar justificada");
        marcar.putClientProperty("JButton.buttonType", "roundRect");
        marcar.getAccessibleContext().setAccessibleName(marcar.getText() + " la cancelación " + c.getIdCancelacion());
        marcar.addActionListener(e -> revisar(c));
        return filaHistorial(c.getFechaCancelacion(), "Cancelación",
            c.isJustificada() ? Tema.naranja() : Tema.rojoUrgencia(), texto, marcar);
    }

    // Cambio de fecha con menos de 24 h por causa justificada. No cuenta para RN-04: solo se enseña.
    private JComponent filaReprogramacion(Reprogramacion r) {
        String antelacion = r.getHorasAntelacion() == null ? ""
            : " con " + r.getHorasAntelacion().stripTrailingZeros().toPlainString() + " h de antelación";
        String motivo = r.getMotivo() == null || r.getMotivo().isBlank() ? "" : " · " + recortar(r.getMotivo());
        String texto = "Cita movida" + antelacion + " (solicitud #" + r.getIdSolicitud() + ") · causa justificada"
            + motivo;
        return filaHistorial(r.getFechaReprogramacion(), "Cambio de fecha", Tema.naranja(), texto, null);
    }

    private JComponent filaHistorial(LocalDateTime fecha, String tipo, java.awt.Color colorTipo, String texto,
                                     JButton boton) {
        JPanel fila = new JPanel();
        fila.setOpaque(false);
        fila.setLayout(new BoxLayout(fila, BoxLayout.Y_AXIS));
        String hex = String.format("#%06X", colorTipo.getRGB() & 0xFFFFFF);
        String f = fecha == null ? "--/--" : fecha.format(CeldasAdmin.FECHA_CORTA);
        Etiqueta lbl = new Etiqueta("<html><div style='width:280px'><b>" + f + "</b> &nbsp;<b><font color='" + hex
            + "'>" + tipo + "</font></b> · " + escapar(texto) + "</div></html>", Etiqueta.Estilo.NORMAL);
        fila.add(izq(lbl));
        if (boton != null) {
            fila.add(Box.createVerticalStrut(3));
            fila.add(izq(boton));
        }
        return fila;
    }

    private void construirResolucion(Profesional pro) {
        contenido.add(izq(Etiqueta.seccion("RESOLUCIÓN DEL EXPEDIENTE")));
        contenido.add(Box.createVerticalStrut(6));
        JPanel botones = new JPanel(new GridLayout(1, 3, 8, 0));
        botones.setOpaque(false);
        EstadoCuenta estado = pro.getEstadoCuenta();
        JButton reactivar = new JButton("Reactivar");
        JButton congelar = new JButton("Congelar");
        JButton bloquear = new JButton("Bloquear");
        reactivar.setEnabled(estado != EstadoCuenta.ACTIVO);
        congelar.setEnabled(estado == EstadoCuenta.ACTIVO);
        bloquear.setEnabled(estado != EstadoCuenta.BLOQUEADO);
        bloquear.setForeground(Tema.rojoUrgencia());
        reactivar.addActionListener(e -> resolver(pro, "Reactivar cuenta", "reactivar la cuenta", "Reactivando...",
            contexto.admin()::reactivar));
        congelar.addActionListener(e -> resolver(pro, "Congelar cuenta", "congelar la cuenta (pasará a "
            + "congelada en revisión)", "Congelando...", contexto.admin()::congelar));
        bloquear.addActionListener(e -> resolver(pro, "Bloquear cuenta", "bloquear la cuenta de forma definitiva",
            "Bloqueando...", contexto.admin()::bloquear));
        botones.add(reactivar);
        botones.add(congelar);
        botones.add(bloquear);
        contenido.add(ancho(botones));
        contenido.add(Box.createVerticalStrut(14));
    }

    private void construirAcceso(Usuario u) {
        contenido.add(izq(Etiqueta.seccion("ACCESO A LA CUENTA")));
        contenido.add(Box.createVerticalStrut(6));
        String estado = u.isActivo() ? "La cuenta puede iniciar sesión." : "La cuenta está suspendida y no puede "
            + "iniciar sesión.";
        contenido.add(izq(Etiqueta.tenue(estado)));
        contenido.add(Box.createVerticalStrut(4));
        String ayuda = "Suspender corta el acceso al momento, aunque tenga la sesión abierta. Se deshace con "
            + "Activar cuenta.";
        if (u instanceof Profesional) {
            ayuda += " Bloquear es una sanción por mala praxis: no puede volver a entrar ni trabajar hasta que "
                + "lo reactives.";
        }
        contenido.add(izq(new Etiqueta("<html><div style=\"width:280px\">" + ayuda + "</div></html>",
            Etiqueta.Estilo.PEQUENA)));
        contenido.add(Box.createVerticalStrut(6));
        JButton boton = new JButton(u.isActivo() ? "Suspender cuenta" : "Activar cuenta");
        if (u.isActivo()) {
            boton.setForeground(Tema.rojoUrgencia());
        }
        boton.addActionListener(e -> cambiarAcceso(u));
        contenido.add(izq(boton));
    }

    // ---- Acciones ----

    private void resolver(Profesional pro, String titulo, String verbo, String mensajeCarga,
                          BiFunction<Integer, String, Resultado<Void>> accion) {
        String motivo = pedirMotivo(titulo, "Vas a " + verbo + " de " + pro.getNombre() + " " + pro.getApellidos()
            + ".\nMotivo (obligatorio):");
        if (motivo == null) {
            return;
        }
        int id = pro.getIdUsuario();
        TareaAsync.ejecutar(this, mensajeCarga, () -> accion.apply(id, motivo), r -> terminar(r, "Cuenta actualizada."));
    }

    private void cambiarAcceso(Usuario u) {
        boolean suspender = u.isActivo();
        String titulo = suspender ? "Suspender cuenta" : "Activar cuenta";
        String motivo = pedirMotivo(titulo, "Vas a " + (suspender ? "suspender" : "activar") + " la cuenta de "
            + u.getNombre() + " " + u.getApellidos() + ".\nMotivo (obligatorio):");
        if (motivo == null) {
            return;
        }
        int id = u.getIdUsuario();
        TareaAsync.ejecutar(this, suspender ? "Suspendiendo cuenta..." : "Activando cuenta...",
            () -> suspender ? contexto.admin().suspender(id, motivo) : contexto.admin().activar(id, motivo),
            r -> terminar(r, suspender ? "Cuenta suspendida." : "Cuenta activada."));
    }

    private void revisar(Cancelacion c) {
        boolean nuevaJustificada = !c.isJustificada();
        String motivo = pedirMotivo("Revisar cancelación", "Vas a marcar la cancelación como "
            + (nuevaJustificada ? "justificada" : "injustificada") + ".\nMotivo (obligatorio):");
        if (motivo == null) {
            return;
        }
        int id = c.getIdCancelacion();
        TareaAsync.ejecutar(this, "Guardando revisión...", () -> contexto.admin().revisarCancelacion(id,
            nuevaJustificada, motivo), r -> terminar(r, "Cancelación actualizada."));
    }

    private void terminar(Resultado<Void> r, String exito) {
        if (r.ok()) {
            Dialogos.exito(this, exito);
            alCambiar.run();
        } else {
            Dialogos.error(this, r.mensaje());
        }
    }

    /** Pide un motivo obligatorio. Devuelve null si se cancela o se deja vacio. */
    private String pedirMotivo(String titulo, String mensaje) {
        String motivo = Dialogos.pedirTexto(this, titulo, mensaje);
        if (motivo == null) {
            return null;
        }
        if (motivo.isBlank()) {
            Dialogos.aviso(this, "El motivo es obligatorio.");
            return null;
        }
        return motivo.trim();
    }

    // ---- Utilidades de maquetacion ----

    private static JComponent izq(JComponent c) {
        c.setAlignmentX(Component.LEFT_ALIGNMENT);
        return c;
    }

    private static JComponent ancho(JComponent c) {
        c.setAlignmentX(Component.LEFT_ALIGNMENT);
        c.setMaximumSize(new Dimension(Integer.MAX_VALUE, c.getPreferredSize().height));
        return c;
    }

    static String nombreAccion(String accion) {
        if (accion == null) {
            return "acción administrativa";
        }
        return switch (accion) {
            case "CONGELACION_AUTOMATICA" -> "congelación automática";
            case "CONGELACION_MANUAL" -> "congelación manual";
            case "REACTIVACION" -> "reactivación";
            case "BLOQUEO" -> "bloqueo";
            case "REVISION_CANCELACION" -> "revisión de cancelación";
            case "SUSPENDER_USUARIO" -> "suspensión de cuenta";
            case "ACTIVAR_USUARIO" -> "activación de cuenta";
            case "APROBAR_ACREDITACION" -> "aprobación de acreditación";
            case "RECHAZAR_ACREDITACION" -> "rechazo de acreditación";
            case "PEDIR_REENVIO_ACREDITACION" -> "petición de reenvío de documento";
            case "APERTURA_DISPUTA" -> "apertura de disputa";
            case "DISPUTA_REEMBOLSO" -> "disputa: reembolso al cliente";
            case "DISPUTA_CANCELACION_SIN_PAGO" -> "disputa: obra cancelada sin pago";
            case "DISPUTA_LIBERACION" -> "disputa: pago al profesional";
            default -> accion.toLowerCase().replace('_', ' ');
        };
    }

    private static String recortar(String t) {
        return t.length() > 80 ? t.substring(0, 77) + "..." : t;
    }

    private static String escapar(String t) {
        return t.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;");
    }
}
