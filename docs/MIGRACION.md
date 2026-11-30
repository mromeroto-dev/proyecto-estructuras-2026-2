# Módulo de migración: versión 2

**Responsable:** mromeroto · **Estado:** versión 2 implementada (pasajeros con prioridad y frases,
reclamos y animaciones). En el modo libre funciona sola; en el modo historia se conecta con
asientos y abordaje (ver [Conexión con otros módulos](#conexión-con-otros-módulos-modo-historia))

## Resumen

El jugador es el oficial de migración. Los pasajeros hacen fila y pasan uno a uno a la
ventanilla, donde se revisa su pasaporte. Si llevan maleta, se desempaca objeto por objeto.
El jugador decide si aprueba o rechaza a cada pasajero. El sistema sabe cuál era la
respuesta correcta y lleva la cuenta de aciertos y errores (al estilo *Papers, Please*).

## Flujo

```
llega → FILA (cola) → VENTANILLA: pasaporte ─┬─ sin maleta ─────────────────────┐
                                             └─ con maleta → desempacar (pila) ─┤
                                                                                ▼
                                    APROBAR → aprobados (modo historia: viajan)
                                    RECHAZAR → rechazados
```

1. **Llega un pasajero:** se genera con datos aleatorios y se encola al final de la fila.
   Cada pasajero es un ícono con el color de su **prioridad** (la misma del abordaje:
   1 necesita asistencia, 2 clase de lujo, 3 clase económica). En migración la prioridad
   **no cambia el orden**: la fila es una cola normal.
2. **Llamar siguiente:** el primero de la fila pasa a la ventanilla. Solo hay uno a la vez.
3. **Ventanilla:** el pasajero dice una frase al azar (`FrasesPasajero`: unas típicas y otras
   con humor). Se muestran el **pasaporte** (nombre, vencimiento, visa y nacionalidad) y el
   **tiquete** (nombre y prioridad), para comparar los datos.
4. **Maleta** (solo si lleva): se revisa obligatoriamente, objeto por objeto.
   - *Sacar objeto*: saca el objeto de encima de la maleta y lo pone sobre la mesa (otra pila).
   - *Guardar objeto*: devuelve el objeto de encima de la mesa a la maleta (también como pila).
     Lo que ya se revisó y se guardó muestra su nombre; lo que no se ha sacado sigue como "?".
   - *Decomisar*: quita el último objeto sacado (el de encima de la mesa) y lo guarda en decomisados.
   - En la mesa los objetos quedan **al revés**: lo que estaba encima de la maleta queda abajo.
     Al guardarlos uno por uno, vuelven a la maleta en orden inverso al de la mesa, así que la
     maleta **queda como estaba**: dos inversiones se anulan.
   - Al decidir, lo que quedó en la mesa vuelve solo a la maleta (reempacar automático). A
     veces (25 % por defecto) el pasajero **reclama** al irse por el objeto de encima de la
     mesa, por ejemplo "¡Espere! Se me quedó algo en la mesa: cargador." Es solo un mensaje:
     no cambia aciertos ni errores.
   - La maleta cuenta como **revisada** cuando llegó a quedar vacía al menos una vez, aunque
     después se hayan guardado los objetos. Un objeto leve guardado de nuevo sin decomisar
     sigue contando como error al aprobar.
5. **Decisión:**
   - **Aprobar** solo se permite cuando la maleta ya se revisó completa (o si no lleva). Si
     no, sale el aviso "Termina de revisar la maleta antes de aprobar". El pasajero queda en aprobados.
   - **Rechazar** se puede en cualquier momento. El pasajero va a rechazados.
6. El sistema compara la decisión con la respuesta correcta y suma un acierto o un error.

### Animaciones

Solo cambian el dibujo (`LienzoMigracion`); el módulo ya hizo el cambio:

- El que **llega** entra por la derecha hasta el final de la fila. "Llegan 5" los hace llegar
  de a uno, y mientras tanto se puede seguir atendiendo.
- El que se **llama** baja de la fila a la ventanilla mientras los demás avanzan un puesto.
- Al **decidir**, el pasaporte recibe un sello de APROBADO o RECHAZADO (y, si reclama, se ve su
  reclamo en su globo, como la frase con la que llegó). Si se llama al siguiente mientras
  reclama, el siguiente espera al frente de la fila hasta que el reclamo se alcance a leer.

## Reglas (la respuesta correcta)

Se debe **rechazar** si se cumple cualquiera de estas condiciones:

- El pasaporte está **vencido** (fecha de vencimiento anterior a la fecha del simulador).
- El **nombre del pasaporte** no coincide con el del tiquete.
- La **nacionalidad necesita visa** y el pasajero no la tiene (lista fija en el código,
  por ejemplo Ecuador).
- La maleta tiene un objeto **prohibido grave**.

En cualquier otro caso se debe **aprobar**. Además:

- Un objeto **prohibido leve** no es motivo de rechazo, pero hay que **decomisarlo**.
  Aprobar sin decomisarlo cuenta como error.
- Rechazar a alguien que solo traía un objeto leve también cuenta como error.

En pantalla se muestran estas reglas y la lista de objetos prohibidos, como el manual del
oficial: una hoja sobre la mesa, bajo los papeles del pasajero. Si no cabe completa, se ve
entera al pasar el mouse. Los objetos **no** vienen marcados: el jugador tiene que reconocerlos.

## Datos

**Pasaporte** (nuevo): número, nombre, nacionalidad, fecha de vencimiento y si tiene visa. En
pantalla no se muestra el número, que no sirve para ninguna regla.
- Por defecto, unos **3 de cada 4** vienen en regla. El resto trae **un** problema: vencido
  (9 %), nombre distinto al del tiquete (8 %) o sin visa (8 %). En el caso "sin visa", el
  pasajero pasa a ser de un país que la necesita (`ReglasMigracion.NECESITAN_VISA`).

**Expediente** (nuevo): junta lo que presenta el pasajero: el `Pasajero` (que hace de tiquete),
su `Pasaporte` y su maleta (o `null`). Así migración no tiene que modificar `Pasajero`.

**Prioridad:** sale del tiquete con `Grupo.de(pasajero)` (en `modelo/Grupo`): asistencia si la
necesita, lujo si viaja en primera o ejecutiva y, si no, económica.

**Maleta** (nueva): una `Pila` de objetos. Cada objeto tiene un nombre y un tipo:
`PERMITIDO`, `PROHIBIDO_LEVE` o `PROHIBIDO_GRAVE`.
- Más o menos **la mitad** de los pasajeros lleva maleta, con **3 a 7 objetos**.
- Casi siempre todo es permitido. De vez en cuando aparece uno leve y, más raro, uno grave.
- El catálogo está en **`recursos/textos/objetos.txt`**, con una sección por tipo
  (`[permitidos]`, `[leves]` y `[graves]`) y un objeto por línea. Se puede editar sin tocar el
  código: el generador solo usa lo que diga el archivo, y el manual del oficial se arma con él.
  Si el archivo falta o una sección queda vacía, se usa la lista de siempre
  (`ReglasMigracion`). El que viene con el proyecto:

| Permitidos | Prohibidos leves (se decomisan) | Prohibidos graves (rechazo) |
|---|---|---|
| ropa, zapatos, cepillo de dientes, libro, cargador, portátil, sombrero vueltiao, gafas de sol | botella de agua grande, tijeras, encendedor, fruta fresca, queso, vino | fuegos artificiales, navaja grande, gas pimienta, bengala |

- Cada objeto puede tener su **sprite** en `recursos/sprites/objetos/`, con el nombre del objeto
  en minúsculas, sin tildes y con `_` en vez de espacios: "navaja grande" →
  `objetos/navaja_grande.png` (32×32 sugerido; sirve cualquier tamaño cuadrado). La maleta y la
  mesa son cuadrículas de 2 × 5 casillas que se llenan desde abajo, y en cada casilla va el dibujo
  grande del objeto con su nombre debajo (agrandado o achicado a un múltiplo exacto, para que se
  vea nítido). Si no hay sprite, se dibuja un paquete amarrado, igual para todos.

Todas las probabilidades se ajustan desde la sección **Configuración** del menú, mientras la
simulación corre, y aplican a los pasajeros que lleguen después. Los valores por defecto están
en `ConfiguracionMigracion`, que además impide combinaciones sin sentido: los tres problemas
del pasaporte no pasan de 100 % y el mínimo de objetos no pasa del máximo. Ahí también está la
probabilidad de que el pasajero reclame lo que quedó en la mesa.

## Estructuras que se usan

| Dónde | Estructura | Para qué |
|---|---|---|
| Fila de migración | `Cola<Expediente>` | se atiende en orden de llegada |
| Maleta de cada pasajero | `Pila<ObjetoMaleta>` | lo último empacado sale primero |
| Mesa de revisión | `Pila<ObjetoMaleta>` | lo que se va sacando (queda en orden inverso); al reempacar se restaura el orden |
| Decomisados | `Arreglo<ObjetoMaleta>` | registro de lo que se quitó |
| Aprobados y rechazados | `Arreglo<Expediente>` | registro de las decisiones |

## Archivos

| Archivo | Qué tiene |
|---|---|
| `datos/Cola.java`, `datos/Pila.java` | las estructuras, sobre la `Lista` de clase |
| `modelo/Pasaporte.java`, `modelo/ObjetoMaleta.java`, `modelo/Expediente.java` | los datos |
| `simulacion/ReglasMigracion.java` | las reglas y el manual (visas, y los objetos que lee de `recursos/textos/objetos.txt`) |
| `simulacion/ConfiguracionMigracion.java` | las probabilidades (valores por defecto y límites) |
| `simulacion/GeneradorExpedientes.java` | expedientes aleatorios según la configuración, y las frases |
| `simulacion/FrasesPasajero.java` | lo que dicen los pasajeros (frases y reclamos); se pueden agregar más |
| `simulacion/ModuloMigracion.java` | la lógica: fila, ventanilla, maleta, decisión y puntaje |
| `gui/paneles/PanelMigracion.java` | los botones |
| `gui/paneles/LienzoMigracion.java` | el dibujo de la pantalla |
| `gui/paneles/PanelConfiguracion.java` | la pantalla de configuración (sección Migración) |
| `gui/componentes/Deslizador.java` | deslizador dibujado a mano, reutilizable |

## Pantalla (boceto; la versión real se ve en la aplicación y en el manual)

```
┌ Controles ───────┐ ┌──────────────────────────────────────────────────────────────┐
│ Fila             │ │ FILA  (o) (o) (o) (o) (+3)                 Aciertos · Errores │
│ [Llega pasajero] │ │      Ana Luis Sofía Juan  más                                │
│ [Llegan 5]       │ │ VENTANILLA · hoy ...    Aprobados · Rechazados · Decomisados │
│ [Llamar sig.]    │ │ (o) «Vengo por turismo.»                                     │
│ Maleta           │ │ ╔═ la mesa del oficial ═══════════════════════════════════╗ │
│ [Sacar objeto]   │ │ ║ ┌─ PASAPORTE ──────┐  MALETA (3)     SOBRE LA MESA (2)  ║ │
│ [Guardar objeto] │ │ ║ │ Nombre ...       │  ┌───┬┬────┐   ┌ ─ ─ ─ ─ ─ ─ ─ ┐  ║ │
│ [Decomisar]      │ │ ║ │ Vence ... Visa:No│  │  ·    ·  │      ·       ·      ║ │
│ Decisión         │ │ ║ └──────────────────┘  │  ·    ·  │   │  ·       ·   │  ║ │
│ [Aprobar]        │ │ ║ ┌─ TIQUETE ────────┐  │ cima     │      ·       ·      ║ │
│ [Rechazar]       │ │ ║ └──────────────────┘  │ [?]   ·  │   │  ·      cima │  ║ │
│                  │ │ ║ ┌─ MANUAL ─────────┐  │ [?]  [?] │    [▣]      [▣]     ║ │
│                  │ │ ║ │ graves, leves... │  └──────────┘   └libro─cargador┘  ║ │
│                  │ │ ╚═══════════════════════════════════════════════════════╝ │
└──────────────────┘ └──────────────────────────────────────────────────────────────┘
```

## Conexión con otros módulos (modo historia)

En el modo libre, migración funciona sola: los pasajeros salen del generador y los aprobados se
quedan en el módulo. En el modo historia (`simulacion/Historia`, ver [DISENO.md](DISENO.md)):

- **Entrada:** la fila es una muestra de los pasajeros del avión elegido en Asientos (del 5 % al
  10 % de los asientos, repartida por zonas). Llegan con `ModuloMigracion.llegarAFila(expediente)`,
  y cada uno trae su asiento, que se ve en el tiquete, y la clase de esa zona.
- **Salida hacia abordaje:** al decidir sobre el último, la jornada cuenta los aprobados de cada
  zona (`ModuloMigracion.aprobado(k)`) y arma el manifiesto: en cada zona viaja la misma
  proporción de aprobados que hubo en su muestra.
- **Cada jornada empieza de cero** con `ModuloMigracion.reiniciar(fecha)`, un día después de la
  anterior.

## Fuera de esta versión

Quedan en [IDEAS.md](IDEAS.md): reglas que cambian cada día, contrabando absurdo, colados,
perro detector, varias ventanillas y deshacer. Los sprites ya se pueden poner (la mesa, la
maleta, los papeles y un ícono por objeto; ver [recursos/LEEME.md](../recursos/LEEME.md)).

## Pasos

1. ✅ Aprobar el plan.
2. ✅ Implementar `Cola` y `Pila`.
3. ✅ Datos, reglas y generador.
4. ✅ Lógica del módulo.
5. ✅ Dibujo de la pantalla.
6. ✅ Conectar con los demás módulos (modo historia).
