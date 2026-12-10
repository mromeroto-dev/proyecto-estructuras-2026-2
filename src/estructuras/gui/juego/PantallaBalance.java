package estructuras.gui.juego;

import estructuras.datos.Arreglo;
import estructuras.gui.Dinero;
import estructuras.gui.Sprites;
import estructuras.gui.Tema;
import estructuras.modelo.Destino;
import estructuras.modelo.Ruta;
import estructuras.simulacion.Economia;
import estructuras.simulacion.Guion;
import estructuras.simulacion.Historia;
import estructuras.simulacion.Historia.Etapa;
import estructuras.simulacion.Jornada;
import estructuras.simulacion.ModuloPista;
import estructuras.simulacion.Negativo;
import java.awt.Color;
import java.awt.FontMetrics;
import java.awt.Graphics2D;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.geom.Ellipse2D;
import java.awt.geom.RoundRectangle2D;

/**
 * El balance de un ciclo: las cuentas van saliendo de a una, con su cifra, y
 * al final la ganancia; a la derecha, los negativos por puesto y lo que dice
 * Atigrardo; abajo, el árbol de la historia. Con un clic sale todo de una vez.
 */
final class PantallaBalance extends Animada {

    private static final double POR_CUENTA = 0.35;   // segundos entre una cuenta y la siguiente

    /** Una línea de dinero. */
    private record Cuenta(String concepto, long valor) {
    }

    private final Historia historia;
    private final BotonJuego seguir = new BotonJuego("Siguiente ciclo →", Tema.ACENTO);
    private Arreglo<Cuenta> cuentas = new Arreglo<>();
    private Jornada jornada;
    private String nota = "";
    private Guion.Linea dice;
    private boolean completo;

    PantallaBalance(Historia historia, Runnable alSeguir) {
        this.historia = historia;
        setVisible(false);
        seguir.addActionListener(e -> alSeguir.run());
        add(seguir);
        addMouseListener(new MouseAdapter() {
            @Override
            public void mousePressed(MouseEvent e) {
                completo = true;
            }
        });
    }

    /** Muestra el balance del ciclo que acaba de terminar, con lo que dice Atigrardo (o null) y quién fue el copiloto. */
    void mostrar(Guion.Linea dice, String copiloto) {
        this.dice = dice;
        jornada = historia.getJornada();
        cuentas = cuentas(jornada, copiloto);
        nota = nota(jornada);
        completo = false;
        seguir.setText(historia.getNumero() == Historia.JORNADAS ? "Ver el final →" : "Siguiente ciclo →");
        seguir.setLate(true);
        reiniciarTiempo();
        setVisible(true);
    }

    // --- Las cuentas ---

    private static Arreglo<Cuenta> cuentas(Jornada j, String copiloto) {
        Arreglo<Cuenta> c = new Arreglo<>();
        Ruta ruta = j.getRuta();
        c.agregar(new Cuenta("Tiquetes de los " + j.totalABordo() + " que viajaron", j.getIngresos()));
        c.agregar(new Cuenta("Combustible (" + Dinero.litros(j.getLitros() + j.getLitrosRecargados()) + ")", -j.costoCombustible()));
        c.agregar(new Cuenta("Operación (" + Dinero.decimal(j.getAvion().horasDeVuelo(ruta)) + " h" + (ruta.esDirecta() ? "" : ", " + ruta.escalas()
                + (ruta.escalas() == 1 ? " escala" : " escalas")) + ")", -j.costoOperacion()));
        ModuloPista.Despegue d = j.getDespegue();
        if (d != null && d.retraso() > 0) {
            c.agregar(new Cuenta("Espera en la pista (" + d.retraso() + " min" + (d.llovio() ? ", llovió" : "") + ")", -j.getCostoRetraso()));
        }
        if (j.getCostoIndice() > 0) {
            c.agregar(new Cuenta("Técnico del índice", -j.getCostoIndice()));
        }
        if (j.getMultas() > 0) {
            c.agregar(new Cuenta("Multas de migración", -j.getMultas()));
        }
        if (j.getCobroCopiloto() > 0) {
            c.agregar(new Cuenta("Copiloto: " + copiloto + " (" + j.getIntervenciones() + (j.getIntervenciones() == 1
                    ? " intervención)" : " intervenciones)"), -j.getCobroCopiloto()));
        }
        if (j.getIngresosEncargos() > 0) {
            c.agregar(new Cuenta("Los encargos de Atigrardo", j.getIngresosEncargos()));
        }
        if (j.getDescuentosEncargos() > 0) {
            c.agregar(new Cuenta("Atigrardo descontó por su gente", -j.getDescuentosEncargos()));
        }
        if (j.getPagosDian() > 0) {
            c.agregar(new Cuenta("La visita de la DIAN", -j.getPagosDian()));
        }
        if (j.getLlegada() != Jornada.Llegada.CON_RESERVA) {
            c.agregar(new Cuenta(j.getLlegada() == Jornada.Llegada.EMERGENCIA ? "Aterrizaje de emergencia" : "Llegó sin la reserva",
                    -j.getCostoLlegada()));
        }
        return c;
    }

    /** Cómo llegó el vuelo, en una o dos frases. */
    private String nota(Jornada j) {
        Ruta ruta = j.getRuta();
        String texto;
        if (j.getLlegada() == Jornada.Llegada.EMERGENCIA) {
            Destino parada = j.getParadaQueNoAlcanzo();
            texto = "El tanque se vació a " + Dinero.numero(j.getKmQueFaltaron()) + " km de " + parada.ciudad()
                    + (parada.equals(j.getDestino()) ? "" : " (una escala)") + "; faltaban " + Dinero.litros(j.getLitrosFaltantes()) + ".";
            if (historia.getNumero() < Historia.JORNADAS) {
                texto += " La noticia espanta a los clientes: en el próximo ciclo se vende un "
                        + Math.round(Economia.MALA_PRENSA * 100) + " % menos.";
            }
        } else if (j.getTramoSinReserva() >= 0) {
            int k = j.getTramoSinReserva();
            texto = "Sin reserva" + (ruta.esDirecta() ? "" : " en " + ruta.parada(k).codigo() + " → " + ruta.parada(k + 1).codigo())
                    + ": sobraron " + Dinero.litros(j.getSobraronSinReserva()) + " y hacían falta " + Dinero.litros(j.getReservaSinReserva()) + ".";
        } else {
            texto = "Se gastaron " + Dinero.litros(j.getLitrosGastados()) + " y al llegar sobraron "
                    + Dinero.litros(j.getLitrosAlLlegar()) + ".";
        }
        return texto + " Migración: " + j.getAciertos() + " de " + (j.getAciertos() + j.getErrores()) + " aciertos. Vuelo: esquivaste "
                + j.getEsquivados() + " de " + j.getObstaculos() + ". Ocupación: " + j.ocupacion() + " %.";
    }

    @Override
    public void doLayout() {
        int w = 270;
        int alto = seguir.getPreferredSize().height + 10;
        seguir.setBounds(getWidth() - w - 30, getHeight() - alto - 16, w, alto);
    }

    // --- Dibujo ---

    @Override
    void dibujar(Graphics2D g2, double t) {
        int w = getWidth();
        int h = getHeight();
        Escenarios.dibujar(g2, "menu", w, h, t);
        Lapiz.conAlfa(g2, 0.45, () -> {
            g2.setColor(Tema.JUEGO_BORDE);
            g2.fillRect(0, 0, w, h);
        });
        if (jornada == null) {
            return;
        }
        double tiempo = completo ? 999 : t;
        int margen = 30;
        double aparece = Lapiz.rebote(Math.min(1, t / 0.5));
        g2.setFont(Tema.JUEGO_TITULO.deriveFont((float) (38 * Math.max(0.2, aparece))));
        Lapiz.conBordeCentrado(g2, "Fin del ciclo " + historia.getNumero() + " · " + jornada.getDestino().ciudad(), w / 2.0, 40,
                Tema.JUEGO_TEXTO, Tema.JUEGO_BORDE, 5);

        int altoArbol = h >= 740 ? 172 : 150;
        int yTarjetas = 80;
        int altoBoton = seguir.getHeight() + 26;
        int altoTarjetas = h - yTarjetas - altoArbol - altoBoton - 18;
        int anchoIzquierda = (int) ((w - 2 * margen - 18) * 0.54);
        tarjeta(g2, margen, yTarjetas, anchoIzquierda, altoTarjetas);
        dinero(g2, margen, yTarjetas, anchoIzquierda, altoTarjetas, tiempo);
        int xd = margen + anchoIzquierda + 18;
        int anchoDerecha = w - margen - xd;
        tarjeta(g2, xd, yTarjetas, anchoDerecha, altoTarjetas);
        negativos(g2, xd, yTarjetas, anchoDerecha, altoTarjetas, tiempo, t);

        int ya = yTarjetas + altoTarjetas + 12;
        tarjeta(g2, margen, ya, w - 2 * margen, altoArbol);
        ArbolHistoria.dibujar(g2, historia, margen + 6, ya + 4, w - 2 * margen - 12, altoArbol - 8, t);

        // La caja y lo que cuenta para el final, al lado del botón
        long libros = historia.enLibros();
        g2.setFont(Tema.JUEGO_SUBTITULO);
        String caja = "Caja: " + Dinero.corto(historia.caja());
        Lapiz.conBorde(g2, caja, margen + 6, h - 42, historia.caja() < 0 ? Lapiz.aclarar(Tema.PELIGRO, 0.4) : Tema.JUEGO_ORO,
                Tema.JUEGO_BORDE, 3);
        g2.setFont(Tema.NORMAL);
        String cuenta = libros == historia.caja() ? "" : "En los libros: " + Dinero.corto(libros)
                + " (la plata de Atigrardo sin declarar no cuenta). ";
        cuenta += libros < 0 ? "Si termina en rojo, la aerolínea quiebra."
                : "La gerencia quiere más de " + Dinero.corto(Economia.CAPITAL_INICIAL) + " al final.";
        Lapiz.conBorde(g2, Lapiz.recortar(g2.getFontMetrics(), cuenta, w - 2 * margen - seguir.getWidth() - 30), margen + 6, h - 16,
                libros < 0 ? Lapiz.aclarar(Tema.PELIGRO, 0.5) : Tema.JUEGO_TEXTO, Tema.JUEGO_BORDE, 2);
    }

    private static void tarjeta(Graphics2D g2, int x, int y, int w, int h) {
        if (!Sprites.marco(g2, "juego/dialogo", x, y, w, h)) {
            g2.setColor(Tema.JUEGO_BORDE);
            g2.fill(new RoundRectangle2D.Double(x - 3, y - 3, w + 6, h + 6, 24, 24));
            g2.setColor(Tema.DIALOGO_FONDO);
            g2.fill(new RoundRectangle2D.Double(x, y, w, h, 20, 20));
        }
    }

    private void dinero(Graphics2D g2, int x, int y, int w, int h, double tiempo) {
        g2.setFont(Tema.JUEGO_BOTON);
        g2.setColor(Tema.DIALOGO_TEXTO);
        g2.drawString("La plata", x + 20, y + 30);
        int n = cuentas.longitud();
        g2.setFont(Tema.NORMAL);
        FontMetrics fn = g2.getFontMetrics();
        Arreglo<String> notas = Lapiz.partir(fn, nota, w - 40);
        int altoNotas = Math.min(3, notas.longitud()) * (fn.getHeight() + 1);
        double paso = Math.min(38, (h - 46 - 46 - altoNotas - 22) / (double) n);
        java.awt.Font letra = paso > 28 ? Tema.NORMAL.deriveFont(17f) : Tema.NORMAL;
        java.awt.Font letraCifra = paso > 28 ? Tema.NEGRITA.deriveFont(17f) : Tema.NEGRITA;
        double yc = y + 58;
        for (int k = 0; k < n; k++) {
            double u = (tiempo - 0.5 - k * POR_CUENTA) / 0.25;
            if (u > 0) {
                Cuenta c = cuentas.obtener(k);
                double yk = yc + k * paso;
                Lapiz.conAlfa(g2, u, () -> {
                    g2.setFont(letra);
                    g2.setColor(Tema.DIALOGO_TEXTO);
                    g2.drawString(Lapiz.recortar(g2.getFontMetrics(), c.concepto(), w - 170), x + 20, (float) yk);
                    cifra(g2, c.valor(), x + w - 20, yk, letraCifra);
                });
            }
        }
        double yt = yc + n * paso + 4;
        double u = (tiempo - 0.5 - n * POR_CUENTA) / 0.6;
        if (u > 0) {
            g2.setColor(Tema.DIALOGO_BORDE);
            g2.fillRect(x + 20, (int) yt - 14, w - 40, 2);
            g2.setFont(Tema.JUEGO_SUBTITULO);
            g2.setColor(Tema.DIALOGO_TEXTO);
            g2.drawString(jornada.ganancia() >= 0 ? "Ganancia" : "Pérdida", x + 20, (float) yt + 18);
            cifra(g2, Math.round(jornada.ganancia() * Lapiz.suave(u)), x + w - 20, yt + 18, Tema.JUEGO_SUBTITULO);
            g2.setFont(Tema.NORMAL);
            g2.setColor(jornada.getLlegada() == Jornada.Llegada.CON_RESERVA ? Tema.DIALOGO_BORDE : Tema.PELIGRO);
            for (int k = 0; k < Math.min(3, notas.longitud()); k++) {
                g2.drawString(notas.obtener(k), x + 20, y + h - altoNotas + 4 + k * (fn.getHeight() + 1));
            }
        }
    }

    private static void cifra(Graphics2D g2, long valor, double derecha, double base, java.awt.Font fuente) {
        g2.setFont(fuente);
        String texto = (valor > 0 ? "+" : "") + Dinero.corto(valor);
        g2.setColor(valor >= 0 ? Tema.EXITO : Tema.PELIGRO);
        g2.drawString(texto, (float) (derecha - g2.getFontMetrics().stringWidth(texto)), (float) base);
    }

    private void negativos(Graphics2D g2, int x, int y, int w, int h, double tiempo, double t) {
        g2.setFont(Tema.JUEGO_BOTON);
        g2.setColor(Tema.DIALOGO_TEXTO);
        g2.drawString("Negativos del ciclo", x + 20, y + 30);
        Arreglo<Negativo> lista = historia.negativos();
        Etapa[] puestos = Etapa.puestos();
        int altoGlobo = dice == null ? 0 : 92;
        double paso = Math.min(36, (h - 48 - altoGlobo - 8) / (double) puestos.length);
        for (int k = 0; k < puestos.length; k++) {
            int cuantos = 0;
            long costo = 0;
            for (int i = 0; i < lista.longitud(); i++) {
                if (lista.obtener(i).etapa() == puestos[k]) {
                    cuantos += lista.obtener(i).cuantos();
                    costo += lista.obtener(i).costo();
                }
            }
            double u = (tiempo - 0.7 - k * 0.2) / 0.25;
            double yk = y + 58 + k * paso;
            int n = cuantos;
            long c = costo;
            int puesto = k;
            Lapiz.conAlfa(g2, u, () -> {
                double r = Math.min(13, paso / 2 - 1);
                g2.setColor(n == 0 ? Tema.PUESTO_HECHO : Tema.PELIGRO);
                g2.fill(new Ellipse2D.Double(x + 20, yk - 5 - r, 2 * r, 2 * r));
                Iconos.dibujar(g2, Iconos.de(puestos[puesto]), x + 20 + r, yk - 5, 1.2 * r, Color.WHITE);
                g2.setFont(Tema.NORMAL);
                g2.setColor(Tema.DIALOGO_TEXTO);
                g2.drawString(puestos[puesto].toString(), x + 56, (float) yk);
                g2.setFont(Tema.NEGRITA);
                String texto = n == 0 ? "limpio" : n + (c > 0 ? "   −" + Dinero.corto(c) : "");
                g2.setColor(n == 0 ? Tema.EXITO : Tema.PELIGRO);
                g2.drawString(texto, x + w - 20 - g2.getFontMetrics().stringWidth(texto), (float) yk);
            });
        }
        double ud = (tiempo - 1.2 - cuentas.longitud() * POR_CUENTA) / 0.4;
        if (dice != null && ud > 0) {
            int yg = y + h - altoGlobo;
            Lapiz.conAlfa(g2, ud, () -> {
                g2.setColor(Tema.DIALOGO_BORDE);
                g2.fillRect(x + 20, yg - 2, w - 40, 2);
                Personajes.cara(g2, dice.dibujo().isEmpty() ? "millonario" : dice.dibujo(), dice.gesto(), x + 54, yg + 44, 62,
                        t % 3 < 1.2, t);
                g2.setFont(Tema.NORMAL);
                FontMetrics fm = g2.getFontMetrics();
                g2.setColor(Tema.DIALOGO_TEXTO);
                Arreglo<String> renglones = Lapiz.partir(fm, dice.texto(), w - 124);
                for (int k = 0; k < Math.min(4, renglones.longitud()); k++) {
                    g2.drawString(renglones.obtener(k), x + 98, yg + 30 + k * (fm.getHeight() + 1));
                }
            });
        }
    }
}
