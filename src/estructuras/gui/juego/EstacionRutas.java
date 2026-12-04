package estructuras.gui.juego;

import estructuras.datos.Arreglo;
import estructuras.datos.Grafo.Arista;
import estructuras.gui.Dinero;
import estructuras.gui.Tema;
import estructuras.gui.paneles.LienzoRutas;
import estructuras.modelo.Destino;
import estructuras.modelo.Ruta;
import estructuras.simulacion.Historia.Etapa;
import estructuras.simulacion.ModuloRutas;
import estructuras.simulacion.ModuloRutas.Cierre;
import java.awt.Rectangle;
import javax.swing.JOptionPane;

/**
 * El puesto de las rutas (grafo ponderado): se elige a dónde va el vuelo.
 * Dijkstra busca el camino más corto en horas, y las rutas que amanecieron
 * cerradas obligan a dar la vuelta.
 */
final class EstacionRutas extends Estacion {

    private final ModuloRutas rutas;
    private final LienzoRutas dibujo;
    private boolean eligio;   // si en este ciclo ya tocó algún destino

    EstacionRutas(PantallaJuego juego) {
        super(juego, Etapa.DESTINO, new LienzoRutas(juego.getSimulador().getRutas()));
        rutas = simulador.getRutas();
        dibujo = (LienzoRutas) lienzo;
        dibujo.setFlota(simulador.getAsientos().getFlota());

        titulo("El vuelo");
        dato(this::resumen);
        boton("Buscar destino", Tema.PUESTO_RUTAS, () -> {
            String ciudad = JOptionPane.showInputDialog(this, "Ciudad (con o sin tildes):", "Buscar destino",
                    JOptionPane.QUESTION_MESSAGE);
            if (ciudad != null && !ciudad.isBlank()) {
                Destino d = rutas.getDestinos().buscar(ciudad.trim());
                if (d == null) {
                    throw new IllegalArgumentException("«" + ciudad.trim() + "» no está en el catálogo de la aerolínea");
                }
                dibujo.mostrar(d);
                elegir(d);
            }
        });
        titulo("Cerradas hoy");
        dato(this::cierres);
        titulo("Mirar");
        botonDeMirar("Repetir Dijkstra", dibujo::animarDijkstra);
        botonDeMirar("Ver todo el mapa", dibujo::verTodo);
        dato(() -> "Rueda del mouse: zoom. Arrastra para mover el mapa.");
        ponerMostrador();

        dibujo.alHacerClic(d -> mirar(() -> elegir(d)), a -> mirar(() -> tocarRuta(a)));
        rutas.alCambiar(() -> {
            lienzo.repaint();
            juego.refrescar();
        });
    }

    @Override
    String textoSeguir() {
        return rutas.getRuta() == null ? "Elige un destino" : "Volar a " + rutas.getDestinos().getDestino().ciudad() + " →";
    }

    @Override
    boolean listo() {
        return eligio && rutas.getRuta() != null;
    }

    @Override
    void seguir() {
        historia.confirmarDestino();
        juego.irAlActual();
    }

    @Override
    void reiniciar() {
        eligio = false;
    }

    @Override
    void empezar() {
        dibujo.animarDijkstra();
        Arreglo<Cierre> c = rutas.getCierres();
        juego.decir((c.esVacio() ? "Hoy todas las rutas están abiertas." : c.longitud() == 1 ? "Hoy amaneció cerrada una ruta."
                : "Hoy amanecieron cerradas " + c.longitud() + " rutas.") + " Haz clic en el mapa para elegir a dónde va el vuelo.");
    }

    @Override
    Rectangle lugar(String nombre) {
        return switch (nombre) {
            case "mapa" -> delLienzo(dibujo.lugarDelMapa());
            case "tabla" -> delLienzo(dibujo.lugarDeLaTabla());
            default -> super.lugar(nombre);
        };
    }

    @Override
    boolean hecho(String nombre) {
        return !enCurso() || (nombre.equals("mapa") && eligio);
    }

    private void elegir(Destino d) {
        if (d.equals(ModuloRutas.ORIGEN)) {
            juego.decir("Bogotá es de donde salen todos los vuelos: haz clic en otro aeropuerto.");
            return;
        }
        if (!enCurso()) {
            Ruta r = rutas.rutaA(d);
            juego.decir(d + (r == null ? ": hoy no hay cómo llegar." : ": " + r + ", " + Dinero.decimal(r.horasTotales()) + " h."));
            return;
        }
        Ruta ruta = rutas.elegirDestino(d.ciudad());
        simulador.getAsientos().ponerPreciosDe(d);
        eligio = true;
        dibujo.animarDijkstra();
        juego.decir("Rumbo a " + d.ciudad() + ": " + ruta + (ruta.esDirecta() ? ", directo" : ", " + ruta.escalas()
                + (ruta.escalas() == 1 ? " escala" : " escalas")) + ", " + Dinero.decimal(ruta.horasTotales()) + " h.");
    }

    private void tocarRuta(Arista<Destino> a) {
        Cierre c = rutas.cierreDe(a.getA(), a.getB());
        juego.decir(a.getA().ciudad() + " – " + a.getB().ciudad() + ": " + Dinero.decimal(a.getPeso()) + " h. "
                + (c == null ? "Está abierta." : "Hoy está cerrada" + (c.motivo().isEmpty() ? "." : " " + c.motivo() + ".")));
    }

    private String resumen() {
        Destino d = rutas.getDestinos().getDestino();
        Ruta r = rutas.getRuta();
        if (r == null) {
            return "*Sin camino a " + d.ciudad() + "\nTodas sus rutas están cerradas: elige otro destino.";
        }
        String base = "*" + d.ciudad() + "\n" + r.codigos() + "\n" + (r.esDirecta() ? "Directo" : r.escalas()
                + (r.escalas() == 1 ? " escala" : " escalas")) + " · " + Dinero.numero(r.kmTotal()) + " km · "
                + Dinero.decimal(r.horasTotales()) + " h";
        base += "\nVisa: " + simulador.getMigracion().getVisados().enElManual() + ".";
        Ruta sin = rutas.rutaSinCierres(d);
        if (sin != null && r.horasTotales() - sin.horasTotales() >= 0.05) {
            base += "\n*Desvío: +" + Dinero.decimal(r.horasTotales() - sin.horasTotales()) + " h por los cierres";
        }
        return base;
    }

    private String cierres() {
        Arreglo<Cierre> cierres = rutas.getCierres();
        if (cierres.esVacio()) {
            return "Ninguna.";
        }
        StringBuilder sb = new StringBuilder();
        for (int k = 0; k < cierres.longitud(); k++) {
            Cierre c = cierres.obtener(k);
            sb.append(k == 0 ? "" : "\n").append("✕ ").append(c.a().codigo()).append(" – ").append(c.b().codigo());
            if (!c.motivo().isEmpty()) {
                sb.append(", ").append(c.motivo());
            }
        }
        return sb.toString();
    }
}
