package com.localrepair.views.cliente;

import com.localrepair.controllers.Resultado;
import com.localrepair.dto.ConversacionDTO;
import com.localrepair.enums.EstadoSolicitud;
import com.localrepair.models.Cancelacion;
import com.localrepair.models.Cita;
import com.localrepair.models.Presupuesto;
import com.localrepair.models.SolicitudAveria;
import com.localrepair.views.ContextoApp;
import com.localrepair.views.Navegador;
import com.localrepair.views.components.Botones;
import com.localrepair.views.components.DialogoCambiarFecha;
import com.localrepair.views.components.DialogoMensajes;
import com.localrepair.views.components.Dialogos;
import com.localrepair.views.components.Etiqueta;
import com.localrepair.views.components.InsigniaEstado;
import com.localrepair.views.components.InsigniaUrgencia;
import com.localrepair.views.components.TablaFiltrable;
import com.localrepair.views.components.TareaAsync;
import java.awt.FlowLayout;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.EnumSet;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import javax.swing.JButton;
import javax.swing.JPanel;
import javax.swing.SwingUtilities;

/** V-05 (lista): mis solicitudes con detalle, comparador, pago, cancelacion, disputa, conformidad y valoracion. */
public class PanelMisSolicitudes extends PanelPagina {
    private static final Set<EstadoSolicitud> CANCELABLES = EnumSet.of(EstadoSolicitud.SOLICITUD_ABIERTA,
        EstadoSolicitud.PRESUPUESTADA, EstadoSolicitud.CITA_CONFIRMADA, EstadoSolicitud.EN_CAMINO);
    private static final Set<EstadoSolicitud> OBRA_SIN_EMPEZAR = EnumSet.of(EstadoSolicitud.CITA_CONFIRMADA,
        EstadoSolicitud.EN_CAMINO);
    private static final Set<EstadoSolicitud> DISPUTABLES = EnumSet.of(EstadoSolicitud.CITA_CONFIRMADA,
        EstadoSolicitud.EN_CAMINO, EstadoSolicitud.EN_PROCESO, EstadoSolicitud.PENDIENTE_REPUESTO,
        EstadoSolicitud.FINALIZADO);

    private final ContextoApp ctx;
    private final Navegador nav;
    private final TablaFiltrable tabla = new TablaFiltrable("ID", "Avería", "Vivienda", "Urgencia", "Estado",
        "Presup.", "Fecha", "Solicitud");
    private final JButton btnComparar = new JButton("Comparar presupuestos");
    private final JButton btnDetalle = new JButton("Ver detalle");
    private final JButton btnCancelar = new JButton("Cancelar solicitud");
    private final JButton btnDisputa = new JButton("Abrir disputa");
    private final JButton btnConformidad = new JButton("Confirmar conformidad");
    private final JButton btnValorar = new JButton("Valorar");
    private final JButton btnPagar = new JButton("Pagar ahora");
    private final JButton btnCambiarFecha = new JButton("Cambiar fecha");
    private final JButton btnMensajes = new JButton("Mensajes");
    private boolean cargandoMensajes;
    private Set<Integer> valoradas = Set.of();
    // Lo decide PagoService: solicitudes con cita y presupuesto aceptado sin pago. Clave: id de la solicitud.
    private Map<Integer, Presupuesto> pendientesDePago = Map.of();

    // Mensajes sin leer de cada solicitud. Clave: id de la solicitud.
    private Map<Integer, Integer> mensajesSinLeer = Map.of();

    private record Carga(DatosCliente datos, Map<Integer, Presupuesto> pendientes,
                         Map<Integer, Integer> mensajesSinLeer) {
    }

    public PanelMisSolicitudes(ContextoApp ctx, Navegador nav) {
        super("Mis solicitudes", "Tus solicitudes y los presupuestos recibidos de los técnicos.");
        this.ctx = ctx;
        this.nav = nav;
        construir();
    }

    private void construir() {
        tabla.setPlaceholderFiltro("Filtrar por avería, vivienda, estado...");
        tabla.getTabla().removeColumn(tabla.getTabla().getColumnModel().getColumn(7));
        tabla.setRenderer(3, InsigniaUrgencia.renderer());
        tabla.setRenderer(4, InsigniaEstado.renderer());
        tabla.setAnchoColumna(0, 50);
        tabla.setAnchoColumna(1, 220);
        tabla.setAnchoColumna(2, 110);
        tabla.setAnchoColumna(3, 140);
        tabla.setAnchoColumna(4, 200);
        tabla.setAnchoColumna(6, 90);
        tabla.setAnchoColumna(5, 60);
        tabla.setAlSeleccionar(fila -> actualizarBotones());
        tabla.setAlDobleClic(fila -> verDetalle());
        agregar(tabla);
        espacio(12);

        Botones.primario(btnComparar);
        Botones.primario(btnPagar);
        for (JButton b : List.of(btnDetalle, btnMensajes, btnCambiarFecha, btnConformidad, btnValorar, btnDisputa,
            btnCancelar)) {
            Botones.secundario(b);
        }
        btnPagar.addActionListener(e -> pagar());
        btnComparar.addActionListener(e -> comparar());
        btnDetalle.addActionListener(e -> verDetalle());
        btnCancelar.addActionListener(e -> cancelar());
        btnCambiarFecha.addActionListener(e -> cambiarFecha());
        btnMensajes.addActionListener(e -> abrirMensajes());
        btnDisputa.addActionListener(e -> abrirDisputa());
        btnConformidad.addActionListener(e -> confirmarConformidad());
        btnValorar.addActionListener(e -> valorar());
        JPanel botones = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        botones.setOpaque(false);
        botones.add(btnComparar);
        botones.add(btnPagar);
        botones.add(btnDetalle);
        botones.add(btnMensajes);
        botones.add(btnCambiarFecha);
        botones.add(btnConformidad);
        botones.add(btnValorar);
        botones.add(btnDisputa);
        botones.add(btnCancelar);
        botones.setMaximumSize(new java.awt.Dimension(Integer.MAX_VALUE, 40));
        agregar(botones);
        espacio(6);
        agregar(Etiqueta.tenue("Selecciona una solicitud. Doble clic o Enter abren el detalle con la cita, los pasos de la obra y las fotos."));
        actualizarBotones();
    }

    @Override
    public void alMostrarse(Object parametro) {
        cargar();
    }

    private void cargar() {
        TareaAsync.ejecutar(this, "Cargando tus solicitudes...", this::cargarDatos, r -> {
            if (r.esFallo()) {
                Dialogos.error(this, r.mensaje());
                return;
            }
            DatosCliente d = r.valor().datos();
            pendientesDePago = r.valor().pendientes();
            mensajesSinLeer = r.valor().mensajesSinLeer();
            valoradas = d.valoradas();
            List<SolicitudAveria> orden = new ArrayList<>(d.solicitudes());
            orden.sort(Comparator.comparing(SolicitudAveria::getFechaCreacion,
                Comparator.nullsLast(Comparator.reverseOrder())));
            List<Object[]> filas = new ArrayList<>();
            for (SolicitudAveria s : orden) {
                filas.add(new Object[] {"#" + s.getIdSolicitud(), s.getTitulo(),
                    d.nombreVivienda(s.getIdVivienda()), s.getUrgencia(), s.getEstado(),
                    d.numeroPresupuestos(s.getIdSolicitud()), Formato.fecha(s.getFechaCreacion()), s});
            }
            tabla.setFilas(filas);
            ajustarAltura(tabla, filas.size(), true);
            contenido.revalidate();
            actualizarBotones();
        });
    }

    // Fuera del hilo de eventos. Si falla la consulta de pagos pendientes, la lista se muestra igual.
    private Resultado<Carga> cargarDatos() {
        Resultado<DatosCliente> rDatos = DatosCliente.cargar(ctx.cliente());
        if (rDatos.esFallo()) {
            return Resultado.error(rDatos.mensaje());
        }
        Resultado<Map<Integer, Presupuesto>> rPend = ctx.cliente().pendientesDePago();
        Map<Integer, Integer> sinLeer = new HashMap<>();
        Resultado<List<ConversacionDTO>> rConv = ctx.general().misConversaciones();
        if (rConv.ok()) {
            for (ConversacionDTO c : rConv.valor()) {
                sinLeer.merge(c.idSolicitud(), c.noLeidos(), Integer::sum);
            }
        }
        return Resultado.ok(new Carga(rDatos.valor(), rPend.ok() ? rPend.valor() : Map.of(), sinLeer));
    }

    private SolicitudAveria seleccionada() {
        Object[] fila = tabla.filaSeleccionada();
        return fila == null ? null : (SolicitudAveria) fila[7];
    }

    private void actualizarBotones() {
        SolicitudAveria s = seleccionada();
        EstadoSolicitud e = s == null ? null : s.getEstado();
        btnComparar.setEnabled(s != null && e != EstadoSolicitud.CANCELADO_CLIENTE);
        btnPagar.setEnabled(s != null && pendientesDePago.containsKey(s.getIdSolicitud()));
        btnDetalle.setEnabled(s != null);
        // El servicio solo deja hablar con un técnico que haya enviado presupuesto.
        boolean hayTecnicos = s != null && tabla.filaSeleccionada()[5] instanceof Number n && n.intValue() > 0;
        btnMensajes.setEnabled(hayTecnicos && !cargandoMensajes);
        int sinLeer = s == null ? 0 : mensajesSinLeer.getOrDefault(s.getIdSolicitud(), 0);
        btnMensajes.setText(sinLeer == 0 ? "Mensajes" : "Mensajes (" + sinLeer + ")");
        btnMensajes.setToolTipText(hayTecnicos ? "Escribe a un técnico que te ha enviado presupuesto"
            : "Disponible cuando un técnico te envía un presupuesto");
        btnCancelar.setEnabled(e != null && CANCELABLES.contains(e));
        btnDisputa.setEnabled(e != null && DISPUTABLES.contains(e));
        btnCambiarFecha.setEnabled(e == EstadoSolicitud.CITA_CONFIRMADA);
        btnCambiarFecha.setToolTipText(e == EstadoSolicitud.CITA_CONFIRMADA
            ? "Elige otro día u hora. Solo se puede cambiar con más de 24 horas de antelación"
            : "Disponible cuando la solicitud tiene una cita confirmada y la obra aún no ha empezado");
        btnConformidad.setEnabled(e == EstadoSolicitud.FINALIZADO);
        btnValorar.setEnabled(s != null && (e == EstadoSolicitud.FINALIZADO || e == EstadoSolicitud.PAGADO)
            && !valoradas.contains(s.getIdSolicitud()));
    }

    // La ficha incluye las fotos, así que sustituye al antiguo botón "Ver fotos".
    private void verDetalle() {
        SolicitudAveria s = seleccionada();
        if (s != null) {
            DialogoFichaSolicitud.abrir(this, ctx.cliente(), s.getIdSolicitud());
        }
    }

    // Busca los técnicos con presupuesto. Si hay varios, se elige con quién hablar.
    private void abrirMensajes() {
        SolicitudAveria s = seleccionada();
        if (s == null) {
            return;
        }
        cargandoMensajes = true;
        actualizarBotones();
        TareaAsync.ejecutar(this, "Buscando técnicos...", () -> ctx.cliente().compararPresupuestos(s.getIdSolicitud()),
            r -> {
                cargandoMensajes = false;
                actualizarBotones();
                if (r.esFallo()) {
                    Dialogos.error(this, r.mensaje());
                    return;
                }
                Map<Integer, String> tecnicos = new LinkedHashMap<>();
                for (var p : r.valor()) {
                    tecnicos.putIfAbsent(p.presupuesto().getIdProfesional(), p.nombreProfesional());
                }
                if (tecnicos.isEmpty()) {
                    Dialogos.aviso(this, "Todavía no hay técnicos con presupuesto en esta solicitud.");
                    return;
                }
                List<Integer> ids = new ArrayList<>(tecnicos.keySet());
                int pos = ids.size() == 1 ? 0 : elegirTecnico(tecnicos);
                if (pos >= 0) {
                    int idTecnico = ids.get(pos);
                    String nombre = tecnicos.get(idTecnico);
                    DialogoMensajes.abrir(this, "Mensajes con " + nombre + " · " + s.getTitulo(), idTecnico, nombre,
                        () -> ctx.general().listarConversacion(s.getIdSolicitud(), idTecnico),
                        texto -> ctx.general().enviar(s.getIdSolicitud(), idTecnico, texto),
                        () -> ctx.general().marcarLeidos(s.getIdSolicitud(), idTecnico));
                    // El diálogo es modal: al cerrarlo se recarga para poner al día los contadores.
                    cargar();
                }
            });
    }

    // Devuelve la posicion elegida (el mapa conserva el orden) o -1 si se cancela.
    private int elegirTecnico(Map<Integer, String> tecnicos) {
        String[] nombres = tecnicos.values().toArray(new String[0]);
        return Dialogos.elegir(this, "Mensajes", "¿Con qué técnico quieres hablar?", nombres);
    }

    // Reintento del pago si falló al reservar la cita. PagoService vuelve a comprobarlo todo y evita el pago doble.
    private void pagar() {
        SolicitudAveria s = seleccionada();
        Presupuesto p = s == null ? null : pendientesDePago.get(s.getIdSolicitud());
        if (p == null) {
            return;
        }
        // El adelanto al técnico solo existe si la obra aún no ha empezado.
        boolean sinEmpezar = OBRA_SIN_EMPEZAR.contains(s.getEstado());
        String reparto = sinEmpezar
            ? "Al empezar la obra el técnico recibe la mitad de su parte y el resto cuando confirmes el trabajo."
            : "El técnico recibe su parte cuando confirmes el trabajo.";
        if (!Dialogos.confirmar(this, "Pagar ahora", "Vas a pagar " + Formato.euros(p.getImporteTotal())
            + " por \"" + s.getTitulo() + "\". El importe queda retenido. " + reparto + " ¿Continuar?")) {
            return;
        }
        btnPagar.setEnabled(false);
        TareaAsync.ejecutar(this, "Registrando el pago...", () -> ctx.cliente().registrarPago(p.getIdPresupuesto()),
            r -> {
                if (r.esFallo()) {
                    Dialogos.error(this, r.mensaje());
                } else {
                    Dialogos.exito(this, "Pago registrado. El importe queda retenido. " + reparto);
                }
                cargar();
            });
    }

    private void comparar() {
        SolicitudAveria s = seleccionada();
        if (s != null) {
            nav.irA("comparador", s.getIdSolicitud());
        }
    }

    private void cancelar() {
        SolicitudAveria s = seleccionada();
        if (s == null || !Dialogos.confirmar(this, "Cancelar solicitud",
            "Vas a cancelar la solicitud #" + s.getIdSolicitud() + ". Si ya hay una cita confirmada, puede "
                + "aplicarse una retención según la antelación. ¿Continuar?")) {
            return;
        }
        String motivo = Dialogos.pedirTexto(this, "Motivo de la cancelación", "Indica el motivo:");
        if (motivo == null) {
            return;
        }
        TareaAsync.ejecutar(this, "Cancelando la solicitud...", () -> ctx.cliente().cancelar(s.getIdSolicitud(),
            motivo), r -> {
            if (r.esFallo()) {
                Dialogos.error(this, r.mensaje());
                return;
            }
            Cancelacion c = r.valor();
            BigDecimal retenido = c == null ? null : c.getImporteRetenido();
            Dialogos.exito(this, "La solicitud se ha cancelado."
                + (retenido != null && retenido.signum() > 0
                    ? " Importe retenido: " + Formato.euros(retenido) + "." : ""));
            cargar();
        });
    }

    // El controlador busca la cita programada de la solicitud. Aquí solo se abre el diálogo.
    private void cambiarFecha() {
        SolicitudAveria s = seleccionada();
        if (s == null) {
            return;
        }
        TareaAsync.ejecutar(this, "Buscando tu cita...", () -> ctx.cliente().citaDeSolicitud(s.getIdSolicitud()),
            r -> {
                if (r.esFallo()) {
                    Dialogos.error(this, r.mensaje());
                    return;
                }
                Cita cita = r.valor();
                DialogoCambiarFecha.abrir(this, cita,
                    dia -> ctx.cliente().franjasParaReprogramar(s.getIdSolicitud(), dia),
                    (dia, ini, fin, motivo, justificada) -> ctx.cliente().reprogramar(s.getIdSolicitud(), dia,
                        ini, fin),
                    false, this::cargar);
            });
    }

    private void abrirDisputa() {
        SolicitudAveria s = seleccionada();
        if (s == null) {
            return;
        }
        String motivo = Dialogos.pedirTexto(this, "Abrir disputa",
            "Cuéntanos qué ha pasado con la solicitud #" + s.getIdSolicitud() + ". Un administrador la revisará. "
                + "Máximo " + ctx.cliente().maxMotivoDisputa() + " caracteres:");
        if (motivo == null) {
            return;
        }
        TareaAsync.ejecutar(this, "Abriendo la disputa...", () -> ctx.cliente().abrirDisputa(s.getIdSolicitud(),
            motivo), r -> {
            if (r.esFallo()) {
                Dialogos.error(this, r.mensaje());
                return;
            }
            Dialogos.exito(this, "La disputa está abierta. Lo que queda del pago sigue retenido hasta la "
                + "mediación.");
            cargar();
        });
    }

    private void confirmarConformidad() {
        SolicitudAveria s = seleccionada();
        if (s == null || !Dialogos.confirmar(this, "Confirmar conformidad",
            "Al confirmar, se paga al técnico lo que queda de su parte. ¿Estás conforme con el trabajo?")) {
            return;
        }
        TareaAsync.ejecutar(this, "Confirmando...", () -> ctx.cliente().confirmarConformidad(s.getIdSolicitud()),
            r -> {
                if (r.esFallo()) {
                    Dialogos.error(this, r.mensaje());
                    return;
                }
                Dialogos.exito(this, "Gracias. Se ha pagado al técnico lo que quedaba de su parte.");
                cargar();
            });
    }

    private void valorar() {
        SolicitudAveria s = seleccionada();
        if (s != null) {
            new DialogoValorar(SwingUtilities.getWindowAncestor(this), ctx.cliente(), s, this::cargar)
                .setVisible(true);
        }
    }
}
