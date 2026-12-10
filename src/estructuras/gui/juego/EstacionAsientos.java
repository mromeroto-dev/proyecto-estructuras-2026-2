package estructuras.gui.juego;

import estructuras.datos.Arreglo;
import estructuras.gui.Dinero;
import estructuras.gui.Tema;
import estructuras.gui.paneles.LienzoAsientos;
import estructuras.modelo.Destino;
import estructuras.modelo.Grupo;
import estructuras.modelo.Ruta;
import estructuras.simulacion.Economia;
import estructuras.simulacion.Flota;
import estructuras.simulacion.Historia.Etapa;
import estructuras.simulacion.ModuloAsientos;
import estructuras.simulacion.ModuloAsientos.ModeloAvion;
import java.awt.Rectangle;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;

/**
 * El puesto de los asientos (matriz dinámica): se elige el avión, las filas de
 * cada clase, los precios y el combustible, y se confirma. Con el avión que
 * quedó del ciclo anterior basta revisar los precios y el combustible.
 */
final class EstacionAsientos extends Estacion {

    private static final Grupo[] ZONAS = {Grupo.LUJO, Grupo.ASISTENCIA, Grupo.ECONOMICA};

    private final ModuloAsientos asientos;
    private final LienzoAsientos dibujo;
    private BotonJuego primerModelo;
    private BotonJuego ultimoModelo;

    EstacionAsientos(PantallaJuego juego) {
        super(juego, Etapa.ASIENTOS, new LienzoAsientos(juego.getSimulador().getAsientos(), juego.getSimulador().getDestinos(),
                juego.getSimulador().getRutas(), "Elige un avión a la derecha"));
        asientos = simulador.getAsientos();
        dibujo = (LienzoAsientos) lienzo;

        titulo("Avión");
        for (ModeloAvion modelo : ModuloAsientos.MODELOS) {
            boolean disponible = asientos.getFlota().disponible(modelo);
            BotonJuego b = boton(modelo.nombre(), disponible ? Tema.PUESTO_ASIENTOS : Tema.PUESTO_BLOQUEADO, () -> elegir(modelo));
            if (!disponible) {
                b.setIcono("candado");
                b.setToolTipText("Se desbloquea con el final «" + Flota.llaveDe(modelo).getTitulo() + "»");
            }
            b.addMouseListener(new MouseAdapter() {
                @Override
                public void mouseEntered(MouseEvent e) {
                    if (disponible) {
                        dibujo.setVistaPrevia(modelo.nombre());
                    }
                }

                @Override
                public void mouseExited(MouseEvent e) {
                    dibujo.setVistaPrevia(null);
                }
            });
            primerModelo = primerModelo == null ? b : primerModelo;
            ultimoModelo = b;
        }
        // En la portada sale al azar uno de los aviones que ya se pueden usar (los bloqueados no se adelantan)
        Arreglo<ModeloAvion> suyos = asientos.getFlota().disponibles();
        String[] nombres = new String[suyos.longitud()];
        for (int i = 0; i < nombres.length; i++) {
            nombres[i] = suyos.obtener(i).nombre();
        }
        dibujo.setAvionesDePortada(nombres);
        titulo("Combustible");
        dato(this::minimo);
        contador("Cargado", () -> conModelo(asientos.getLitros()), v -> {
            int quedo = asientos.cargarCombustible(v);
            decirCombustible();
            return quedo;
        }, this::pasoCombustible, v -> Dinero.litros(v));
        boton("Cargar lo justo", Tema.PUESTO_RUTAS, () -> {
            int justo = litrosJustos();
            if (justo > asientos.getModelo().tanque()) {
                throw new IllegalStateException("El " + asientos.getModelo().nombre() + " no llega: necesita "
                        + Dinero.litros(justo) + " y le caben " + Dinero.litros(asientos.getModelo().tanque())
                        + ". " + Economia.consejoNoLlega(asientos.getModelo(), simulador.getRutas().getRuta()));
            }
            asientos.cargarCombustible(justo);
            decirCombustible();
        });
        titulo("Precio del tiquete");
        for (Grupo zona : ZONAS) {
            contador(nombre(zona), () -> asientos.getPrecio(zona), v -> {
                int quedo = asientos.cambiarPrecio(zona, v);
                decirVenta();
                return quedo;
            }, () -> ModuloAsientos.pasoDePrecio(zona, destino(), asientos.getModelo()), Dinero::pesos);
        }
        boton("Precios de referencia", Tema.JUEGO_BARRA, () -> {
            asientos.ponerPreciosDe(destino());
            decirVenta();
        });
        titulo("Filas por clase");
        for (Grupo zona : ZONAS) {
            contador(nombre(zona), () -> conModelo(asientos.filasEn(zona)), v -> cambiarFilas(zona, v), () -> 1,
                    v -> v + " de máx. " + asientos.filasMaximas(zona));
        }
        dato(() -> asientos.hayModelo() ? "*" + asientos.filas() + " de " + asientos.getModelo().filas() + " filas\n"
                + asientos.capacidad() + " de " + asientos.getModelo().capacidad() + " asientos. Para agregar en una clase, quita"
                + " en otra." : " ");
        ponerMostrador();
        simulador.getDestinos().alCambiar(lienzo::repaint);
        simulador.getRutas().alCambiar(lienzo::repaint);
    }

    @Override
    String textoSeguir() {
        return asientos.hayModelo() ? "Vender tiquetes →" : "Elige un avión";
    }

    @Override
    boolean listo() {
        try {
            return asientos.hayModelo() && asientos.getLitros() >= litrosJustos();
        } catch (RuntimeException e) {
            return false;
        }
    }

    @Override
    void seguir() {
        historia.confirmarAvion();
        juego.irAlActual();
    }

    @Override
    void empezar() {
        double confianza = historia.factorConfianza();
        juego.decir("Vuelo a " + destino().ciudad() + ": elige el avión, los precios y el combustible."
                + (confianza < 1 ? " Por la emergencia del ciclo anterior, hoy se vende un " + Math.round((1 - confianza) * 100)
                        + " % menos." : "") + LienzoAsientos.sobraGente(asientos, destino()));
    }

    @Override
    Rectangle lugar(String nombre) {
        if (nombre.equals("modelos")) {
            Rectangle a = javax.swing.SwingUtilities.convertRectangle(primerModelo.getParent(), primerModelo.getBounds(), this);
            return a.union(javax.swing.SwingUtilities.convertRectangle(ultimoModelo.getParent(), ultimoModelo.getBounds(), this));
        }
        return super.lugar(nombre);
    }

    @Override
    boolean hecho(String nombre) {
        return !enCurso() || (nombre.equals("modelos") && asientos.hayModelo())
                || (nombre.equals("boton Cargar lo justo") && asientos.hayModelo() && asientos.getLitros() > 0);
    }

    private void elegir(ModeloAvion modelo) {
        if (!asientos.getFlota().disponible(modelo)) {
            throw new IllegalStateException("El " + modelo.nombre() + " está bloqueado: se desbloquea al llegar al final «"
                    + Flota.llaveDe(modelo).getTitulo() + "», en cualquier partida");
        }
        asientos.elegirModelo(modelo, destino());
        juego.decir(modelo.nombre() + ": " + asientos.capacidad() + " asientos y, lleno, vuela hasta "
                + Dinero.numero(Economia.alcanceKm(modelo)) + " km sin escalas. El tanque está vacío."
                + (modelo.privado() ? " " + Economia.comoEsElPrivado() : "")
                + LienzoAsientos.sobraGente(asientos, destino()));
    }

    private Destino destino() {
        return simulador.getDestinos().getDestino();
    }

    private int cambiarFilas(Grupo zona, int quiere) {
        int antes = conModelo(asientos.filasEn(zona));
        if (quiere > antes) {
            asientos.agregarFila(zona);
        } else if (quiere < antes) {
            asientos.borrarFila(zona);
        }
        juego.decir(nombre(zona) + ": " + asientos.filasEn(zona) + (asientos.filasEn(zona) == 1 ? " fila" : " filas") + ". Van "
                + asientos.filas() + " de las " + asientos.getModelo().filas() + " que le caben = " + asientos.capacidad()
                + " asientos." + cambioElMinimo());
        return asientos.filasEn(zona);
    }

    private void decirVenta() {
        if (!asientos.hayModelo()) {
            juego.decir("Elige un avión para ver cuántos tiquetes se venden con esos precios.");
            return;
        }
        long ingresos = 0;
        for (Grupo zona : ZONAS) {
            ingresos += (long) asientos.vendidos(zona, destino()) * asientos.getPrecio(zona);
        }
        juego.decir("Con estos precios se venden " + asientos.vendidos(destino()) + " de " + asientos.capacidad() + " tiquetes: "
                + Dinero.corto(ingresos) + " si viajan todos." + LienzoAsientos.sobraGente(asientos, destino()) + cambioElMinimo());
    }

    /** De dónde sale lo mínimo que hay que cargar: el avión solo y cada pasajero que compra. */
    private String minimo() {
        if (!asientos.hayModelo()) {
            return "Lo mínimo depende del avión, de la ruta y de cuántos pasajeros van.";
        }
        Ruta r = simulador.getRutas().getRuta();
        if (r == null) {
            return " ";
        }
        int km = r.kmTramoMasLargo() + Economia.RESERVA_KM;
        return "*Mínimo: " + Dinero.litros(litrosJustos()) + "\nAvión solo " + Dinero.litros(Economia.litrosQueSeGastan(
                asientos.getModelo(), km, 0)) + " + " + asientos.vendidos(destino()) + " pasajeros × "
                + Dinero.decimal(Economia.litrosPorPasajero(asientos.getModelo(), km)) + " L";
    }

    /** Si con los pasajeros de ahora lo cargado ya no alcanza, lo avisa (al cambiar los precios o las filas). */
    private String cambioElMinimo() {
        int justo = litrosJustos();
        return asientos.getLitros() > 0 && asientos.getLitros() < justo
                ? " Con esos pasajeros, el combustible mínimo sube a " + Dinero.litros(justo) + "." : "";
    }

    private void decirCombustible() {
        int justo = litrosJustos();
        int cargado = asientos.getLitros();
        String costo = Dinero.corto((long) cargado * Economia.PRECIO_LITRO);
        if (cargado >= justo) {
            juego.decir("Combustible: " + Dinero.litros(cargado) + " (" + costo + "): alcanza, con la reserva.");
        } else {
            juego.error("Combustible: " + Dinero.litros(cargado) + " (" + costo + "): no alcanza si viajan todos (hacen falta "
                    + Dinero.litros(justo) + ").");
        }
    }

    private int litrosJustos() {
        if (!asientos.hayModelo()) {
            throw new IllegalStateException("Primero elige un avión");
        }
        Ruta r = simulador.getRutas().getRuta();
        if (r == null) {
            throw new IllegalStateException(simulador.getRutas().sinCamino(destino()));
        }
        return Economia.litrosNecesarios(asientos.getModelo(), r, asientos.vendidos(destino()));
    }

    /** − y + del combustible: un 2 % del tanque, redondeado a 100 litros. */
    private int pasoCombustible() {
        return asientos.hayModelo() ? Math.max(100, asientos.getModelo().tanque() / 5000 * 100) : 1000;
    }

    private int conModelo(int valor) {
        if (!asientos.hayModelo()) {
            throw new IllegalStateException("Primero elige un avión");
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
}
