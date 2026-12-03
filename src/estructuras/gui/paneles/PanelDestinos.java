package estructuras.gui.paneles;

import estructuras.datos.Arreglo;
import estructuras.gui.Dinero;
import estructuras.gui.Tema;
import estructuras.modelo.Destino;
import estructuras.modelo.Pais;
import estructuras.simulacion.Historia;
import estructuras.simulacion.ModuloDestinos;
import estructuras.simulacion.ModuloRutas;
import estructuras.simulacion.Simulador;
import java.awt.GridLayout;
import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JTextField;

/**
 * Panel del catálogo de destinos (árbol n-ario sobre un mapa): se hace clic
 * en un país para acercarse y en uno de sus aeropuertos para ver sus datos;
 * se busca un destino por su nombre (en el índice), y se agregan y se borran
 * aeropuertos. El destino del vuelo ya no se elige aquí sino en Rutas, con el
 * grafo; un aeropuerto nuevo queda unido allá con sus rutas.
 *
 * En el modo historia, el catálogo solo se cambia mientras se elige el
 * destino de la jornada (antes, el índice puede estar averiado; después, el
 * vuelo ya tiene su ruta).
 */
public class PanelDestinos extends PanelModulo {

    /** El catálogo de destinos al que llaman los botones. */
    private final ModuloDestinos destinos;
    /** Las rutas: un aeropuerto se borra por ahí, para no dejar al destino sin camino. */
    private final ModuloRutas rutas;
    /** El modo historia: el catálogo solo se cambia en la etapa de destino. */
    private final Historia historia;
    /** El lienzo, para acercarse a los países y resaltar los destinos. */
    private final LienzoDestinos dibujo;

    /**
     * Crea la pantalla de destinos con sus botones y su lienzo.
     *
     * @param simulador la simulación (de ella salen el catálogo, las rutas y la historia)
     */
    public PanelDestinos(Simulador simulador) {
        super(simulador, "Destinos",
                "Árbol n-ario: el catálogo se divide en países y cada país tiene sus aeropuertos. Haz clic en un país para acercarte.",
                new LienzoDestinos(simulador.getDestinos()));

        destinos = simulador.getDestinos();
        rutas = simulador.getRutas();
        historia = simulador.getHistoria();
        dibujo = (LienzoDestinos) lienzo;

        agregarTitulo("Buscar");
        agregarBoton("Buscar destino", () -> {
            String ciudad = JOptionPane.showInputDialog(this, "Ciudad (con o sin tildes):", "Buscar destino",
                    JOptionPane.QUESTION_MESSAGE);
            if (ciudad != null && !ciudad.isBlank()) {
                buscar(ciudad.trim());
            }
        });
        agregarBoton("Ver todos los países", () -> {
            dibujo.volverATodos();
            mostrarPaises();
        });

        agregarTitulo("Catálogo");
        agregarBoton("Agregar aeropuerto", this::agregarAeropuerto);
        agregarBoton("Borrar aeropuerto", () -> {
            verificarCatalogoLibre();
            String ciudad = JOptionPane.showInputDialog(this, "Ciudad que se borra:", "Borrar aeropuerto",
                    JOptionPane.QUESTION_MESSAGE);
            if (ciudad == null || ciudad.isBlank()) {
                return;
            }
            Destino borrado = rutas.borrarAeropuerto(ciudad.trim());
            dibujo.limpiar();
            mostrarMensaje("Se borró " + borrado + " de " + borrado.pais() + ", con sus rutas: ahora " + borrado.pais()
                    + " tiene " + destinos.aeropuertosDe(destinos.buscarPais(borrado.pais())).longitud()
                    + " aeropuertos y el catálogo, " + destinos.cantidadAeropuertos() + ".");
        });
        agregarDato(() -> "<html>El destino del vuelo se elige en <b>Rutas</b>.</html>");

        agregarBotonHistoria("Ir a Rutas →", () -> irA("Rutas"));
        dibujo.alHacerClic(
                p -> mostrarMensaje(p.nombre() + " tiene " + destinos.aeropuertosDe(p).longitud()
                        + " aeropuertos: son sus hijos en el árbol. Haz clic en uno para ver sus datos."),
                d -> mostrarMensaje(datos(d)),
                this::mostrarPaises);
        historia.alCambiar(() -> {
            if (historia.getEtapa() == Historia.Etapa.DESTINO) {
                dibujo.limpiar();
            }
        });
    }

    private void mostrarPaises() {
        mostrarMensaje("«Destinos» es la raíz del árbol: sus hijos son los " + destinos.paises().longitud()
                + " países disponibles, y de cada país cuelgan sus aeropuertos.");
    }

    /** Lo que se sabe de un aeropuerto: su lugar en el árbol, su distancia y cómo se llega en el grafo de rutas. */
    private String datos(Destino d) {
        var ruta = rutas.rutaA(d);
        return d + ": Destinos → " + d.pais() + " → " + d.ciudad() + ", a " + Dinero.numero(d.distanciaKm())
                + " km de Bogotá en línea recta. " + (ruta == null ? "Hoy no hay cómo llegar (sus rutas están cerradas)."
                : "En Rutas: " + ruta + ", " + Dinero.decimal(ruta.horasTotales()) + " h.");
    }

    /** Busca una ciudad por su nombre (en el índice) y la muestra en el mapa y en el árbol. */
    private void buscar(String ciudad) {
        Destino d = destinos.buscar(ciudad);
        if (d == null) {
            mostrarError("«" + ciudad + "» no está en el catálogo (el índice lo revisó en "
                    + destinos.pasosEnElIndice(ciudad) + " pasos).");
            return;
        }
        dibujo.resaltar(d);
        mostrarMensaje("Se encontró en " + destinos.pasosEnElIndice(ciudad) + " pasos del índice. " + datos(d));
    }

    /** En el modo historia, el catálogo solo se cambia mientras se elige el destino. */
    private void verificarCatalogoLibre() {
        if (historia.catalogoBloqueado()) {
            throw new IllegalStateException("En la historia, el catálogo solo se cambia mientras se elige el destino de la "
                    + "jornada (ahora: " + historia.pendiente().substring(0, 1).toLowerCase() + historia.pendiente().substring(1) + ")");
        }
    }

    /**
     * Pide los datos de un aeropuerto nuevo y lo cuelga de su país. La
     * distancia y las coordenadas son opcionales, pero hace falta una de las
     * dos: sin distancia, se calcula desde las coordenadas; sin coordenadas, el
     * aeropuerto se ubica cerca del centro de su país.
     */
    private void agregarAeropuerto() {
        verificarCatalogoLibre();
        Arreglo<Pais> paises = destinos.paises();
        String[] nombres = new String[paises.longitud()];
        for (int i = 0; i < nombres.length; i++) {
            nombres[i] = paises.obtener(i).nombre();
        }
        JComboBox<String> pais = new JComboBox<>(nombres);
        pais.setFont(Tema.NORMAL);
        JTextField ciudad = campo();
        JTextField codigo = campo();
        JTextField km = campo();
        JTextField latitud = campo();
        JTextField longitud = campo();
        JPanel formulario = new JPanel(new GridLayout(6, 2, 8, 6));
        agregarFila(formulario, "País", pais);
        agregarFila(formulario, "Ciudad", ciudad);
        agregarFila(formulario, "Código del aeropuerto (3 letras)", codigo);
        agregarFila(formulario, "Distancia desde Bogotá (km)", km);
        agregarFila(formulario, "Latitud (opcional, ej. 7,13)", latitud);
        agregarFila(formulario, "Longitud (opcional, ej. -73,18)", longitud);
        int respuesta = JOptionPane.showConfirmDialog(this, formulario, "Agregar aeropuerto", JOptionPane.OK_CANCEL_OPTION,
                JOptionPane.PLAIN_MESSAGE);
        if (respuesta != JOptionPane.OK_OPTION) {
            return; // canceló
        }
        if (ciudad.getText().isBlank()) {
            throw new IllegalArgumentException("Falta el nombre de la ciudad");
        }
        String elCodigo = codigo.getText().trim().toUpperCase();
        if (!elCodigo.matches("[A-Z0-9]{3}")) {
            throw new IllegalArgumentException("El código del aeropuerto son 3 letras, por ejemplo BGA");
        }
        Pais elegido = paises.obtener(pais.getSelectedIndex());
        boolean conCoordenadas = !latitud.getText().isBlank() || !longitud.getText().isBlank();
        double lat;
        double lon;
        if (conCoordenadas) {
            lat = leerGrados(latitud.getText(), 90, "latitud");
            lon = leerGrados(longitud.getText(), 180, "longitud");
        } else {
            // Como no se sabe dónde queda, se pone cerca del centro del país, corrido según cuántos aeropuertos tiene
            double angulo = destinos.aeropuertosDe(elegido).longitud() * 2.4;
            lat = elegido.latitud() + 1.5 * Math.sin(angulo);
            lon = elegido.longitud() + 1.5 * Math.cos(angulo);
        }
        int distancia;
        if (km.getText().isBlank()) {
            if (!conCoordenadas) {
                throw new IllegalArgumentException("Pon la distancia desde Bogotá o las coordenadas (con ellas se calcula)");
            }
            distancia = ModuloRutas.ORIGEN.kmHasta(new Destino("x", "", "", 0, lat, lon));
        } else {
            try {
                distancia = Integer.parseInt(km.getText().trim().replace(".", "").replace(" ", ""));
            } catch (NumberFormatException e) {
                throw new IllegalArgumentException("Valor inválido: la distancia va en kilómetros, por ejemplo 2430");
            }
        }
        Destino nuevo = new Destino(ciudad.getText(), elCodigo, elegido.nombre(), distancia, lat, lon);
        destinos.agregar(nuevo);
        Destino agregado = destinos.buscar(nuevo.ciudad());
        dibujo.resaltar(agregado);
        mostrarMensaje("Se agregó " + agregado + " como hijo de " + elegido.nombre() + " (" + Dinero.numero(distancia)
                + " km de Bogotá). En Rutas queda unido con " + vecinos(agregado) + ".");
    }

    private String vecinos(Destino d) {
        Arreglo<Destino> v = rutas.getGrafo().vecinos(d);
        StringBuilder sb = new StringBuilder();
        for (int k = 0; k < v.longitud(); k++) {
            sb.append(k == 0 ? "" : k == v.longitud() - 1 ? " y " : ", ").append(v.obtener(k).ciudad());
        }
        return sb.length() == 0 ? "nadie" : sb.toString();
    }

    private static double leerGrados(String texto, double limite, String que) {
        try {
            double v = Double.parseDouble(texto.trim().replace(",", "."));
            if (Math.abs(v) > limite) {
                throw new IllegalArgumentException("La " + que + " va de -" + (int) limite + " a " + (int) limite);
            }
            return v;
        } catch (NumberFormatException e) {
            throw new IllegalArgumentException("Valor inválido en la " + que + ": escribe los grados, por ejemplo -73,18");
        }
    }

    private static JTextField campo() {
        JTextField campo = new JTextField(14);
        campo.setFont(Tema.NORMAL);
        return campo;
    }

    private static void agregarFila(JPanel formulario, String texto, java.awt.Component campo) {
        JLabel etiqueta = new JLabel(texto + ":");
        etiqueta.setFont(Tema.NORMAL);
        formulario.add(etiqueta);
        formulario.add(campo);
    }
}
