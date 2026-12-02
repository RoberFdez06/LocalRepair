package com.localrepair.util;

import com.localrepair.enums.NivelUrgencia;
import java.util.ArrayList;
import java.util.List;

// Cuentas de demostración en un solo sitio. DatosDemo las crea con --seed y el inicio de sesión las
// enseña en sus desplegables. Todas usan la contraseña DatosDemo.CLAVE_DEMO.
// Zonas: 417 es el Bajo Guadalquivir y 410 es Sevilla capital. Cada zona tiene un técnico de cada categoría.
public final class CatalogoDemo {

    // Una cuenta para los desplegables del inicio de sesión. detalle es la línea pequeña: oficio y zona.
    public record Cuenta(String nombre, String email, String detalle) {
    }

    public record Tecnico(String nombre, String apellidos, String email, String nif, String telefono,
                          String tarifa, int radioKm, String codigoPostal, String categoria, String licencia) {
    }

    public record Averia(String categoria, String titulo, String descripcion, NivelUrgencia urgencia) {
    }

    public record Cliente(String nombre, String apellidos, String email, String nif, String telefono,
                          String aliasVivienda, String direccion, String codigoPostal, String poblacion,
                          List<Averia> averias) {
    }

    // Técnicos que se añaden a los tres de siempre para completar las 6 categorías en cada zona.
    public static final List<Tecnico> TECNICOS_NUEVOS = List.of(
        tecnico("Antonio", "Vega Ruiz", 4, 50000004, "644100004", "36.00", "41740", "Cerrajería", "CER-0004"),
        tecnico("Rocío", "Morales Cano", 5, 50000005, "644100005", "42.00", "41720", "Climatización", "CLI-0005"),
        tecnico("Francisco", "Ortega Gil", 6, 50000006, "644100006", "34.00", "41730", "Albañilería", "ALB-0006"),
        tecnico("Isabel", "Navarro Prieto", 7, 50000007, "644100007", "30.00", "41749", "Pintura", "PIN-0007"),
        tecnico("Carlos", "Romero Díaz", 8, 50000008, "644100008", "39.00", "41005", "Electricidad", "ELE-0008"),
        tecnico("Pilar", "Jiménez Ramos", 9, 50000009, "644100009", "37.00", "41011", "Cerrajería", "CER-0009"),
        tecnico("David", "Molina Serrano", 10, 50000010, "644100010", "44.00", "41010", "Climatización",
            "CLI-0010"),
        tecnico("Laura", "Castro Herrera", 11, 50000011, "644100011", "33.00", "41005", "Albañilería",
            "ALB-0011"),
        tecnico("Miguel", "Ruiz Delgado", 12, 50000012, "644100012", "31.00", "41011", "Pintura", "PIN-0012"));

    // Clientes nuevos: dos por zona, cada uno con dos averías abiertas de categorías distintas.
    public static final List<Cliente> CLIENTES_NUEVOS = List.of(
        new Cliente("Pedro", "Sánchez Lora", "cliente4@localrepair.es", dni(60000004), "655200004",
            "Casa Lebrija", "C/ Tetuán 7", "41740", "Lebrija", List.of(
                new Averia("Cerrajería", "La cerradura de la puerta no abre",
                    "La llave entra pero no gira. Estoy fuera de casa y no puedo entrar.", NivelUrgencia.EMERGENCIA),
                new Averia("Climatización", "El aire acondicionado no enfría",
                    "El aparato del salón enciende y hace ruido pero sale aire caliente.",
                    NivelUrgencia.URGENTE_24H))),
        new Cliente("Elena", "Muñoz Vidal", "cliente5@localrepair.es", dni(60000005), "655200005",
            "Piso Utrera", "Av. María Auxiliadora 18", "41710", "Utrera", List.of(
                new Averia("Pintura", "Pintar el salón con manchas de humedad",
                    "Hay manchas negras en la pared del salón. Quiero tratarlas y pintar la sala entera.",
                    NivelUrgencia.NORMAL),
                new Averia("Albañilería", "Grieta en el tabique del pasillo",
                    "Ha salido una grieta larga en el tabique del pasillo y cada semana es más ancha.",
                    NivelUrgencia.NORMAL))),
        new Cliente("Javier", "Herrero Campos", "cliente6@localrepair.es", dni(60000006), "655200006",
            "Piso Nervión", "C/ Eduardo Dato 40", "41005", "Sevilla", List.of(
                new Averia("Electricidad", "Enchufes del dormitorio sin corriente",
                    "Ningún enchufe del dormitorio funciona. El resto de la casa tiene luz.",
                    NivelUrgencia.URGENTE_24H),
                new Averia("Fontanería", "La cisterna no para de cargar",
                    "La cisterna del baño se queda cargando todo el rato y se oye el agua.",
                    NivelUrgencia.NORMAL))),
        new Cliente("Marta", "Iglesias Soler", "cliente7@localrepair.es", dni(60000007), "655200007",
            "Piso Los Remedios", "C/ Asunción 60", "41011", "Sevilla", List.of(
                new Averia("Climatización", "La caldera no enciende",
                    "La caldera de gas da error al encender y no hay agua caliente ni calefacción.",
                    NivelUrgencia.URGENTE_24H),
                new Averia("Cerrajería", "Cambiar el bombín tras perder las llaves",
                    "He perdido un juego de llaves y quiero cambiar el bombín de la puerta de entrada.",
                    NivelUrgencia.NORMAL))));

    private CatalogoDemo() {
    }

    // Profesionales para el desplegable: los tres de siempre y los nuevos.
    public static List<Cuenta> profesionales() {
        List<Cuenta> cuentas = new ArrayList<>(List.of(
            new Cuenta("Juan Pérez", "profesional@localrepair.es", "Fontanería · Zona 417"),
            new Cuenta("Sofía Ruiz", "profesional3@localrepair.es", "Electricidad · Zona 417"),
            new Cuenta("Manuel Gómez", "profesional2@localrepair.es", "Fontanería · Zona 410")));
        for (Tecnico t : TECNICOS_NUEVOS) {
            cuentas.add(new Cuenta(t.nombre() + " " + primerApellido(t.apellidos()), t.email(),
                t.categoria() + " · Zona " + t.codigoPostal().substring(0, 3)));
        }
        return cuentas;
    }

    // Clientes para el desplegable: los tres de siempre y los nuevos.
    public static List<Cuenta> clientes() {
        List<Cuenta> cuentas = new ArrayList<>(List.of(
            new Cuenta("Roberto Fernández", "cliente@localrepair.es", "2 averías · Zona 417"),
            new Cuenta("Ana Torres", "cliente2@localrepair.es", "1 avería · Zona 410"),
            new Cuenta("Carmen Díaz", "cliente3@localrepair.es", "Trabajos ya pagados · Varias zonas")));
        for (Cliente c : CLIENTES_NUEVOS) {
            cuentas.add(new Cuenta(c.nombre() + " " + primerApellido(c.apellidos()), c.email(),
                c.averias().size() + " averías · Zona " + c.codigoPostal().substring(0, 3)));
        }
        return cuentas;
    }

    // DNI inventado con la letra de control correcta.
    static String dni(int numero) {
        return String.format("%08d", numero) + "TRWAGMYFPDXBNJZSQVHLCKE".charAt(numero % 23);
    }

    private static Tecnico tecnico(String nombre, String apellidos, int numero, int nif, String telefono,
                                   String tarifa, String cp, String categoria, String licencia) {
        return new Tecnico(nombre, apellidos, "profesional" + numero + "@localrepair.es", dni(nif), telefono,
            tarifa, 25, cp, categoria, licencia);
    }

    private static String primerApellido(String apellidos) {
        int espacio = apellidos.indexOf(' ');
        return espacio < 0 ? apellidos : apellidos.substring(0, espacio);
    }
}
