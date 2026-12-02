package com.localrepair.views;

import com.localrepair.views.components.TextosEnum;
import com.localrepair.enums.RolUsuario;
import com.localrepair.models.Notificacion;
import com.localrepair.models.Usuario;
import com.localrepair.views.components.BordeTema;
import com.localrepair.views.components.Dialogos;
import com.localrepair.views.components.Etiqueta;
import com.localrepair.views.components.Iconos;
import com.localrepair.views.components.Interruptor;
import com.localrepair.views.components.PanelTema;
import com.localrepair.views.components.TareaAsync;
import com.localrepair.views.components.Tema;
import java.awt.BorderLayout;
import java.awt.CardLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.GridLayout;
import java.awt.RenderingHints;
import java.awt.geom.Ellipse2D;
import java.awt.geom.RoundRectangle2D;
import java.awt.image.BufferedImage;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.Icon;
import javax.swing.JButton;
import javax.swing.JComponent;
import javax.swing.JFrame;
import javax.swing.JPanel;
import javax.swing.JPopupMenu;
import javax.swing.Timer;
import javax.swing.WindowConstants;

/** Ventana principal: barra superior, menu lateral por rol, zona central con CardLayout y pie de estado. */
public class VentanaPrincipal extends JFrame implements Navegador {
    private static final int REFRESCO_AVISOS_MS = 30_000;
    // Opciones del menú que llevan el contador de mensajes sin leer.
    private static final List<String> CLAVES_MENSAJES = List.of("mensajes", "mensajes_cliente");
    private static final Map<String, String> PADRE_EN_MENU = Map.of("agendar", "presupuestos", "emitir", "marketplace");
    private static final DateTimeFormatter FECHA = DateTimeFormatter.ofPattern("dd/MM HH:mm");

    private record Entrada(String clave, String etiqueta, PanelNavegable panel, RolUsuario rol,
                           boolean enMenu) {
    }

    private final ContextoApp contexto;
    private final Map<String, Entrada> entradas = new LinkedHashMap<>();
    private final Map<String, ItemMenu> items = new LinkedHashMap<>();
    private final CardLayout cartas = new CardLayout();
    private final JPanel zonaCentral = new JPanel(cartas);
    private final JPanel menu = new JPanel();
    private final Etiqueta lblUsuarioSuperior = new Etiqueta("", Etiqueta.Estilo.TENUE);
    private final Etiqueta lblNombreMenu = new Etiqueta("", Etiqueta.Estilo.NEGRITA);
    private final Etiqueta lblRolMenu = new Etiqueta("", Etiqueta.Estilo.MONO);
    private final Avatar avatar = new Avatar();
    private final BotonCampana campana = new BotonCampana();
    private final Interruptor interruptor = new Interruptor();
    private final Etiqueta lblCodigo = new Etiqueta("", Etiqueta.Estilo.MONO);
    private final Etiqueta lblEstado = new Etiqueta("", Etiqueta.Estilo.MONO);
    private final Timer temporizadorAvisos = new Timer(REFRESCO_AVISOS_MS, e -> refrescarAvisos());

    private Usuario usuario;
    private String claveActual;
    private Runnable alCerrarSesion = () -> { };

    public VentanaPrincipal(ContextoApp contexto) {
        super("LocalRepair");
        this.contexto = contexto;
        setDefaultCloseOperation(WindowConstants.EXIT_ON_CLOSE);
        setIconImage(imagenLogo());
        setMinimumSize(new Dimension(1000, 640));
        setSize(1280, 800);
        setLocationRelativeTo(null);

        JPanel raiz = new JPanel(new BorderLayout());
        raiz.add(crearBarraSuperior(), BorderLayout.NORTH);
        raiz.add(crearMenuLateral(), BorderLayout.WEST);
        zonaCentral.setOpaque(false);
        PanelTema fondo = new PanelTema(PanelTema.Tipo.FONDO, new BorderLayout());
        fondo.add(zonaCentral, BorderLayout.CENTER);
        raiz.add(fondo, BorderLayout.CENTER);
        raiz.add(crearPie(), BorderLayout.SOUTH);
        setContentPane(raiz);

        interruptor.setSelected(Tema.esOscuro());
        actualizarEstado();
        Tema.alCambiar(() -> {
            interruptor.setSelected(Tema.esOscuro());
            actualizarEstado();
        });
    }

    // ---- API publica ----

    public ContextoApp getContexto() {
        return contexto;
    }

    /** Se ejecuta tras cerrar la sesion (vuelve al login). */
    public void setAlCerrarSesion(Runnable accion) {
        this.alCerrarSesion = accion == null ? () -> { } : accion;
    }

    /**
     * Registra un panel. Lo llaman las vistas de cada rol al arrancar.
     *
     * @param enMenu true si aparece como opcion del menu lateral
     */
    public void registrarPanel(String clave, String etiqueta, PanelNavegable panel,
                               RolUsuario rol, boolean enMenu) {
        Entrada anterior = entradas.put(clave, new Entrada(clave, etiqueta, panel, rol, enMenu));
        if (anterior != null) {
            zonaCentral.remove(anterior.panel());
        }
        zonaCentral.add(panel, clave);
    }

    /** Arma el menu del rol del usuario y muestra su primer panel. */
    public void construirPara(Usuario u) {
        refrescarUsuario(u);

        menu.removeAll();
        items.clear();
        String primera = null;
        for (Entrada e : entradas.values()) {
            if (e.rol() != u.getRol() || !e.enMenu()) {
                continue;
            }
            ItemMenu item = new ItemMenu(e.etiqueta(), iconoDe(e.clave()));
            item.addActionListener(ev -> irA(e.clave()));
            items.put(e.clave(), item);
            menu.add(item);
            menu.add(Box.createVerticalStrut(4));
            if (primera == null) {
                primera = e.clave();
            }
        }
        menu.revalidate();
        menu.repaint();
        campana.setContador(0);
        temporizadorAvisos.restart();
        refrescarAvisos();
        if (primera != null) {
            irA(primera);
        }
    }

    /** Pone el nombre, el rol y las iniciales del usuario en la barra superior y el menu lateral. */
    @Override
    public void refrescarUsuario(Usuario u) {
        this.usuario = u;
        String rolTexto = rolTexto(u.getRol());
        String nombre = (u.getNombre() + " " + u.getApellidos()).trim();
        lblUsuarioSuperior.setText(rolTexto + ": " + nombre);
        lblNombreMenu.setText(nombre);
        lblRolMenu.setText(TextosEnum.rol(u.getRol()));
        avatar.setIniciales(iniciales(u));
    }

    /** Detiene los temporizadores (al cerrar sesion o al expirar). */
    public void detener() {
        temporizadorAvisos.stop();
    }

    /** Para enlazar con SessionManager.setAlExpirar: avisa y vuelve al login. */
    public void cerrarPorExpiracion() {
        detener();
        Dialogos.aviso(this, "Tu sesión ha caducado por inactividad. Inicia sesión de nuevo.");
        alCerrarSesion.run();
    }

    @Override
    public void irA(String clave) {
        irA(clave, null);
    }

    @Override
    public void irA(String clave, Object parametro) {
        Entrada e = entradas.get(clave);
        if (e == null || usuario == null || e.rol() != usuario.getRol()) {
            Dialogos.aviso(this, "Esta pantalla no está disponible para tu perfil.");
            return;
        }
        claveActual = clave;
        cartas.show(zonaCentral, clave);
        String enMenu = items.containsKey(clave) ? clave : PADRE_EN_MENU.get(clave);
        items.forEach((k, item) -> item.setSeleccionado(k.equals(enMenu)));
        lblCodigo.setText(TextosEnum.rol(usuario.getRol()));
        e.panel().alMostrarse(parametro);
        refrescarAvisos();
    }

    public String getClaveActual() {
        return claveActual;
    }

    // ---- Construccion de la ventana ----

    private JComponent crearBarraSuperior() {
        PanelTema barra = new PanelTema(PanelTema.Tipo.SUPERFICIE, new BorderLayout()).conBordes(false, true, false, false);
        barra.setBorder(BorderFactory.createEmptyBorder(8, 16, 8, 16));

        JPanel izquierda = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 0));
        izquierda.setOpaque(false);
        izquierda.add(new Etiqueta("LocalRepair", Iconos.logo(28), Etiqueta.Estilo.NEGRITA));
        Etiqueta sep = new Etiqueta("|", Etiqueta.Estilo.TENUE);
        izquierda.add(sep);
        izquierda.add(lblUsuarioSuperior);
        barra.add(izquierda, BorderLayout.WEST);

        JPanel derecha = new JPanel(new FlowLayout(FlowLayout.RIGHT, 12, 0));
        derecha.setOpaque(false);
        campana.addActionListener(e -> mostrarAvisos());
        derecha.add(campana);
        derecha.add(new Etiqueta("Modo oscuro", Iconos.luna(16, Tema::textoTenue), Etiqueta.Estilo.TENUE));
        interruptor.getAccessibleContext().setAccessibleName("Modo oscuro");
        interruptor.addActionListener(e -> {
            if (interruptor.isSelected() != Tema.esOscuro()) {
                Tema.alternar();
            }
        });
        derecha.add(interruptor);
        barra.add(derecha, BorderLayout.EAST);
        return barra;
    }

    private JComponent crearMenuLateral() {
        PanelTema lateral = new PanelTema(PanelTema.Tipo.SUPERFICIE, new BorderLayout()).conBordes(false, false, false, true);
        lateral.setPreferredSize(new Dimension(230, 100));

        JPanel arriba = new JPanel(new BorderLayout());
        arriba.setOpaque(false);
        arriba.setBorder(BorderFactory.createEmptyBorder(18, 12, 0, 12));
        arriba.add(new Etiqueta("NAVEGACIÓN", Etiqueta.Estilo.MONO), BorderLayout.NORTH);
        menu.setOpaque(false);
        menu.setLayout(new BoxLayout(menu, BoxLayout.Y_AXIS));
        menu.setBorder(BorderFactory.createEmptyBorder(10, 0, 0, 0));
        arriba.add(menu, BorderLayout.CENTER);
        lateral.add(arriba, BorderLayout.NORTH);

        // Pie del menu: avatar, nombre, rol y cerrar sesion.
        PanelTema abajo = new PanelTema(PanelTema.Tipo.SUPERFICIE, new BorderLayout(0, 8)).conBordes(true, false, false, false);
        abajo.setBorder(BorderFactory.createEmptyBorder(12, 12, 12, 12));
        JPanel datos = new JPanel(new BorderLayout(10, 0));
        datos.setOpaque(false);
        datos.add(avatar, BorderLayout.WEST);
        JPanel textos = new JPanel();
        textos.setOpaque(false);
        textos.setLayout(new BoxLayout(textos, BoxLayout.Y_AXIS));
        textos.add(lblNombreMenu);
        textos.add(lblRolMenu);
        datos.add(textos, BorderLayout.CENTER);
        abajo.add(datos, BorderLayout.CENTER);
        JButton clave = new JButton("Cambiar contraseña", Iconos.candado(16, Tema::textoTenue));
        clave.setHorizontalAlignment(JButton.LEFT);
        clave.putClientProperty("JButton.buttonType", "borderless");
        clave.addActionListener(e -> new DialogoCambiarPassword(this, contexto.auth()).setVisible(true));
        JButton cerrar = new JButton("Cerrar sesión", Iconos.salir(16, Tema::textoTenue));
        cerrar.setHorizontalAlignment(JButton.LEFT);
        cerrar.putClientProperty("JButton.buttonType", "borderless");
        cerrar.addActionListener(e -> cerrarSesion());
        JPanel acciones = new JPanel(new GridLayout(2, 1, 0, 2));
        acciones.setOpaque(false);
        acciones.add(clave);
        acciones.add(cerrar);
        abajo.add(acciones, BorderLayout.SOUTH);
        lateral.add(abajo, BorderLayout.SOUTH);
        return lateral;
    }

    private JComponent crearPie() {
        PanelTema pie = new PanelTema(PanelTema.Tipo.SUPERFICIE, new BorderLayout()).conBordes(true, false, false, false);
        pie.setBorder(BorderFactory.createEmptyBorder(3, 12, 3, 12));
        pie.add(lblCodigo, BorderLayout.WEST);
        pie.add(lblEstado, BorderLayout.EAST);
        return pie;
    }

    private void actualizarEstado() {
        lblEstado.setText("Conectado · " + Tema.nombre());
        lblEstado.setIcon(Iconos.punto(14, Tema::verde));
    }

    // ---- Acciones ----

    private void cerrarSesion() {
        TareaAsync.ejecutar(this, "Cerrando sesión...", contexto.auth()::logout, r -> {
            detener();
            usuario = null;
            alCerrarSesion.run();
        });
    }

    private void refrescarAvisos() {
        if (usuario == null) {
            return;
        }
        TareaAsync.ejecutarSilencioso(contexto.general()::contarNoLeidas, r -> {
            if (r.ok() && r.valor() != null) {
                campana.setContador(r.valor());
            }
        });
        if (usuario.getRol() == RolUsuario.ADMINISTRADOR) {
            return;
        }
        TareaAsync.ejecutarSilencioso(contexto.general()::contarMensajesNoLeidos, r -> {
            if (r.ok() && r.valor() != null) {
                for (String clave : CLAVES_MENSAJES) {
                    ItemMenu item = items.get(clave);
                    if (item != null) {
                        item.setContador(r.valor());
                    }
                }
            }
        });
    }

    /** Vuelve a contar avisos y mensajes sin leer. Lo llama la bandeja de mensajes al cerrar una conversación. */
    public void refrescarContadores() {
        refrescarAvisos();
    }

    private void mostrarAvisos() {
        TareaAsync.ejecutar(this, "Cargando notificaciones...", contexto.general()::misNotificaciones, r -> {
            if (!r.ok()) {
                Dialogos.error(this, r.mensaje());
                return;
            }
            JPopupMenu popup = new JPopupMenu();
            popup.setLayout(new BoxLayout(popup, BoxLayout.Y_AXIS));
            popup.setBorder(new BordeTema(1, Tema.RADIO));
            List<Notificacion> lista = r.valor() == null ? new ArrayList<>() : r.valor();
            JPanel contenido = new JPanel();
            contenido.setLayout(new BoxLayout(contenido, BoxLayout.Y_AXIS));
            contenido.setBorder(BorderFactory.createEmptyBorder(8, 10, 8, 10));
            contenido.add(new Etiqueta("NOTIFICACIONES", Etiqueta.Estilo.MONO));
            contenido.add(Box.createVerticalStrut(6));
            if (lista.isEmpty()) {
                contenido.add(Etiqueta.tenue("No tienes notificaciones."));
            }
            for (Notificacion n : lista.stream().limit(6).toList()) {
                String fecha = n.getFechaCreacion() == null ? "" : n.getFechaCreacion().format(FECHA);
                String nueva = n.isLeida() ? "" : "  (nueva)";
                contenido.add(new Etiqueta("<html><b>" + escapar(n.getTitulo()) + "</b>" + nueva + "<br>"
                    + escapar(n.getMensaje()) + "<br><font size=-2>" + fecha + "</font></html>", Etiqueta.Estilo.NORMAL));
                contenido.add(Box.createVerticalStrut(8));
            }
            contenido.setPreferredSize(new Dimension(340, contenido.getPreferredSize().height));
            popup.add(contenido);
            popup.show(campana, campana.getWidth() - 340, campana.getHeight());
            // Abrir la campana cuenta como verlas: se marcan leídas y se quita el número rojo.
            // En esta lista siguen marcadas como (nueva) para que se sepa cuáles eran.
            if (lista.stream().anyMatch(n -> !n.isLeida())) {
                campana.setContador(0);
                TareaAsync.ejecutarSilencioso(contexto.general()::marcarTodasLeidas, res -> refrescarAvisos());
            }
        });
    }

    private static String escapar(String s) {
        return s == null ? "" : s.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;");
    }

    private static String rolTexto(RolUsuario rol) {
        return switch (rol) {
            case CLIENTE -> "Cliente";
            case PROFESIONAL -> "Profesional";
            case ADMINISTRADOR -> "Administrador";
        };
    }

    private static String iniciales(Usuario u) {
        String n = u.getNombre() == null || u.getNombre().isBlank() ? "?" : u.getNombre().substring(0, 1);
        String a = u.getApellidos() == null || u.getApellidos().isBlank() ? "" : u.getApellidos().substring(0, 1);
        return (n + a).toUpperCase();
    }

    private static Icon iconoDe(String clave) {
        return switch (clave) {
            case "dashboard" -> Iconos.panel(18, Tema::textoTenue);
            case "publicar" -> Iconos.documento(18, Tema::textoTenue);
            case "presupuestos" -> Iconos.portapapeles(18, Tema::textoTenue);
            case "libro" -> Iconos.libro(18, Tema::textoTenue);
            case "marketplace" -> Iconos.tienda(18, Tema::textoTenue);
            case "agenda" -> Iconos.calendario(18, Tema::textoTenue);
            case "obras" -> Iconos.llave(18, Tema::textoTenue);
            case "credenciales" -> Iconos.escudo(18, Tema::textoTenue);
            case "cuentas", "perfil", "perfil_cliente" -> Iconos.usuario(18, Tema::textoTenue);
            case "analitica" -> Iconos.grafica(18, Tema::textoTenue);
            case "mensajes", "mensajes_cliente" -> Iconos.chat(18, Tema::textoTenue);
            default -> Iconos.documento(18, Tema::textoTenue);
        };
    }

    private static BufferedImage imagenLogo() {
        BufferedImage img = new BufferedImage(64, 64, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = img.createGraphics();
        Iconos.logo(64).paintIcon(null, g, 0, 0);
        g.dispose();
        return img;
    }

    // ---- Componentes propios del marco ----

    /** Opcion del menu lateral: icono y texto. */
    private static final class ItemMenu extends JButton {
        private final String texto;
        private final Icon icono;
        private boolean seleccionado;
        private int contador;

        ItemMenu(String texto, Icon icono) {
            this.texto = texto;
            this.icono = icono;
            setContentAreaFilled(false);
            setBorderPainted(false);
            setFocusPainted(false);
            setOpaque(false);
            setHorizontalAlignment(LEFT);
            setPreferredSize(new Dimension(206, 38));
            setMaximumSize(new Dimension(Integer.MAX_VALUE, 38));
            setCursor(java.awt.Cursor.getPredefinedCursor(java.awt.Cursor.HAND_CURSOR));
            getAccessibleContext().setAccessibleName(texto);
        }

        void setSeleccionado(boolean s) {
            this.seleccionado = s;
            repaint();
        }

        // Número de cosas sin leer. Con 0 no se pinta nada.
        void setContador(int n) {
            this.contador = Math.max(0, n);
            getAccessibleContext().setAccessibleName(contador == 0 ? texto : texto + ", " + contador + " sin leer");
            repaint();
        }

        @Override
        protected void paintComponent(Graphics g0) {
            Graphics2D g = (Graphics2D) g0.create();
            g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
            boolean sobre = getModel().isRollover() || isFocusOwner();
            if (seleccionado) {
                g.setColor(Tema.AZUL);
                g.fill(new RoundRectangle2D.Double(0, 0, getWidth(), getHeight(), Tema.RADIO, Tema.RADIO));
            } else if (sobre) {
                g.setColor(Tema.azulSuave());
                g.fill(new RoundRectangle2D.Double(0, 0, getWidth(), getHeight(), Tema.RADIO, Tema.RADIO));
            }
            Color texto = seleccionado ? Color.WHITE : Tema.texto();
            int y = (getHeight() - icono.getIconHeight()) / 2;
            if (seleccionado) {
                pintarIconoBlanco(g, 12, y);
            } else {
                icono.paintIcon(this, g, 12, y);
            }
            g.setFont(getFont().deriveFont(seleccionado ? Font.BOLD : Font.PLAIN));
            FontMetrics fm = g.getFontMetrics();
            g.setColor(texto);
            g.drawString(this.texto, 40, (getHeight() + fm.getAscent() - fm.getDescent()) / 2);
            if (contador > 0) {
                // Pastilla roja a la derecha con el número, como la campana. Texto y no solo color (RNF-13).
                String n = contador > 99 ? "99+" : String.valueOf(contador);
                g.setFont(getFont().deriveFont(Font.BOLD, 11f));
                FontMetrics fb = g.getFontMetrics();
                int ancho = Math.max(20, fb.stringWidth(n) + 10);
                int alto = 18;
                int x = getWidth() - ancho - 10;
                int yb = (getHeight() - alto) / 2;
                g.setColor(new Color(0xDC2626));
                g.fill(new RoundRectangle2D.Double(x, yb, ancho, alto, alto, alto));
                g.setColor(Color.WHITE);
                g.drawString(n, x + (ancho - fb.stringWidth(n)) / 2, yb + (alto + fb.getAscent() - fb.getDescent()) / 2);
            }
            g.dispose();
        }

        // Con la opcion seleccionada el icono se pinta en blanco: se dibuja en una imagen y se tine.
        private void pintarIconoBlanco(Graphics2D g, int x, int y) {
            BufferedImage img = new BufferedImage(icono.getIconWidth(), icono.getIconHeight(),
                BufferedImage.TYPE_INT_ARGB);
            Graphics2D gi = img.createGraphics();
            icono.paintIcon(this, gi, 0, 0);
            gi.setComposite(java.awt.AlphaComposite.SrcIn);
            gi.setColor(Color.WHITE);
            gi.fillRect(0, 0, img.getWidth(), img.getHeight());
            gi.dispose();
            g.drawImage(img, x, y, null);
        }
    }

    /** Circulo azul con las iniciales del usuario. */
    private static final class Avatar extends JComponent {
        private String iniciales = "";

        Avatar() {
            setPreferredSize(new Dimension(34, 34));
        }

        void setIniciales(String iniciales) {
            this.iniciales = iniciales;
            repaint();
        }

        @Override
        protected void paintComponent(Graphics g0) {
            Graphics2D g = (Graphics2D) g0.create();
            g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
            g.setColor(Tema.azulSuave());
            g.fill(new Ellipse2D.Double(0, 0, 33, 33));
            g.setColor(Tema.azul());
            g.setFont(getFont().deriveFont(Font.BOLD, 12f));
            FontMetrics fm = g.getFontMetrics();
            g.drawString(iniciales, (34 - fm.stringWidth(iniciales)) / 2, (34 + fm.getAscent() - fm.getDescent()) / 2);
            g.dispose();
        }
    }

    /** Campana con un circulo rojo y el numero de avisos sin leer. */
    private static final class BotonCampana extends JButton {
        private int contador;

        BotonCampana() {
            setIcon(Iconos.campana(20, Tema::textoTenue));
            setContentAreaFilled(false);
            setBorderPainted(false);
            setFocusPainted(true);
            setPreferredSize(new Dimension(36, 34));
            setCursor(java.awt.Cursor.getPredefinedCursor(java.awt.Cursor.HAND_CURSOR));
            getAccessibleContext().setAccessibleName("Notificaciones");
            setToolTipText("Notificaciones");
        }

        void setContador(int n) {
            this.contador = Math.max(0, n);
            getAccessibleContext().setAccessibleName(
                contador == 0 ? "Notificaciones" : "Notificaciones, " + contador + " sin leer");
            repaint();
        }

        @Override
        protected void paintComponent(Graphics g0) {
            super.paintComponent(g0);
            if (contador == 0) {
                return;
            }
            Graphics2D g = (Graphics2D) g0.create();
            g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
            String t = contador > 9 ? "9+" : String.valueOf(contador);
            g.setFont(getFont().deriveFont(Font.BOLD, 10f));
            FontMetrics fm = g.getFontMetrics();
            int d = Math.max(16, fm.stringWidth(t) + 8);
            int x = getWidth() - d - 2;
            g.setColor(new Color(0xDC2626));
            g.fill(new Ellipse2D.Double(x, 2, d, 16));
            g.setColor(Color.WHITE);
            g.drawString(t, x + (d - fm.stringWidth(t)) / 2, 2 + (16 + fm.getAscent() - fm.getDescent()) / 2);
            g.dispose();
        }
    }
}
