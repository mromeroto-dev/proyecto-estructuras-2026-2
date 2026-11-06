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
| Abordaje | `ColaPrioridad` | `simulacion/ModuloAbordaje` | `gui/paneles/PanelAbordaje` | mromeroto |

- **Asientos:** se elige uno de cinco modelos de avión y con eso se arma su mapa de asientos,
  una matriz dinámica (filas x columnas, con un pasillo cada tres asientos). Se le pueden
  agregar o quitar filas, y se calcula el valor de vender todos los tiquetes a un precio dado.
  El avión se divide en zonas por rangos de filas: adelante clase de lujo, luego asistencia y el
  resto económica. Cada modelo trae sus rangos por defecto y se cambian con los botones − y +.
  La sobreventa quedó como idea para más adelante (ver [IDEAS.md](IDEAS.md)).
- **Migración:** los pasajeros hacen fila (cola, en orden de llegada), cada uno con el color de
  su prioridad (la misma del abordaje, aunque aquí no cambia el orden) y una frase al llegar a la
  ventanilla. El jugador, como oficial, revisa el pasaporte y, si hay maleta, la desempaca objeto
  por objeto (pila). Después aprueba o rechaza. Detalle en [MIGRACION.md](MIGRACION.md).
- **Abordaje:** se llena el avión elegido en Asientos con un pasajero por asiento, y el grupo
  de cada uno es la zona de su asiento. Después los pasajeros llegan a la sala en desorden (el
  orden se sortea y se guarda en una `Cola`), y cada uno entra a la `ColaPrioridad`, que tiene
  una cola por grupo. Suben por prioridad: primero asistencia, luego lujo y por último
  económica; dentro de cada grupo, en orden de llegada. Una `Matriz` guarda qué pasajero va en
  cada asiento. El lienzo dibuja la cola con prioridad junto al avión y anima cada llegada (el
  pasajero sube hasta su puesto) y cada abordaje (el del frente cruza la pasarela y camina
  hasta su asiento).
- **Grupos:** `modelo/Grupo` (asistencia, lujo y económica, con su prioridad) es la zona del
  asiento, el grupo de abordaje y la prioridad que muestra el tiquete en migración.
- **Retratos:** cada pasajero tiene una `modelo/Figura` (su `Sexo` y un número de 1 a 30), que
  coincide con el sexo de su nombre. `gui/Retratos` carga los sprites de
  `recursos/sprites/pasajeros/` y, mientras no existan, se dibuja el ícono de siempre.

## Estructuras de datos (`src/estructuras/datos/`)

| Estructura | Estado | La implementa |
|---|---|---|
| `Arreglo` | ✅ lista (traducción del código de clase) | — |
| `Lista` | ✅ lista (traducción del código de clase) | — |
| `Matriz` | ✅ lista (un `Arreglo` de `Arreglo`) | módulo de asientos |
| `Pila` | ✅ lista (sobre `Lista`) | módulo de migración |
| `Cola` | ✅ lista (sobre `Lista`) | módulo de migración |
| `ColaPrioridad` | ✅ lista (una `Cola` por nivel de prioridad: encolar O(1), desencolar O(k)) | módulo de abordaje |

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
