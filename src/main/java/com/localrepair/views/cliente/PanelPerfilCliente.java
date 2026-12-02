package com.localrepair.views.cliente;

import com.localrepair.controllers.GeneralController;
import com.localrepair.controllers.Resultado;
import com.localrepair.models.Cliente;
import com.localrepair.models.Usuario;
import com.localrepair.views.ContextoApp;
import com.localrepair.views.Navegador;
import com.localrepair.views.PanelNavegable;
import com.localrepair.views.components.Botones;
import com.localrepair.views.components.CampoValidado;
import com.localrepair.views.components.Dialogos;
import com.localrepair.views.components.Etiqueta;
import com.localrepair.views.components.TareaAsync;
import com.localrepair.views.components.Tarjeta;
import java.awt.BorderLayout;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.GridLayout;
import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JComponent;
import javax.swing.JPanel;

/** RF-03. Datos personales del cliente. El correo y el NIF se ven pero no se editan. */
public class PanelPerfilCliente extends PanelNavegable {
    private final GeneralController controlador;
    private final Navegador navegador;

    private final CampoValidado campoNombre = new CampoValidado("Nombre", "Nombre", false);
    private final CampoValidado campoApellidos = new CampoValidado("Apellidos", "Apellidos", false);
    private final CampoValidado campoTelefono = new CampoValidado("Teléfono", "600123456", false);
    private final CampoValidado campoDireccion = new CampoValidado("Dirección principal (opcional)",
        "Calle y número", false);
    private final CampoValidado campoCorreo = new CampoValidado("Correo electrónico", "", false);
    private final CampoValidado campoNif = new CampoValidado("NIF", "", false);
    private final JButton btnGuardar = new JButton("Guardar cambios");

    public PanelPerfilCliente(ContextoApp contexto, Navegador navegador) {
        this.controlador = contexto.general();
        this.navegador = navegador;
        setLayout(new BorderLayout());
        setBorder(BorderFactory.createEmptyBorder(24, 28, 20, 28));

        JPanel cabecera = new JPanel();
        cabecera.setOpaque(false);
        cabecera.setLayout(new BoxLayout(cabecera, BoxLayout.Y_AXIS));
        Etiqueta titulo = Etiqueta.titulo("Mi perfil");
        Etiqueta sub = Etiqueta.tenue("Tus datos de contacto. El correo y el NIF no se pueden cambiar.");
        titulo.setAlignmentX(Component.LEFT_ALIGNMENT);
        sub.setAlignmentX(Component.LEFT_ALIGNMENT);
        cabecera.add(titulo);
        cabecera.add(sub);
        cabecera.add(Box.createVerticalStrut(14));
        add(cabecera, BorderLayout.NORTH);

        campoCorreo.setEnabled(false);
        campoNif.setEnabled(false);
        Tarjeta tarjeta = new Tarjeta(new BorderLayout(0, 12));
        JPanel campos = new JPanel();
        campos.setOpaque(false);
        campos.setLayout(new BoxLayout(campos, BoxLayout.Y_AXIS));
        campos.add(fila(campoNombre, campoApellidos));
        campos.add(fila(campoTelefono, campoDireccion));
        campos.add(fila(campoCorreo, campoNif));
        JPanel envol = new JPanel(new BorderLayout());
        envol.setOpaque(false);
        envol.add(campos, BorderLayout.NORTH);
        tarjeta.add(envol, BorderLayout.CENTER);

        Botones.primario(btnGuardar);
        JPanel pie = new JPanel(new FlowLayout(FlowLayout.RIGHT, 0, 0));
        pie.setOpaque(false);
        pie.add(btnGuardar);
        tarjeta.add(pie, BorderLayout.SOUTH);

        JPanel centro = new JPanel(new BorderLayout());
        centro.setOpaque(false);
        tarjeta.setMaximumSize(new Dimension(760, Integer.MAX_VALUE));
        centro.add(tarjeta, BorderLayout.NORTH);
        add(centro, BorderLayout.CENTER);

        btnGuardar.addActionListener(e -> guardar());
        for (CampoValidado c : new CampoValidado[] {campoNombre, campoApellidos, campoTelefono, campoDireccion}) {
            c.alEnter(this::guardar);
        }
    }

    private JComponent fila(CampoValidado izquierda, CampoValidado derecha) {
        JPanel f = new JPanel(new GridLayout(1, 2, 12, 0));
        f.setOpaque(false);
        f.add(izquierda);
        f.add(derecha);
        f.setAlignmentX(Component.LEFT_ALIGNMENT);
        f.setBorder(BorderFactory.createEmptyBorder(0, 0, 10, 0));
        return f;
    }

    @Override
    public void alMostrarse(Object parametro) {
        limpiarErrores();
        TareaAsync.ejecutar(this, "Cargando perfil...", controlador::obtenerPerfil, r -> {
            if (r.esFallo()) {
                Dialogos.error(this, r.mensaje());
                return;
            }
            Usuario u = r.valor();
            campoNombre.setTexto(u.getNombre());
            campoApellidos.setTexto(u.getApellidos());
            campoCorreo.setTexto(u.getEmail());
            campoNif.setTexto(u.getNif() == null ? "No indicado" : u.getNif());
            if (u instanceof Cliente c) {
                campoTelefono.setTexto(c.getTelefono());
                campoDireccion.setTexto(c.getDireccionPrincipal());
            }
        });
    }

    private void limpiarErrores() {
        for (CampoValidado c : new CampoValidado[] {campoNombre, campoApellidos, campoTelefono, campoDireccion}) {
            c.limpiar();
        }
    }

    private void guardar() {
        if (!btnGuardar.isEnabled()) {
            return;
        }
        limpiarErrores();
        String nombre = campoNombre.getTexto();
        String apellidos = campoApellidos.getTexto();
        String telefono = campoTelefono.getTexto();
        String direccion = campoDireccion.getTexto();
        btnGuardar.setEnabled(false);
        TareaAsync.ejecutar(this, "Guardando perfil...", () -> controlador.actualizarPerfil(nombre, apellidos,
            telefono, direccion.isBlank() ? null : direccion.trim(), null, null, null), r -> {
                btnGuardar.setEnabled(true);
                if (r.ok()) {
                    navegador.refrescarUsuario(r.valor());
                    Dialogos.exito(this, "Perfil actualizado.");
                    return;
                }
                if (!marcarErrores(r)) {
                    Dialogos.error(this, r.mensaje());
                }
            });
    }

    // Pinta de rojo el campo que ha fallado con el mensaje del servicio. Devuelve false si no es de ningún campo.
    private boolean marcarErrores(Resultado<Usuario> r) {
        boolean marcado = false;
        for (String campo : r.camposInvalidos()) {
            CampoValidado destino = switch (campo.toLowerCase()) {
                case "nombre" -> campoNombre;
                case "apellidos" -> campoApellidos;
                case "teléfono" -> campoTelefono;
                case "dirección principal" -> campoDireccion;
                default -> null;
            };
            if (destino != null) {
                destino.marcarError(r.mensaje());
                marcado = true;
            }
        }
        return marcado;
    }
}
