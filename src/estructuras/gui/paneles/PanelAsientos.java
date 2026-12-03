package estructuras.gui.paneles;

import estructuras.gui.Dinero;
import estructuras.gui.Tema;
import estructuras.modelo.Destino;
import estructuras.modelo.Grupo;
import estructuras.modelo.Ruta;
import estructuras.simulacion.Economia;
import estructuras.simulacion.Historia;
import estructuras.simulacion.ModuloAsientos;
import estructuras.simulacion.ModuloAsientos.ModeloAvion;
import estructuras.simulacion.ModuloDestinos;
import estructuras.simulacion.ModuloRutas;
import estructuras.simulacion.Simulador;
import java.awt.GridLayout;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JTextField;

/**
 * Panel del módulo de asientos, basado en la parte de Hanna Mesa: elegir el
 * modelo de avión y cuántas filas tiene cada clase (lujo, asistencia y
 * económica), con el total de filas y de asientos en el mismo lugar. También
 * se pone el precio del tiquete de cada clase (de eso depende cuántos se
 * venden) y se carga el combustible. En el modo historia, aquí se prepara el
 * avión de cada jornada.
 */
public class PanelAsientos extends PanelModulo {

    private static final int PASO_PRECIO = 100_000;
    private static final Grupo[] ZONAS = {Grupo.LUJO, Grupo.ASISTENCIA, Grupo.ECONOMICA};

    /** El módulo de asientos al que llaman los botones. */
    private final ModuloAsientos asientos;
    /** El catálogo de destinos: de ahí sale el destino del vuelo. */
    private final ModuloDestinos destinos;
    /** Las rutas: con escalas, el combustible alcanza si alcanza para el tramo más largo. */
    private final ModuloRutas rutas;
    /** El modo historia: mientras dura una jornada, su avión no se puede cambiar. */
    private final Historia historia;

    /**
     * Crea la pantalla de asientos con sus botones y su lienzo.
     *
     * @param simulador la simulación (de ella salen los módulos de asientos y de destinos)
     */
    public PanelAsientos(Simulador simulador) {
        super(simulador, "Asientos",
                "Arreglo dinámico: el mapa de asientos es una matriz a la que se le agregan o quitan filas.",
                new LienzoAsientos(simulador.getAsientos(), simulador.getDestinos(), simulador.getRutas()));

        asientos = simulador.getAsientos();
        destinos = simulador.getDestinos();
        rutas = simulador.getRutas();
        historia = simulador.getHistoria();

        agregarTitulo("Modelo de avión");
        for (ModeloAvion modelo : ModuloAsientos.MODELOS) {
            agregarBoton(modelo.nombre(), () -> {
                verificarAvionLibre();
                asientos.elegirModelo(modelo);
                mostrarMensaje(modelo.nombre() + ": " + modelo.filas() + " filas de " + modelo.columnas()
                        + " asientos (" + asientos.capacidad() + " en total) y, lleno, vuela hasta "
                        + Dinero.numero(Economia.alcanceKm(modelo)) + " km sin escalas. El tanque está vacío.");
            });
        }

        // Las filas, en un solo lugar: las de cada clase y el total (filas = asientos)
        agregarTitulo("Filas por clase");
        for (Grupo zona : ZONAS) {
            agregarContador(nombre(zona), () -> conModelo(asientos.filasEn(zona)), v -> cambiarFilas(zona, v),
                    () -> 1, v -> v + (v == 1 ? " fila" : " filas"));
        }
        agregarDato(() -> "<html>Total: <b>" + conModelo(asientos.filas()) + " filas</b> de " + asientos.columnas()
                + "<br>= <b>" + asientos.capacidad() + " asientos</b></html>");

        agregarTitulo("Precio del tiquete");
        for (Grupo zona : ZONAS) {
            agregarContador(nombre(zona), () -> asientos.getPrecio(zona), v -> {
                verificarAvionLibre();
                int quedo = asientos.cambiarPrecio(zona, v);
                mostrarVenta();
                return quedo;
            }, () -> PASO_PRECIO, Dinero::pesos);
        }
        agregarBoton("Escribir precios", this::escribirPrecios);
        agregarBoton("Precios de referencia", () -> {
            verificarAvionLibre();
            asientos.ponerPreciosDe(destinos.getDestino());
            mostrarVenta();
        });

        agregarTitulo("Combustible");
        agregarDato(() -> "1 litro = " + Dinero.pesos(Economia.PRECIO_LITRO));
        agregarContador("Cargado", () -> conModelo(asientos.getLitros()), v -> {
            verificarAvionLibre();
            int quedo = asientos.cargarCombustible(v);
            mostrarCombustible();
            return quedo;
        }, this::pasoCombustible, v -> Dinero.litros(v));
        agregarBoton("Cargar lo justo", () -> {
            verificarAvionLibre();
            int justo = litrosJustos();
            if (justo > asientos.getModelo().tanque()) {
                throw new IllegalStateException(noLlega(justo));
            }
            asientos.cargarCombustible(justo);
            mostrarCombustible();
        });

        agregarBotonHistoria("Confirmar y seguir →", () -> {
            historia.confirmarAvion();
            irA("Migración");
        });
        historia.alCambiar(() -> {
            if (historia.getEtapa() == Historia.Etapa.ASIENTOS) {
                double confianza = historia.factorConfianza();
                mostrarMensaje("Jornada " + historia.getNumero() + " a " + destinos.getDestino().ciudad()
                        + ": elige el avión, los precios y el combustible, y pulsa «Confirmar y seguir»."
                        + (confianza < 1 ? " Por el aterrizaje de emergencia de la jornada anterior, hoy se vende un "
                                + Math.round((1 - confianza) * 100) + " % menos." : ""));
            }
        });
        destinos.alCambiar(lienzo::repaint);
        rutas.alCambiar(lienzo::repaint);
    }

    /** En el modo historia, el avión no se cambia mientras dura su jornada. */
    private void verificarAvionLibre() {
        if (historia.avionBloqueado()) {
            throw new IllegalStateException("El avión de la jornada " + historia.getNumero()
                    + " ya está confirmado: se puede cambiar al empezar la siguiente");
        }
    }

    /**
     * − y + de las filas de una clase. La matriz crece o se achica siempre por
     * el final, y el módulo corre el límite de las zonas (ver agregarFila(Grupo)).
     */
    private int cambiarFilas(Grupo zona, int quiere) {
        verificarAvionLibre();
        int antes = conModelo(asientos.filasEn(zona));
        if (quiere > antes) {
            asientos.agregarFila(zona);
        } else if (quiere < antes) {
            asientos.borrarFila(zona);
        }
        mostrarMensaje(nombre(zona) + ": " + asientos.filasEn(zona) + (asientos.filasEn(zona) == 1 ? " fila" : " filas")
                + ". La matriz " + (quiere > antes ? "creció" : "se achicó") + " una fila al final y las zonas se"
                + " corrieron: " + asientos.filas() + " filas = " + asientos.capacidad() + " asientos.");
        return asientos.filasEn(zona);
    }

    /** Cuántos tiquetes se venden con los precios de ahora y cuánto entraría si viajan todos. */
    private void mostrarVenta() {
        Destino destino = destinos.getDestino();
        if (!asientos.hayModelo()) {
            mostrarMensaje("Precios: lujo " + Dinero.pesos(asientos.getPrecio(Grupo.LUJO)) + ", asistencia "
                    + Dinero.pesos(asientos.getPrecio(Grupo.ASISTENCIA)) + " y económica "
                    + Dinero.pesos(asientos.getPrecio(Grupo.ECONOMICA)) + ". Elige un avión para ver cuántos se venden.");
            return;
        }
        long ingresos = 0;
        for (Grupo zona : ZONAS) {
            ingresos += (long) asientos.vendidos(zona, destino) * asientos.getPrecio(zona);
        }
        mostrarMensaje("Con estos precios se venden " + asientos.vendidos(destino) + " de " + asientos.capacidad()
                + " tiquetes a " + destino.ciudad() + ": entrarían " + Dinero.corto(ingresos) + " si viajan todos.");
    }

    private void mostrarCombustible() {
        int justo = litrosJustos();
        int cargado = asientos.getLitros();
        boolean conEscalas = !ruta().esDirecta();
        String como = justo > asientos.getModelo().tanque() ? "con todos los que compraron, este avión no llega"
                + (conEscalas ? " ni con escalas" : "") + " (hacen falta " + Dinero.litros(justo) + ")"
                : cargado >= justo ? "alcanza, con la reserva" + (conEscalas ? ", para cada tramo (en cada escala se vuelve a llenar)" : "")
                : "no alcanza si viajan todos los que compraron (hacen falta " + Dinero.litros(justo)
                        + (conEscalas ? " para el tramo más largo" : "") + ")";
        mostrarMensaje("Combustible: " + Dinero.litros(cargado) + " (" + Dinero.corto((long) cargado * Economia.PRECIO_LITRO)
                + "): " + como + ".");
    }

    /**
     * Lo que hay que cargar para llegar con la reserva si viajan todos los que
     * compraron (con escalas, para el tramo más largo: en cada escala se vuelve a llenar).
     */
    private int litrosJustos() {
        if (!asientos.hayModelo()) {
            throw new IllegalStateException("Primero elige un modelo de avión");
        }
        Ruta r = ruta();
        return Economia.litrosNecesarios(asientos.getModelo(), r, asientos.vendidos(destinos.getDestino()), asientos.capacidad());
    }

    /** La ruta del vuelo; si el destino se quedó sin camino, un error que lo dice. */
    private Ruta ruta() {
        Ruta r = rutas.getRuta();
        if (r == null) {
            throw new IllegalStateException(rutas.sinCamino(destinos.getDestino()) + ": elige otro destino en Rutas");
        }
        return r;
    }

    private String noLlega(int justo) {
        Ruta r = ruta();
        int largo = r.tramoMasLargo();
        return "El " + asientos.getModelo().nombre() + " no llega a " + r.parada(largo + 1).ciudad()
                + (r.esDirecta() ? "" : " desde " + r.parada(largo).ciudad() + " (el tramo más largo)") + ": necesita "
                + Dinero.litros(justo) + " y le caben " + Dinero.litros(asientos.getModelo().tanque())
                + ". Elige un avión más grande o sube los precios";
    }

    /** − y + del combustible: un 2 % del tanque, redondeado a 100 litros. */
    private int pasoCombustible() {
        return asientos.hayModelo() ? Math.max(100, asientos.getModelo().tanque() / 5000 * 100) : 1000;
    }

    /** Pide los tres precios en un formulario y los pone. */
    private void escribirPrecios() {
        verificarAvionLibre();
        JTextField[] campos = new JTextField[ZONAS.length];
        JPanel formulario = new JPanel(new GridLayout(ZONAS.length, 2, 8, 6));
        for (int i = 0; i < ZONAS.length; i++) {
            JLabel etiqueta = new JLabel(nombre(ZONAS[i]) + ":");
            etiqueta.setFont(Tema.NORMAL);
            campos[i] = new JTextField(Dinero.pesos(asientos.getPrecio(ZONAS[i])), 12);
            campos[i].setFont(Tema.NORMAL);
            formulario.add(etiqueta);
            formulario.add(campos[i]);
        }
        int respuesta = JOptionPane.showConfirmDialog(this, formulario, "Precio del tiquete por clase",
                JOptionPane.OK_CANCEL_OPTION, JOptionPane.PLAIN_MESSAGE);
        if (respuesta != JOptionPane.OK_OPTION) {
            return; // canceló
        }
        int[] leidos = new int[ZONAS.length];
        for (int i = 0; i < ZONAS.length; i++) {
            leidos[i] = (int) Math.min(Integer.MAX_VALUE, Math.round(leerPrecio(campos[i].getText())));
        }
        for (int i = 0; i < ZONAS.length; i++) {
            asientos.cambiarPrecio(ZONAS[i], leidos[i]);
        }
        mostrarVenta();
    }

    /** Lanza un error (que el contador muestra como "-") si todavía no hay modelo. */
    private int conModelo(int valor) {
        if (!asientos.hayModelo()) {
            throw new IllegalStateException("Primero elige un modelo de avión");
        }
        return valor;
    }

    private static String nombre(Grupo zona) {
        return switch (zona) {
            case LUJO -> "Lujo";
            case ASISTENCIA -> "Asistencia";
            case ECONOMICA -> "Económica";
        };
    }

    /**
     * Convierte lo que escribió el usuario en un número. Acepta "250000",
     * "250.000" (puntos de miles), "1.250.000,50" y "99.5".
     */
    private static double leerPrecio(String texto) {
        String limpio = texto.trim().replace("$", "").replace(" ", "");
        if (limpio.matches("\\d{1,3}(\\.\\d{3})+(,\\d+)?")) {
            limpio = limpio.replace(".", "").replace(",", ".");
        } else {
            limpio = limpio.replace(",", ".");
        }
        try {
            return Double.parseDouble(limpio);
        } catch (NumberFormatException e) {
            throw new IllegalArgumentException("Valor inválido: escribe solo el número, por ejemplo 250000");
        }
    }

    /**
     * Formatea un valor en pesos colombianos, por ejemplo "$250.000" o "$99,50".
     *
     * @param valor el valor
     * @return el texto con el signo de pesos y los separadores de miles
     */
    static String pesos(double valor) {
        return Dinero.pesos(valor);
    }
}
