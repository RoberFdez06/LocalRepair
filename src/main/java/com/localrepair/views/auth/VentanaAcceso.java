package com.localrepair.views.auth;

import com.localrepair.models.Usuario;
import com.localrepair.views.ContextoApp;
import com.localrepair.views.PanelNavegable;
import com.localrepair.views.components.Iconos;
import com.localrepair.views.components.VentanaMensajesSimulados;
import java.awt.CardLayout;
import java.awt.Dimension;
import java.util.function.Consumer;
import javax.swing.JFrame;
import javax.swing.JPanel;
import javax.swing.WindowConstants;

/** Ventana de acceso: alterna entre login, registro y recuperar contrasena. */
public class VentanaAcceso extends JFrame {
    public static final String LOGIN = "login";
    public static final String REGISTRO = "registro";
    public static final String RECUPERAR = "recuperar";

    private final CardLayout cartas = new CardLayout();
    private final JPanel zona = new JPanel(cartas);
    private final VistaLogin vistaLogin;
    private final VistaRegistro vistaRegistro;
    private final VistaRecuperar vistaRecuperar;

    /**
     * @param alIniciarSesion se llama con el usuario cuando el login es correcto
     */
    public VentanaAcceso(ContextoApp contexto, Consumer<Usuario> alIniciarSesion) {
        super("LocalRepair");
        setDefaultCloseOperation(WindowConstants.EXIT_ON_CLOSE);
        setIconImages(Iconos.imagenesVentana());

        vistaLogin = new VistaLogin(contexto, alIniciarSesion, () -> mostrar(REGISTRO, null),
            () -> mostrar(RECUPERAR, null));
        vistaRegistro = new VistaRegistro(contexto, () -> mostrar(LOGIN, null), correo -> mostrar(LOGIN, correo),
            correo -> mostrar(RECUPERAR, correo));
        vistaRecuperar = new VistaRecuperar(contexto, () -> mostrar(LOGIN, null), correo -> mostrar(LOGIN, correo));
        zona.add(vistaLogin, LOGIN);
        zona.add(vistaRegistro, REGISTRO);
        zona.add(vistaRecuperar, RECUPERAR);
        setContentPane(zona);
        setMinimumSize(new Dimension(1000, 640));
        setSize(1180, 760);
        setLocationRelativeTo(null);
        mostrar(LOGIN, null);
    }

    /** Muestra una de las tres vistas. El parametro es un correo opcional para rellenar. */
    public void mostrar(String clave, Object parametro) {
        // Al cambiar de pantalla no queda abierta la ventana del correo y el SMS simulados.
        // Se abre después, en la respuesta de la petición, así que cerrarla aquí no la rompe.
        VentanaMensajesSimulados.cerrar();
        cartas.show(zona, clave);
        PanelNavegable p = switch (clave) {
            case REGISTRO -> vistaRegistro;
            case RECUPERAR -> vistaRecuperar;
            default -> vistaLogin;
        };
        p.alMostrarse(parametro);
    }
}
