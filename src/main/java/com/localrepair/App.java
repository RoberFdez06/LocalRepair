package com.localrepair;

import com.localrepair.config.Database;
import com.localrepair.config.LoggerConfig;
import com.localrepair.controllers.AdminController;
import com.localrepair.controllers.AuthController;
import com.localrepair.controllers.ClienteController;
import com.localrepair.controllers.GeneralController;
import com.localrepair.controllers.ProfesionalController;
import com.localrepair.security.SessionManager;
import com.localrepair.services.AcreditacionService;
import com.localrepair.services.AdminService;
import com.localrepair.services.AgendaService;
import com.localrepair.services.FichaSolicitudService;
import com.localrepair.services.AsistenteService;
import com.localrepair.services.AuditoriaIAService;
import com.localrepair.services.AuthService;
import com.localrepair.services.CancelacionService;
import com.localrepair.services.CategoriaService;
import com.localrepair.services.EstadoObraService;
import com.localrepair.services.MatchingService;
import com.localrepair.services.MensajeriaService;
import com.localrepair.services.NotificacionService;
import com.localrepair.services.PagoService;
import com.localrepair.services.PdfService;
import com.localrepair.services.PenalizacionService;
import com.localrepair.services.PresupuestoService;
import com.localrepair.services.RecuperacionService;
import com.localrepair.services.SolicitudService;
import com.localrepair.services.UsuarioService;
import com.localrepair.services.ValoracionService;
import com.localrepair.services.ViviendaService;
import com.localrepair.util.DatosDemo;
import com.localrepair.views.ContextoApp;
import com.localrepair.views.VentanaPrincipal;
import com.localrepair.views.auth.VentanaAcceso;
import com.localrepair.views.cliente.PanelesCliente;
import com.localrepair.views.components.Tema;
import com.localrepair.views.profesional.PanelesProfesional;
import com.localrepair.views.admin.PanelesAdmin;
import java.util.logging.Logger;
import javax.swing.JOptionPane;
import javax.swing.SwingUtilities;

// Punto de entrada: configura el log, comprueba la base de datos, crea servicios y controladores
// (inyección manual) y abre la ventana de acceso. Con el argumento --seed solo crea los datos de demostración.
public final class App {
    private static final Logger LOG = LoggerConfig.getLogger(App.class);

    private App() {
    }

    public static void main(String[] args) {
        if (args.length > 0 && args[0].equals("--seed")) {
            DatosDemo.sembrar();
            return;
        }
        SwingUtilities.invokeLater(App::arrancar);
    }

    private static void arrancar() {
        Tema.instalarClaro();
        while (!Database.probarConexion()) {
            int opcion = JOptionPane.showConfirmDialog(null,
                "No se pudo conectar con la base de datos.\nComprueba que está en marcha (docker compose up -d).\n¿Reintentar?",
                "LocalRepair", JOptionPane.YES_NO_OPTION, JOptionPane.ERROR_MESSAGE);
            if (opcion != JOptionPane.YES_OPTION) {
                System.exit(1);
            }
        }
        ContextoApp contexto = crearContexto();
        VentanaPrincipal principal = new VentanaPrincipal(contexto);
        PanelesCliente.registrar(principal, contexto);
        PanelesProfesional.registrar(principal, contexto);
        PanelesAdmin.registrar(principal, contexto);

        VentanaAcceso[] acceso = new VentanaAcceso[1];
        acceso[0] = new VentanaAcceso(contexto, usuario -> {
            principal.construirPara(usuario);
            acceso[0].setVisible(false);
            principal.setVisible(true);
        });
        Runnable volverAlLogin = () -> {
            principal.setVisible(false);
            acceso[0].mostrar(VentanaAcceso.LOGIN, null);
            acceso[0].setVisible(true);
        };
        principal.setAlCerrarSesion(volverAlLogin);
        // La sesión caduca en el hilo del temporizador: la pantalla se toca en el hilo de Swing.
        SessionManager.getInstance().setAlExpirar(() -> SwingUtilities.invokeLater(principal::cerrarPorExpiracion));

        new PenalizacionService().iniciarTareaProgramada();
        LOG.info("LocalRepair arrancado");
        acceso[0].setLocationRelativeTo(null);
        acceso[0].setVisible(true);
    }

    private static ContextoApp crearContexto() {
        NotificacionService notificaciones = new NotificacionService();
        AuthService auth = new AuthService();
        UsuarioService usuarios = new UsuarioService();
        ViviendaService viviendas = new ViviendaService();
        CategoriaService categorias = new CategoriaService();
        AcreditacionService acreditaciones = new AcreditacionService();
        MensajeriaService mensajeria = new MensajeriaService();
        RecuperacionService recuperacion = new RecuperacionService();
        AdminService admin = new AdminService();
        AuditoriaIAService auditoriaIA = new AuditoriaIAService();
        SolicitudService solicitudes = new SolicitudService();
        PresupuestoService presupuestos = new PresupuestoService();
        AgendaService agenda = new AgendaService();
        EstadoObraService estadoObra = new EstadoObraService();
        PagoService pagos = new PagoService();
        ValoracionService valoraciones = new ValoracionService();
        PenalizacionService penalizacion = new PenalizacionService();
        CancelacionService cancelaciones = new CancelacionService();
        AsistenteService asistente = new AsistenteService();
        MatchingService matching = new MatchingService();
        PdfService pdf = new PdfService();

        return new ContextoApp(
            new AuthController(auth, recuperacion),
            new ClienteController(viviendas, solicitudes, categorias, presupuestos, agenda, pagos, valoraciones,
                cancelaciones, matching, pdf, new FichaSolicitudService()),
            new ProfesionalController(usuarios, acreditaciones, categorias, solicitudes, presupuestos, agenda,
                estadoObra, cancelaciones, valoraciones, asistente),
            new AdminController(acreditaciones, categorias, admin, penalizacion, pagos, auditoriaIA, valoraciones),
            new GeneralController(usuarios, notificaciones, mensajeria));
    }
}
