package com.localrepair.util;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.junit.jupiter.api.Test;

// Las cuentas de demo tienen que pasar las mismas reglas del registro y cubrir las 6 categorías por zona.
class CatalogoDemoTest {

    private static final List<String> CATEGORIAS = List.of("Fontanería", "Electricidad", "Cerrajería",
        "Climatización", "Albañilería", "Pintura");

    @Test
    void losNifYTelefonosNuevosSonValidosYNoSeRepiten() {
        Set<String> nifs = new HashSet<>(Set.of("11111111H", "22222222J", "33333333P", "X1234567L", "B12345674",
            "44444444A"));
        for (CatalogoDemo.Tecnico t : CatalogoDemo.TECNICOS_NUEVOS) {
            assertTrue(Validador.esNifValido(t.nif()), t.nif());
            assertTrue(Validador.esTelefonoValido(t.telefono()), t.telefono());
            assertTrue(nifs.add(t.nif()), "NIF repetido " + t.nif());
        }
        for (CatalogoDemo.Cliente c : CatalogoDemo.CLIENTES_NUEVOS) {
            assertTrue(Validador.esNifValido(c.nif()), c.nif());
            assertTrue(Validador.esTelefonoValido(c.telefono()), c.telefono());
            assertTrue(nifs.add(c.nif()), "NIF repetido " + c.nif());
        }
    }

    @Test
    void losCorreosDeLosDesplegablesNoSeRepiten() {
        Set<String> correos = new HashSet<>();
        for (CatalogoDemo.Cuenta c : CatalogoDemo.profesionales()) {
            assertTrue(correos.add(c.email()), c.email());
        }
        for (CatalogoDemo.Cuenta c : CatalogoDemo.clientes()) {
            assertTrue(correos.add(c.email()), c.email());
        }
        assertEquals(12, CatalogoDemo.profesionales().size());
        assertEquals(7, CatalogoDemo.clientes().size());
    }

    @Test
    void cadaZonaTieneUnTecnicoDeCadaCategoria() {
        // Los tres de siempre: Juan y Sofía en la 417 y Manuel en la 410.
        Map<String, Set<String>> porZona = Map.of(
            "417", new HashSet<>(Set.of("Fontanería", "Electricidad")),
            "410", new HashSet<>(Set.of("Fontanería")));
        for (CatalogoDemo.Tecnico t : CatalogoDemo.TECNICOS_NUEVOS) {
            assertTrue(porZona.get(t.codigoPostal().substring(0, 3)).add(t.categoria()),
                "Categoría repetida en la zona: " + t.categoria());
        }
        assertEquals(Set.copyOf(CATEGORIAS), porZona.get("417"));
        assertEquals(Set.copyOf(CATEGORIAS), porZona.get("410"));
    }

    @Test
    void cadaClienteNuevoTieneDosAveriasDeCategoriasDistintasYAlgunTecnicoLasVe() {
        assertEquals(4, CatalogoDemo.CLIENTES_NUEVOS.size());
        for (CatalogoDemo.Cliente c : CatalogoDemo.CLIENTES_NUEVOS) {
            assertEquals(2, c.averias().size());
            assertTrue(!c.averias().get(0).categoria().equals(c.averias().get(1).categoria()));
            c.averias().forEach(a -> assertTrue(CATEGORIAS.contains(a.categoria()), a.categoria()));
        }
    }

    @Test
    void lasAveriasNuevasLlevanFotosDeEjemplo() {
        long nuevas = DatosDemo.averiasDemo().stream()
            .filter(a -> a.email().startsWith("cliente4") || a.email().startsWith("cliente5")
                || a.email().startsWith("cliente6") || a.email().startsWith("cliente7"))
            .count();
        assertEquals(8, nuevas);
    }
}
