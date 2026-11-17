package estructuras.gui.paneles;

import estructuras.datos.Arreglo;
import estructuras.gui.Tema;
import estructuras.modelo.Destino;
import estructuras.modelo.Pais;
import estructuras.simulacion.Historia;
import estructuras.simulacion.ModuloDestinos;
import estructuras.simulacion.Simulador;
import java.awt.GridLayout;
import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JTextField;

/**
 * Panel del catálogo de destinos (árbol n-ario sobre un mapa): se hace clic
 * en un país para acercarse, y en uno de sus aeropuertos para elegirlo como
 * destino del vuelo. También se busca un destino por su nombre, y en el modo
 * libre se agregan y se borran aeropuertos.
 *
 * En el modo historia, aquí empieza cada jornada: se elige el destino y
 * «Elegir y seguir» lleva a Asientos.
 */
public class PanelDestinos extends PanelModulo {

    /** El catálogo de destinos al que llaman los botones. */
    private final ModuloDestinos destinos;
    /** El modo historia: el destino solo se cambia en la etapa de destino. */
    private final Historia historia;
    /** El lienzo, para acercarse a los países y resaltar los destinos. */
    private final LienzoDestinos dibujo;

    /**
     * Crea la pantalla de destinos con sus botones y su lienzo.
     *
     * @param simulador la simulación (de ella salen el catálogo, los asientos y la historia)
     */
    public PanelDestinos(Simulador simulador) {
        super(simulador, "Destinos",
                "Árbol n-ario: los destinos se dividen en países y cada país tiene sus aeropuertos. Haz clic en un país para acercarte.",
                new LienzoDestinos(simulador.getDestinos()));

        destinos = simulador.getDestinos();
        historia = simulador.getHistoria();
        dibujo = (LienzoDestinos) lienzo;

        agregarTitulo("Destino");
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

        soloEnModoLibre(() -> {
            agregarTitulo("Catálogo");
            agregarBoton("Agregar aeropuerto", this::agregarAeropuerto);
            agregarBoton("Borrar aeropuerto", () -> {
                String ciudad = JOptionPane.showInputDialog(this, "Ciudad que se borra:", "Borrar aeropuerto",
                        JOptionPane.QUESTION_MESSAGE);
                if (ciudad == null || ciudad.isBlank()) {
                    return;
                }
                Destino borrado = destinos.borrar(ciudad.trim());
                dibujo.limpiar();
                mostrarMensaje("Se borró " + borrado + " de " + borrado.pais() + ": ahora " + borrado.pais() + " tiene "
                        + destinos.aeropuertosDe(destinos.buscarPais(borrado.pais())).longitud() + " aeropuertos y el"
                        + " catálogo, " + destinos.cantidadAeropuertos() + ".");
            });
        });

        agregarBotonHistoria("Elegir y seguir →", () -> {
            historia.confirmarDestino();
            irA("Pista");
        });
        dibujo.alHacerClic(
                p -> mostrarMensaje(p.nombre() + " tiene " + destinos.aeropuertosDe(p).longitud()
                        + " aeropuertos: son sus hijos en el árbol. Haz clic en uno para volar allá."),
                d -> ejecutar(() -> elegir(d, "")),
                this::mostrarPaises);
        historia.alCambiar(() -> {
            if (historia.getEtapa() == Historia.Etapa.DESTINO) {
                dibujo.limpiar();
                mostrarMensaje("Jornada " + historia.getNumero() + " de " + Historia.JORNADAS + ": elige a dónde va el vuelo"
                        + " (un país y luego su aeropuerto) y pulsa «Elegir y seguir».");
            }
        });
    }

    private void mostrarPaises() {
        mostrarMensaje("«Destinos» es la raíz del árbol: sus hijos son los " + destinos.paises().longitud()
                + " países disponibles, y de cada país cuelgan sus aeropuertos.");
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
        elegir(d, "Se encontró en " + destinos.pasosEnElIndice(ciudad) + " pasos del índice. ");
    }

    /** Deja un aeropuerto como destino del vuelo, si se puede cambiar ahora. */
    private void elegir(Destino d, String antes) {
        if (historia.destinoBloqueado()) {
            mostrarMensaje(antes + d + " está en " + d.pais() + ". El destino de hoy ya está elegido: "
                    + destinos.getDestino().ciudad() + ".");
            return;
        }
        destinos.elegirDestino(d.ciudad());
        simulador.getAsientos().ponerPreciosDe(d);
        mostrarMensaje(antes + d + " (Destinos → " + d.pais() + " → " + d.ciudad() + ") es ahora el destino del vuelo,"
                + " con sus precios de referencia.");
    }

    /** Pide los datos de un aeropuerto nuevo y lo cuelga de su país. */
    private void agregarAeropuerto() {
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
        JPanel formulario = new JPanel(new GridLayout(4, 2, 8, 6));
        agregarFila(formulario, "País", pais);
        agregarFila(formulario, "Ciudad", ciudad);
        agregarFila(formulario, "Código del aeropuerto", codigo);
        agregarFila(formulario, "Distancia desde Bogotá (km)", km);
        int respuesta = JOptionPane.showConfirmDialog(this, formulario, "Agregar aeropuerto", JOptionPane.OK_CANCEL_OPTION,
                JOptionPane.PLAIN_MESSAGE);
        if (respuesta != JOptionPane.OK_OPTION) {
            return; // canceló
        }
        int distancia;
        try {
            distancia = Integer.parseInt(km.getText().trim().replace(".", ""));
        } catch (NumberFormatException e) {
            throw new IllegalArgumentException("Valor inválido: la distancia va en kilómetros, por ejemplo 2430");
        }
        Pais elegido = paises.obtener(pais.getSelectedIndex());
        // Como no se sabe dónde queda, se pone cerca del centro del país, corrido según cuántos aeropuertos tiene
        int ya = destinos.aeropuertosDe(elegido).longitud();
        double angulo = ya * 2.4;
        Destino nuevo = new Destino(ciudad.getText(), codigo.getText(), elegido.nombre(), distancia,
                elegido.latitud() + 1.5 * Math.sin(angulo), elegido.longitud() + 1.5 * Math.cos(angulo));
        destinos.agregar(nuevo);
        dibujo.resaltar(destinos.buscar(nuevo.ciudad()));
        mostrarMensaje("Se agregó " + nuevo + " como hijo de " + elegido.nombre() + ": ahora tiene " + (ya + 1)
                + " aeropuertos.");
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
