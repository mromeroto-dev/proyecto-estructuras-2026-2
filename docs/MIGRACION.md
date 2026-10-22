# Módulo de migración: versión 1

**Responsable:** mromeroto · **Estado:** versión 1 implementada, funciona sola, sin conectar con
los otros módulos (ver [Conexión con otros módulos](#conexión-con-otros-módulos-pendiente))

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
                                    APROBAR → aprobados (más adelante: sala de abordaje)
                                    RECHAZAR → rechazados
```

1. **Llega un pasajero:** se genera con datos aleatorios y se encola al final de la fila.
2. **Llamar siguiente:** el primero de la fila pasa a la ventanilla. Solo hay uno a la vez.
3. **Ventanilla:** se muestran el **pasaporte** y el **tiquete**, para comparar los datos.
4. **Maleta** (solo si lleva): se revisa obligatoriamente, objeto por objeto.
   - *Sacar objeto*: saca el objeto de encima de la maleta y lo pone sobre la mesa (otra pila).
   - *Guardar objeto*: devuelve el objeto de encima de la mesa a la maleta (también como pila).
     Lo que ya se revisó y se guardó muestra su nombre; lo que no se ha sacado sigue como "?".
   - *Decomisar*: quita el último objeto sacado (el de encima de la mesa) y lo guarda en decomisados.
   - En la mesa los objetos quedan **al revés**: lo que estaba encima de la maleta queda abajo.
     Al guardarlos uno por uno, vuelven a la maleta en orden inverso al de la mesa, así que la
     maleta **queda como estaba**: dos inversiones se anulan.
   - Al decidir, lo que quedó en la mesa vuelve solo a la maleta (reempacar automático).
   - La maleta cuenta como **revisada** cuando llegó a quedar vacía al menos una vez, aunque
     después se hayan guardado los objetos. Un objeto leve guardado de nuevo sin decomisar
     sigue contando como error al aprobar.
5. **Decisión:**
   - **Aprobar** solo se permite cuando la maleta ya se revisó completa (o si no lleva). Si
     no, sale el aviso "Termina de revisar la maleta antes de aprobar". El pasajero queda en aprobados.
   - **Rechazar** se puede en cualquier momento. El pasajero va a rechazados.
6. El sistema compara la decisión con la respuesta correcta y suma un acierto o un error.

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
oficial. Los objetos **no** vienen marcados: el jugador tiene que reconocerlos.

## Datos

**Pasaporte** (nuevo): número, nombre, nacionalidad, fecha de vencimiento y si tiene visa.
- Por defecto, unos **3 de cada 4** vienen en regla. El resto trae **un** problema: vencido
  (9 %), nombre distinto al del tiquete (8 %) o sin visa (8 %). En el caso "sin visa", el
  pasajero pasa a ser de un país que la necesita (`ReglasMigracion.NECESITAN_VISA`).

**Expediente** (nuevo): junta lo que presenta el pasajero: el `Pasajero` (que hace de tiquete),
su `Pasaporte` y su maleta (o `null`). Así migración no tiene que modificar `Pasajero`.

**Maleta** (nueva): una `Pila` de objetos. Cada objeto tiene un nombre y un tipo:
`PERMITIDO`, `PROHIBIDO_LEVE` o `PROHIBIDO_GRAVE`.
- Más o menos **la mitad** de los pasajeros lleva maleta, con **3 a 7 objetos**.
- Casi siempre todo es permitido. De vez en cuando aparece uno leve y, más raro, uno grave.
- Catálogo inicial (ajustable):

| Permitidos | Prohibidos leves (se decomisan) | Prohibidos graves (rechazo) |
|---|---|---|
| ropa, zapatos, cepillo de dientes, libro, cargador, portátil, sombrero vueltiao, gafas de sol | botella de agua grande, tijeras, encendedor, fruta fresca, queso | fuegos artificiales, navaja grande, gas pimienta, bengala |

Todas las probabilidades se ajustan desde la sección **Configuración** del menú, mientras la
simulación corre, y aplican a los pasajeros que lleguen después. Los valores por defecto están
en `ConfiguracionMigracion`, que además impide combinaciones sin sentido: los tres problemas
del pasaporte no pasan de 100 % y el mínimo de objetos no pasa del máximo.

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
| `simulacion/ReglasMigracion.java` | las reglas y el manual (listas de visas y objetos) |
| `simulacion/ConfiguracionMigracion.java` | las probabilidades (valores por defecto y límites) |
| `simulacion/GeneradorExpedientes.java` | expedientes aleatorios según la configuración |
| `simulacion/ModuloMigracion.java` | la lógica: fila, ventanilla, maleta, decisión y puntaje |
| `gui/paneles/PanelMigracion.java` | los botones |
| `gui/paneles/LienzoMigracion.java` | el dibujo de la pantalla |
| `gui/paneles/PanelConfiguracion.java` | la pantalla de configuración (sección Migración) |
| `gui/componentes/Deslizador.java` | deslizador dibujado a mano, reutilizable |

## Pantalla (boceto inicial; la versión real se ve en la aplicación)

```
┌ Controles ───────┐ ┌──────────────────────────────────────────────────────────┐
│ Fila             │ │ FILA                VENTANILLA            MALETA │ MESA   │
│ [Llega pasajero] │ │ ▢ ▢ ▢ ▢ ▢ →        ┌─ Pasaporte ──────┐    ▢     │  ▢     │
│ [Llamar sig.]    │ │                    │ Nombre ...       │    ▢     │  ▢     │
│                  │ │                    │ Nacionalidad ... │    ▢     │        │
│ Maleta           │ │                    │ Vence ...  Visa ✓│          │        │
│ [Sacar objeto]   │ │                    └──────────────────┘                   │
│ [Decomisar]      │ │                    Tiquete: Nombre ...                    │
│                  │ │                                                           │
│ Decisión         │ │ MANUAL: reglas + objetos prohibidos     Aciertos 7 · Errores 1 │
│ [Aprobar]        │ │                                                           │
│ [Rechazar]       │ └──────────────────────────────────────────────────────────┘
└──────────────────┘
```

## Conexión con otros módulos (pendiente)

Por ahora migración funciona sola. No modifica la lógica de los demás: solo agrega archivos
nuevos, un método más en `PanelLienzo` (`dibujarCaja` con fuente) y la entrada
"Configuración" del menú en `VentanaPrincipal`, sin cambiar nada de lo que ya existía.
Para conectarlo más adelante:

- **Entrada:** en vez de generar pasajeros, recibirlos de otro módulo con
  `ModuloMigracion.llegarAFila(expediente)`, que ya existe.
- **Salida hacia abordaje:** en `ModuloMigracion.decidir`, al aprobar, llamar a
  `simulador.getAbordaje().llegarASala(expediente.getPasajero())`, acordándolo con Erick.

## Fuera de la versión 1

Quedan en [IDEAS.md](IDEAS.md): reglas que cambian cada día, contrabando absurdo, colados,
perro detector, varias ventanillas, deshacer, sprites y animaciones.

## Pasos

1. ✅ Aprobar el plan.
2. ✅ Implementar `Cola` y `Pila`.
3. ✅ Datos, reglas y generador.
4. ✅ Lógica del módulo.
5. ✅ Dibujo de la pantalla.
6. ⬜ Conectar con los demás módulos.
