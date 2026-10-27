# Diseño del simulador de aerolínea

El simulador sigue el recorrido de un pasajero por el aeropuerto. Cada etapa
es un módulo, y cada módulo usa una estructura de datos distinta de las vistas en clase.

```
     Asientos       →  Control de migración  →  Abordaje
(arreglo dinámico)        (cola + pila)        (cola con prioridad)
```

## Módulos

| Módulo | Estructura | Lógica | Panel | Responsable |
|---|---|---|---|---|
| Asientos | `Matriz` (sobre `Arreglo`) | `simulacion/ModuloAsientos` | `gui/paneles/PanelAsientos` | HannaMesa |
| Control de migración | `Cola` + `Pila` | `simulacion/ModuloMigracion` | `gui/paneles/PanelMigracion` | mromeroto |
| Abordaje | `ColaPrioridad` | `simulacion/ModuloAbordaje` | `gui/paneles/PanelAbordaje` | erick18-sr-k |

- **Asientos:** se elige uno de cinco modelos de avión y con eso se arma su mapa de asientos,
  una matriz dinámica (filas x columnas, con un pasillo cada tres asientos). Se le pueden
  agregar o quitar filas, y se calcula el valor de vender todos los tiquetes a un precio dado.
  La sobreventa quedó como idea para más adelante (ver [IDEAS.md](IDEAS.md)).
- **Migración:** los pasajeros hacen fila (cola, en orden de llegada), cada uno con el color de
  su prioridad (la misma del abordaje, aunque aquí no cambia el orden) y una frase al llegar a la
  ventanilla. El jugador, como oficial, revisa el pasaporte y, si hay maleta, la desempaca objeto
  por objeto (pila). Después aprueba o rechaza. Detalle en [MIGRACION.md](MIGRACION.md).
- **Abordaje:** se llena el avión elegido en Asientos con un pasajero por asiento, cada uno de
  un grupo al azar (por defecto 70 % económica, 20 % clase de lujo y 10 % necesita asistencia;
  se cambia en Configuración). Después los pasajeros llegan a la sala, en el orden de sus
  asientos (una `Cola`), y cada uno entra a la `ColaPrioridad` en el lugar que le corresponde.
  Suben por prioridad: primero asistencia, luego lujo y por último económica; dentro de cada
  grupo, en orden de llegada. Una `Matriz` guarda qué pasajero va en cada asiento. El lienzo
  dibuja la cola con prioridad junto al avión y anima cada llegada (el pasajero sube hasta su
  puesto) y cada abordaje (el del frente cruza la pasarela y camina hasta su asiento).

## Estructuras de datos (`src/estructuras/datos/`)

| Estructura | Estado | La implementa |
|---|---|---|
| `Arreglo` | ✅ lista (traducción del código de clase) | — |
| `Lista` | ✅ lista (traducción del código de clase) | — |
| `Matriz` | ✅ lista (un `Arreglo` de `Arreglo`) | módulo de asientos |
| `Pila` | ✅ lista (sobre `Lista`) | módulo de migración |
| `Cola` | ✅ lista (sobre `Lista`) | módulo de migración |
| `ColaPrioridad` | ✅ lista (lista enlazada ordenada por prioridad) | módulo de abordaje |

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
6. **Los ajustes de cada módulo** (probabilidades, cantidades...) van en la sección
   **Configuración** (`PanelConfiguracion`), que ya tiene las de migración y abordaje como ejemplo.

## Ideas para más adelante

Están en [IDEAS.md](IDEAS.md).
