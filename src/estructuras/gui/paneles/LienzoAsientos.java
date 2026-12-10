package estructuras.gui.paneles;

import estructuras.gui.Aviones;
import estructuras.gui.Dinero;
import estructuras.gui.Sprites;
import estructuras.gui.Tema;
import estructuras.modelo.Destino;
import estructuras.modelo.Grupo;
import estructuras.modelo.Ruta;
import estructuras.simulacion.Economia;
import estructuras.simulacion.ModuloAsientos;
import estructuras.simulacion.ModuloAsientos.ModeloAvion;
import estructuras.simulacion.ModuloDestinos;
import estructuras.simulacion.ModuloRutas;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.FontMetrics;
import java.awt.Graphics2D;
import java.awt.Rectangle;
import java.awt.event.HierarchyEvent;
import javax.swing.JViewport;
import javax.swing.Timer;

/**
 * Dibujo del módulo de asientos: el fuselaje del avión con su mapa de
 * asientos (ver LienzoAvion), cada uno con el color de su zona: lujo,
 * asistencia o económica (los mismos colores del abordaje). Junto al avión va
 * la ficha del vuelo: a dónde va, cuántos tiquetes se venden en cada clase,
 * el tanque de combustible (con lo que cuesta el litro) y las cuentas si
 * viajan todos los que compraron.
 *
 * Si hay espacio, la ficha va a la derecha del avión y se queda quieta
 * mientras se desplaza el avión; si no, va encima, en dos columnas o en una.
 * Mientras no se ha elegido un modelo, muestra una portada animada con
 * sprites (ver PortadaAsientos): una animación o un avión al azar cada vez
 * que se vuelve a ver; su reloj solo corre mientras se ve.
 *
 * @serial exclude
 */
public class LienzoAsientos extends LienzoAvion {

    /** Dónde va la ficha según el espacio. */
    private enum Disposicion { AL_LADO, ENCIMA_EN_DOS, ENCIMA }

    private static final int ANCHO_FICHA_MIN = 320;
    private static final int ANCHO_FICHA_MAX = 430;
    private static final int ANCHO_COLUMNA_MIN = 280;  // de cada columna de la ficha, sin el relleno
    private static final int SEPARACION_FICHA = 32;    // entre el avión y la ficha
    private static final int ENTRE_COLUMNAS = 36;
    private static final int RELLENO = 18;             // margen dentro de la ficha
    private static final int ALTO_LINEA = 21;
    private static final int ALTO_BARRA = 12;
    private static final int Y_LETRAS_AL_LADO = 64;    // con la ficha al lado, el avión arranca arriba

    // Alto de cada parte de la ficha y de la raya que las separa
    private static final int ALTO_ENCABEZADO = 44;
    private static final int ALTO_TIQUETES = 26 + 4 * ALTO_LINEA;
    private static final int ALTO_COMBUSTIBLE = 26 + ALTO_BARRA + 3 * ALTO_LINEA + 4;
    private static final int ALTO_CUENTAS = 26 + 4 * ALTO_LINEA + 6 + 2;
    private static final int ENTRE_PARTES = 22;

    private static final Grupo[] ZONAS = {Grupo.LUJO, Grupo.ASISTENCIA, Grupo.ECONOMICA};

    private final ModuloAsientos asientos;
    private final ModuloDestinos destinos;
    private final ModuloRutas rutas;
    private final String sinModelo;
    private final PortadaAsientos portada = new PortadaAsientos();
    private final long inicio = System.nanoTime();
    /** Mueve la portada (unos 20 cuadros por segundo) mientras se ve y no hay modelo. */
    private final Timer reloj = new Timer(50, e -> animarPortada());

    /**
     * Crea el dibujo de los asientos.
     *
     * @param asientos  el módulo que se dibuja
     * @param destinos  de dónde sale el destino del vuelo
     * @param rutas     de dónde sale la ruta del vuelo
     * @param sinModelo el texto de la portada, mientras no se ha elegido un modelo
     */
    public LienzoAsientos(ModuloAsientos asientos, ModuloDestinos destinos, ModuloRutas rutas, String sinModelo) {
        super(sinModelo, Y_LETRAS_AL_LADO);
        this.sinModelo = sinModelo;
        this.asientos = asientos;
        this.rutas = rutas;
        this.destinos = destinos;
        // Al salir de la sección, la portada queda quieta; al volver, se dibuja y su reloj arranca solo
        addHierarchyListener(e -> {
            if ((e.getChangeFlags() & HierarchyEvent.SHOWING_CHANGED) != 0 && !isShowing()) {
                reloj.stop();
            }
        });
    }

    private void animarPortada() {
        if (isShowing() && !asientos.hayModelo()) {
            repaint(getVisibleRect());
        } else {
            reloj.stop();
        }
    }

    @Override
    boolean hayAvion() {
        return asientos.hayModelo();
    }

    @Override
    String modelo() {
        return asientos.hayModelo() ? asientos.getModelo().nombre() : null;
    }

    /**
     * Cambia el avión que se ve volar en la portada (por ejemplo, al pasar el
     * mouse por el botón de un modelo): el sprite de ese modelo, si lo tiene.
     *
     * @param modelo el nombre del modelo, o null para el que salió al azar
     */
    public void setVistaPrevia(String modelo) {
        portada.setModelo(modelo);
        repaint();
    }

    /**
     * Cambia los modelos entre los que se sortea el avión de la portada (por
     * ejemplo, los que ya se pueden usar) y vuelve a sortear.
     *
     * @param modelos los nombres de los modelos, o null para todos
     */
    public void setAvionesDePortada(String[] modelos) {
        portada.setCandidatos(modelos);
        repaint();
    }

    @Override
    int filas() {
        return asientos.filas();
    }

    @Override
    int columnas() {
        return asientos.columnas();
    }

    /** La ficha se queda quieta al desplazar: hay que redibujar todo lo visible, no copiarlo corrido. */
    @Override
    public void addNotify() {
        super.addNotify();
        if (getParent() instanceof JViewport v) {
            v.setScrollMode(JViewport.SIMPLE_SCROLL_MODE);
        }
    }

    /** Además del avión, cabe la ficha: al lado (que no quede más baja que el lienzo) o encima. */
    @Override
    public Dimension getPreferredSize() {
        Dimension d = super.getPreferredSize();
        if (!hayAvion()) {
            return d;
        }
        if (disposicion() == Disposicion.AL_LADO) {
            d.height = Math.max(d.height, altoFicha() + 2 * MARGEN);
        } else {
            d.width = Math.max(d.width, ANCHO_FICHA_MIN + 2 * MARGEN);
        }
        return d;
    }

    @Override
    protected void dibujar(Graphics2D g2) {
        if (!asientos.hayModelo()) {
            dibujarPortada(g2);
            return;
        }
        dibujarAvion(g2);
        dibujarFicha(g2);
    }

    @Override
    void dibujarAsiento(Graphics2D g2, int fila, int columna, int x, int y) {
        String codigo = asientos.obtenerAsiento(fila, columna).codigo();
        if (Sprites.imagen(g2, spriteDe(asientos.zonaDe(fila)), x, y, ANCHO_ASIENTO, ALTO_ASIENTO)) {
            g2.setFont(Tema.PEQUENA);
            g2.setColor(Tema.TEXTO_SOBRE_COLOR);
            dibujarTextoCentrado(g2, codigo, x + ANCHO_ASIENTO / 2, y + ALTO_ASIENTO / 2);
        } else {
            dibujarCaja(g2, x, y, ANCHO_ASIENTO, ALTO_ASIENTO, codigo, LienzoAbordaje.colorDe(asientos.zonaDe(fila)), Tema.PEQUENA);
        }
    }

    /** El sprite de los asientos de una zona (va en el mapa y en la leyenda de la ficha). */
    private static String spriteDe(Grupo zona) {
        return switch (zona) {
            case LUJO -> "asientos/lujo";
            case ASISTENCIA -> "asientos/asistencia";
            case ECONOMICA -> "asientos/economica";
        };
    }

    // --- Dónde va cada cosa ---

    /** Al lado si caben el avión y la ficha; si no, encima, en dos columnas si caben. */
    private Disposicion disposicion() {
        int disponible = getParent() instanceof JViewport v ? v.getWidth() : getWidth();
        if (disponible >= 2 * MARGEN + anchoGrupo() + SEPARACION_FICHA + ANCHO_FICHA_MIN) {
            return Disposicion.AL_LADO;
        }
        if (disponible >= 2 * MARGEN + 2 * ANCHO_COLUMNA_MIN + ENTRE_COLUMNAS + 2 * RELLENO) {
            return Disposicion.ENCIMA_EN_DOS;
        }
        return Disposicion.ENCIMA;
    }

    private int anchoFicha() {
        return switch (disposicion()) {
            case AL_LADO -> Math.min(ANCHO_FICHA_MAX, getWidth() - 2 * MARGEN - anchoGrupo() - SEPARACION_FICHA);
            case ENCIMA_EN_DOS -> Math.min(2 * ANCHO_FICHA_MAX, getWidth() - 2 * MARGEN);
            case ENCIMA -> Math.min(ANCHO_FICHA_MAX, getWidth() - 2 * MARGEN);
        };
    }

    private int altoFicha() {
        if (disposicion() == Disposicion.ENCIMA_EN_DOS) {
            return 2 * RELLENO + Math.max(ALTO_ENCABEZADO + ENTRE_PARTES + ALTO_TIQUETES,
                    ALTO_COMBUSTIBLE + ENTRE_PARTES + ALTO_CUENTAS);
        }
        return 2 * RELLENO + ALTO_ENCABEZADO + ALTO_TIQUETES + ALTO_COMBUSTIBLE + ALTO_CUENTAS + 3 * ENTRE_PARTES;
    }

    /** Con la ficha al lado, el avión y la ficha se centran juntos. */
    @Override
    int xInicio() {
        if (disposicion() != Disposicion.AL_LADO) {
            return super.xInicio();
        }
        int grupo = anchoGrupo() + SEPARACION_FICHA + anchoFicha();
        return Math.max(MARGEN, (getWidth() - grupo) / 2);
    }

    /** Con la ficha encima, el avión empieza debajo de ella. */
    @Override
    int yLetras() {
        if (disposicion() == Disposicion.AL_LADO) {
            return Y_LETRAS_AL_LADO;
        }
        return MARGEN + altoFicha() + 28 + ALTO_NARIZ / 2;
    }

    private int xFicha() {
        return disposicion() == Disposicion.AL_LADO
                ? xInicio() + anchoGrupo() + SEPARACION_FICHA
                : (getWidth() - anchoFicha()) / 2;
    }

    /** Al lado, la ficha baja con lo visible (si cabe en él); encima, va arriba de todo. */
    private int yFicha() {
        if (disposicion() != Disposicion.AL_LADO) {
            return MARGEN;
        }
        Rectangle visible = getVisibleRect();
        if (visible.height < altoFicha() + 2 * MARGEN) {
            return MARGEN;
        }
        return Math.max(MARGEN, Math.min(visible.y + MARGEN, getHeight() - altoFicha() - MARGEN));
    }

    // --- Sin modelo: la portada animada con un mensaje ---

    private void dibujarPortada(Graphics2D g2) {
        Rectangle visible = getVisibleRect();
        boolean vuelveAVerse = !reloj.isRunning() && isShowing();
        if (vuelveAVerse) {
            portada.sortear(); // cada vez que se vuelve a ver, otro avión
        }
        portada.dibujar(g2, visible, (System.nanoTime() - inicio) / 1e9);
        if (vuelveAVerse) {
            reloj.start();
        }
        String texto = sinModelo;
        g2.setFont(Tema.NEGRITA);
        FontMetrics fm = g2.getFontMetrics();
        int anchoCaja = fm.stringWidth(texto) + 32;
        int x = visible.x + (visible.width - anchoCaja) / 2;
        int y = visible.y + visible.height - 70;
        dibujarCaja(g2, x, y, anchoCaja, 36, texto, Tema.MENU_FONDO);
    }

    // --- La ficha del vuelo ---

    private void dibujarFicha(Graphics2D g2) {
        int x = xFicha();
        int y = yFicha();
        int ancho = anchoFicha();
        int alto = altoFicha();
        g2.setColor(Tema.PANEL);
        g2.fillRoundRect(x, y, ancho, alto, 16, 16);
        g2.setColor(Tema.BORDE);
        g2.drawRoundRect(x, y, ancho, alto, 16, 16);

        int izquierda = x + RELLENO;
        int arriba = y + RELLENO;
        if (disposicion() == Disposicion.ENCIMA_EN_DOS) {
            // A la izquierda el avión y sus tiquetes; a la derecha el combustible y las cuentas
            int columna = (ancho - 2 * RELLENO - ENTRE_COLUMNAS) / 2;
            int derecha = izquierda + columna + ENTRE_COLUMNAS;
            dibujarEncabezado(g2, izquierda, arriba, columna);
            raya(g2, izquierda, arriba + ALTO_ENCABEZADO + ENTRE_PARTES / 2, columna);
            dibujarTiquetes(g2, izquierda, arriba + ALTO_ENCABEZADO + ENTRE_PARTES, columna);
            dibujarCombustible(g2, derecha, arriba, columna);
            raya(g2, derecha, arriba + ALTO_COMBUSTIBLE + ENTRE_PARTES / 2, columna);
            dibujarCuentas(g2, derecha, arriba + ALTO_COMBUSTIBLE + ENTRE_PARTES, columna);
            g2.setColor(Tema.BORDE);
            int medio = izquierda + columna + ENTRE_COLUMNAS / 2;
            g2.drawLine(medio, arriba, medio, y + alto - RELLENO);
            return;
        }
        int columna = ancho - 2 * RELLENO;
        int yParte = arriba;
        dibujarEncabezado(g2, izquierda, yParte, columna);
        yParte += ALTO_ENCABEZADO;
        raya(g2, izquierda, yParte + ENTRE_PARTES / 2, columna);
        yParte += ENTRE_PARTES;
        dibujarTiquetes(g2, izquierda, yParte, columna);
        yParte += ALTO_TIQUETES;
        raya(g2, izquierda, yParte + ENTRE_PARTES / 2, columna);
        yParte += ENTRE_PARTES;
        dibujarCombustible(g2, izquierda, yParte, columna);
        yParte += ALTO_COMBUSTIBLE;
        raya(g2, izquierda, yParte + ENTRE_PARTES / 2, columna);
        yParte += ENTRE_PARTES;
        dibujarCuentas(g2, izquierda, yParte, columna);
    }

    /** El modelo y a dónde va. */
    private void dibujarEncabezado(Graphics2D g2, int x, int y, int ancho) {
        Destino destino = destinos.getDestino();
        Ruta r = rutas.getRuta();
        g2.setFont(Tema.SUBTITULO);
        g2.setColor(Tema.TEXTO);
        g2.drawString(asientos.getModelo().nombre(), x, y + 17);
        // El avión, de perfil, al otro lado del nombre (si cabe)
        int libre = ancho - g2.getFontMetrics().stringWidth(asientos.getModelo().nombre());
        if (libre > Aviones.ANCHO + 16) {
            Aviones.dibujar(g2, asientos.getModelo().nombre(), x + ancho - Aviones.ANCHO / 2.0, y + 10, Aviones.ANCHO);
        }
        String ruta = r == null ? "Bogotá → " + destino + " · sin camino (ver Rutas)"
                : r.esDirecta() ? "Bogotá → " + destino + " · " + Dinero.numero(destino.distanciaKm()) + " km"
                : r.codigos() + " · " + Dinero.numero(r.kmTotal()) + " km · " + r.escalas()
                        + (r.escalas() == 1 ? " escala" : " escalas");
        g2.setFont(Tema.NORMAL);
        if (g2.getFontMetrics().stringWidth(ruta) > ancho) {
            g2.setFont(Tema.PEQUENA); // las ciudades de nombre largo
        }
        g2.setColor(Tema.TEXTO_SUAVE);
        g2.drawString(ruta, x, y + 40);
    }

    /** Por clase: cuántos se venden de los asientos que tiene y cuánto entra; abajo, el total. */
    private void dibujarTiquetes(Graphics2D g2, int x, int y, int ancho) {
        Destino destino = destinos.getDestino();
        int xVendidos = x + ancho - 100; // borde derecho de la columna de vendidos
        etiqueta(g2, "TIQUETES", x, y + 14);
        int finEtiqueta = x + g2.getFontMetrics().stringWidth("TIQUETES") + 8;
        g2.setFont(Tema.PEQUENA);
        g2.setColor(Tema.TEXTO_SUAVE);
        alaDerecha(g2, "vendidos", xVendidos, y + 14);
        alaDerecha(g2, "entran", x + ancho, y + 14);
        // La hora de salida (en Pista) también cambia lo que se vende, y la mala prensa de una emergencia
        double factor = asientos.factorDemanda();
        double confianza = asientos.factorConfianza();
        String hora = Math.abs(factor - 1) > 0.001 ? LienzoPista.porcentaje(factor) + " por la hora" : "";
        String prensa = Math.abs(confianza - 1) > 0.001 ? LienzoPista.porcentaje(confianza) + " mala prensa" : "";
        int cabe = xVendidos - g2.getFontMetrics().stringWidth("vendidos") - 8 - finEtiqueta;
        int xNota = finEtiqueta;
        if (!hora.isEmpty() && g2.getFontMetrics().stringWidth(hora + "  " + prensa) < cabe) {
            g2.setColor(factor > 1 ? Tema.EXITO : Tema.PELIGRO);
            g2.drawString(hora, xNota, y + 14);
            xNota += g2.getFontMetrics().stringWidth(hora + "  ");
        }
        if (!prensa.isEmpty() && xNota + g2.getFontMetrics().stringWidth(prensa) < finEtiqueta + cabe) {
            g2.setColor(Tema.PELIGRO);
            g2.drawString(prensa, xNota, y + 14);
        }

        int linea = y + 26 + 15;
        long total = 0;
        for (Grupo zona : ZONAS) {
            int vendidos = asientos.vendidos(zona, destino);
            long entran = (long) vendidos * asientos.getPrecio(zona);
            total += entran;
            // Con sprites, la leyenda muestra el asiento de la clase: así siempre cuadra con el mapa
            if (!Sprites.imagen(g2, spriteDe(zona), x - 2, linea - 11, 16, 11)) {
                g2.setColor(LienzoAbordaje.colorDe(zona));
                g2.fillRoundRect(x, linea - 11, 12, 12, 4, 4);
            }
            g2.setFont(Tema.NORMAL);
            g2.setColor(Tema.TEXTO);
            g2.drawString(nombre(zona), x + 20, linea);
            alaDerecha(g2, vendidos + " de " + asientos.asientosEn(zona), xVendidos, linea);
            alaDerecha(g2, Dinero.corto(entran), x + ancho, linea);
            linea += ALTO_LINEA;
        }
        g2.setFont(Tema.NEGRITA);
        g2.setColor(Tema.TEXTO);
        g2.drawString("Total", x, linea);
        alaDerecha(g2, asientos.vendidos(destino) + " de " + asientos.capacidad(), xVendidos, linea);
        g2.setColor(Tema.EXITO);
        alaDerecha(g2, Dinero.corto(total), x + ancho, linea);
    }

    /**
     * El tanque: lo cargado en azul (en rojo si no alcanza para todos los que
     * compraron), con una marca donde está lo justo para llegar con la reserva
     * (con escalas, lo justo para el tramo más largo: en cada escala se vuelve
     * a llenar). Arriba, a la derecha, lo que cuesta el litro; abajo, de dónde
     * sale lo justo: lo del avión solo y lo de cada pasajero.
     */
    private void dibujarCombustible(Graphics2D g2, int x, int y, int ancho) {
        ModeloAvion modelo = asientos.getModelo();
        Destino destino = destinos.getDestino();
        Ruta r = rutas.getRuta();
        int justo = r == null ? Economia.litrosNecesarios(modelo, destino, asientos.vendidos(destino))
                : Economia.litrosNecesarios(modelo, r, asientos.vendidos(destino));
        int cargado = asientos.getLitros();
        boolean llega = justo <= modelo.tanque();
        boolean alcanza = llega && cargado >= justo;

        etiqueta(g2, "COMBUSTIBLE", x, y + 14);
        // La base: lo que cuesta un litro, en una pastilla
        String base = "1 L = " + Dinero.pesos(Economia.PRECIO_LITRO);
        g2.setFont(Tema.PEQUENA_NEGRITA);
        int anchoBase = g2.getFontMetrics().stringWidth(base) + 16;
        g2.setColor(Tema.CUADRICULA);
        g2.fillRoundRect(x + ancho - anchoBase, y, anchoBase, 20, 10, 10);
        g2.setColor(Tema.TEXTO);
        dibujarTextoCentrado(g2, base, x + ancho - anchoBase / 2, y + 10);

        int yBarra = y + 26;
        g2.setColor(Tema.CUADRICULA);
        g2.fillRoundRect(x, yBarra, ancho, ALTO_BARRA, 8, 8);
        g2.setColor(alcanza ? Tema.PRIMARIO : Tema.PELIGRO);
        g2.fillRoundRect(x, yBarra, (int) Math.round(ancho * Math.min(1.0, cargado / (double) modelo.tanque())),
                ALTO_BARRA, 8, 8);
        if (llega) {
            int xJusto = x + (int) Math.round(ancho * justo / (double) modelo.tanque());
            g2.setColor(Tema.TEXTO);
            g2.fillRect(xJusto - 1, yBarra - 3, 3, ALTO_BARRA + 6);
        }

        int linea = yBarra + ALTO_BARRA + 20;
        g2.setFont(Tema.NORMAL);
        g2.setColor(Tema.TEXTO);
        g2.drawString("Cargado: " + Dinero.numero(cargado) + " de " + Dinero.litros(modelo.tanque()), x, linea);
        alaDerecha(g2, Dinero.corto((long) cargado * Economia.PRECIO_LITRO), x + ancho, linea);

        linea += ALTO_LINEA;
        g2.setFont(Tema.PEQUENA_NEGRITA);
        if (!llega) {
            g2.setColor(Tema.PELIGRO);
            g2.drawString("No llega: con el tanque lleno vuela "
                    + Dinero.numero(Economia.alcanceKm(modelo, asientos.vendidos(destino))) + " km"
                    + (r != null && !r.esDirecta() ? " (el tramo más largo: " + Dinero.numero(r.kmTramoMasLargo()) + ")" : ""),
                    x, linea);
        } else if (alcanza) {
            g2.setColor(Tema.EXITO);
            g2.drawString("Alcanza: lo justo (la marca) son " + Dinero.litros(justo)
                    + (r != null && !r.esDirecta() ? " por tramo" : ""), x, linea);
        } else {
            g2.setColor(Tema.PELIGRO);
            g2.drawString("Faltan " + Dinero.litros(justo - cargado) + ": lo justo son " + Dinero.litros(justo), x, linea);
        }

        // De dónde sale lo justo: cada pasajero que compra hace cargar más
        int km = (r == null ? destino.distanciaKm() : r.kmTramoMasLargo()) + Economia.RESERVA_KM;
        int vendidos = asientos.vendidos(destino);
        linea += ALTO_LINEA - 2;
        g2.setFont(Tema.PEQUENA);
        g2.setColor(Tema.TEXTO_SUAVE);
        g2.drawString("Avión solo " + Dinero.litros(Economia.litrosQueSeGastan(modelo, km, 0)) + " + " + vendidos + " pasajeros × "
                + Dinero.decimal(Economia.litrosPorPasajero(modelo, km)) + " L", x, linea);
    }

    /** Lo que entra y lo que sale si viajan todos los que compraron, con la base de cada costo. */
    private void dibujarCuentas(Graphics2D g2, int x, int y, int ancho) {
        ModeloAvion modelo = asientos.getModelo();
        Destino destino = destinos.getDestino();
        long ingresos = 0;
        for (Grupo zona : ZONAS) {
            ingresos += (long) asientos.vendidos(zona, destino) * asientos.getPrecio(zona);
        }
        Ruta r = rutas.getRuta() != null ? rutas.getRuta() : Ruta.directa(ModuloRutas.ORIGEN, destino);
        long operacion = Economia.costoOperacion(modelo, r);
        // En cada escala se vuelve a cargar lo que gastó el tramo (si viajan todos los que compraron)
        int recargas = 0;
        for (int i = 0; i < r.tramos() - 1; i++) {
            recargas += Math.min(asientos.getLitros(), Economia.litrosQueSeGastan(modelo, r.kmTramo(i), asientos.vendidos(destino)));
        }
        int litros = asientos.getLitros() + recargas;
        long combustible = (long) litros * Economia.PRECIO_LITRO;
        long queda = ingresos - operacion - combustible;

        etiqueta(g2, "CUENTAS", x, y + 14);
        g2.setFont(Tema.PEQUENA);
        g2.setColor(Tema.TEXTO_SUAVE);
        alaDerecha(g2, "si viajan todos, sin multas", x + ancho, y + 14);

        int linea = y + 26 + 15;
        cuenta(g2, x, linea, ancho, "Tiquetes", null, ingresos, false);
        linea += ALTO_LINEA;
        cuenta(g2, x, linea, ancho, "Operación", Dinero.decimal(modelo.horasDeVuelo(r)) + " h × "
                + Dinero.corto(modelo.costoHora()) + (r.esDirecta() ? "" : " + " + r.escalas()
                        + (r.escalas() == 1 ? " escala" : " escalas")), -operacion, false);
        linea += ALTO_LINEA;
        cuenta(g2, x, linea, ancho, "Combustible", Dinero.litros(litros) + " × "
                + Dinero.pesos(Economia.PRECIO_LITRO), -combustible, false);
        raya(g2, x, linea + 8, ancho);
        linea += ALTO_LINEA + 6;
        cuenta(g2, x, linea, ancho, queda >= 0 ? "Ganancia" : "Pérdida", null, queda, true);
    }

    // --- Ayudantes ---

    /**
     * Una línea de dinero: el concepto (con su base en gris, si tiene) a la
     * izquierda y la cifra a la derecha, verde si suma y roja si resta.
     */
    private void cuenta(Graphics2D g2, int x, int linea, int ancho, String concepto, String base, long valor,
            boolean total) {
        g2.setFont(total ? Tema.NEGRITA : Tema.NORMAL);
        g2.setColor(Tema.TEXTO);
        g2.drawString(concepto, x, linea);
        if (base != null) {
            int xBase = x + g2.getFontMetrics().stringWidth(concepto) + 8;
            g2.setFont(Tema.PEQUENA);
            g2.setColor(Tema.TEXTO_SUAVE);
            g2.drawString(base, xBase, linea);
        }
        String cifra = (valor > 0 && !total ? "+" : "") + Dinero.corto(valor);
        g2.setFont(Tema.NEGRITA);
        g2.setColor(valor >= 0 ? Tema.EXITO : Tema.PELIGRO);
        alaDerecha(g2, cifra, x + ancho, linea);
    }

    /** Título de una parte de la ficha, en mayúsculas y gris. */
    private static void etiqueta(Graphics2D g2, String texto, int x, int linea) {
        g2.setFont(Tema.NEGRITA);
        g2.setColor(Tema.TEXTO_SUAVE);
        g2.drawString(texto, x, linea);
    }

    /** Escribe un texto que termina en x (alineado a la derecha), con la fuente y el color actuales. */
    private static void alaDerecha(Graphics2D g2, String texto, int x, int linea) {
        g2.drawString(texto, x - g2.getFontMetrics().stringWidth(texto), linea);
    }

    private static void raya(Graphics2D g2, int x, int y, int ancho) {
        Color antes = g2.getColor();
        g2.setColor(Tema.BORDE);
        g2.drawLine(x, y, x + ancho, y);
        g2.setColor(antes);
    }

    private static String nombre(Grupo zona) {
        return switch (zona) {
            case LUJO -> "Lujo";
            case ASISTENCIA -> "Asistencia";
            case ECONOMICA -> "Económica";
        };
    }

    /**
     * Si en alguna clase hay más gente que asientos, dice hasta cuánto se le
     * puede cobrar sin que le sobren asientos (ver ModuloAsientos.precioParaLlenar).
     * Lo usan los mensajes de Asientos, en la consola y en el juego.
     *
     * @param asientos el módulo, con el avión y los precios de ahora
     * @param destino  a dónde va el vuelo (si es null, no se sabe)
     * @return el aviso («Sobra gente: puedes cobrar hasta $990.000 en económica
     *         sin perder pasajeros»), empezando con un espacio, o "" si en ninguna clase sobra
     */
    public static String sobraGente(ModuloAsientos asientos, Destino destino) {
        if (destino == null || !asientos.hayModelo()) {
            return "";
        }
        String[] partes = new String[ZONAS.length];
        int n = 0;
        for (Grupo zona : ZONAS) {
            int hasta = asientos.precioParaLlenar(zona, destino);
            if (hasta > asientos.getPrecio(zona)) {
                partes[n++] = Dinero.pesos(hasta) + " en " + nombre(zona).toLowerCase();
            }
        }
        if (n == 0) {
            return "";
        }
        StringBuilder sb = new StringBuilder(" Sobra gente: puedes cobrar hasta ");
        for (int k = 0; k < n; k++) {
            sb.append(k == 0 ? "" : k == n - 1 ? " y " : ", ").append(partes[k]);
        }
        return sb.append(" sin perder pasajeros.").toString();
    }
}
