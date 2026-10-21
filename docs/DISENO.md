# Diseño del simulador de aerolínea

El simulador sigue el recorrido de un pasajero por el aeropuerto. Cada etapa
es un módulo, y cada módulo usa una estructura de datos distinta de las vistas en clase.

```
Asientos y sobreventa  →  Control de migración  →  Abordaje
  (arreglo dinámico)         (cola + pila)        (cola con prioridad)
```

## Módulos

| Módulo | Estructura | Lógica | Panel | Responsable |
|---|---|---|---|---|
| Asientos y sobreventa | `Matriz` (sobre `Arreglo`) | `simulacion/ModuloAsientos` | `gui/paneles/PanelAsientos` | por definir |
| Control de migración | `Cola` + `Pila` | `simulacion/ModuloMigracion` | `gui/paneles/PanelMigracion` | mromeroto |
| Abordaje | `ColaPrioridad` | `simulacion/ModuloAbordaje` | `gui/paneles/PanelAbordaje` | erick18-sr-k |

- **Asientos:** el avión es una matriz de asientos (filas x columnas). Los tiquetes
  vendidos van en un arreglo que puede crecer más allá de la capacidad: eso es la sobreventa.
- **Migración:** los pasajeros hacen fila (cola, en orden de llegada). El jugador, como
  oficial, revisa el pasaporte y, si hay maleta, la desempaca objeto por objeto (pila).
  Después aprueba o rechaza. Detalle en [MIGRACION.md](MIGRACION.md).
- **Abordaje:** en la sala, los pasajeros abordan por grupos: 1 asistencia especial,
  2 primera, 3 ejecutiva y 4 económica. Dentro de cada grupo, en orden de llegada.

## Estructuras de datos (`src/estructuras/datos/`)

| Estructura | Estado | La implementa |
|---|---|---|
| `Arreglo` | ✅ lista (traducción del código de clase) | — |
| `Lista` | ✅ lista (traducción del código de clase) | — |
| `Matriz` | ⬜ pendiente | módulo de asientos |
| `Pila` | ⬜ pendiente | módulo de migración |
| `Cola` | ⬜ pendiente | módulo de migración |
| `ColaPrioridad` | ⬜ pendiente | módulo de abordaje |

Los métodos pendientes lanzan `UnsupportedOperationException`. Al usarlos desde la GUI
sale abajo el mensaje "Pendiente de implementar: Clase.metodo", y así se sabe qué falta.

## Reglas del proyecto

1. **Nada de colecciones de `java.util`** (`ArrayList`, `LinkedList`, `Stack`, `Queue`,
   `PriorityQueue`, ...). Usamos nuestras estructuras de `datos/`, como en clase.
2. **La GUI llama a los módulos, nunca al revés.** `datos/`, `modelo/` y `simulacion/`
   no importan nada de Swing.
3. **Cada quien en sus archivos:** su estructura, su módulo y su panel. Si hay que cambiar
   algo compartido (`modelo/`, `Simulador`, `Tema`, `componentes/`), se avisa al grupo.
4. **Para dibujar,** se crea una subclase de `PanelLienzo` y se sobrescribe `dibujar(g2)`.
   `PanelInicio` tiene un ejemplo. Los colores y las fuentes salen siempre de `Tema`, y el
   dibujo se hace con los métodos de `PanelLienzo` (`dibujarSprite`, `dibujarCaja`...).
   Así, cuando pasemos a pixel art, el cambio se hace en un solo lugar
   (ver [recursos/LEEME.md](../recursos/LEEME.md)).
5. **Para agregar botones a un panel,** se usan `agregarTitulo` y `agregarBoton` de `PanelModulo`.

## Ideas para más adelante

- **Cola circular:** la banda de rayos X, con un número fijo de bandejas, o el carrusel
  de equipaje al llegar.
- **Pila:** la bodega del avión. La última maleta que se carga es la primera que se saca.
- **Lista:** una lista de espera (standby) para los que se quedan sin asiento por la sobreventa.
- **Ordenamiento** (burbuja, fusión, cajitas): el manifiesto de pasajeros ordenado.
