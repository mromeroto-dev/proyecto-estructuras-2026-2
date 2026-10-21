# Módulo de migración: plan de la versión 1

**Responsable:** mromeroto · **Estado:** plan por aprobar (todavía no hay código de esto)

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
                                    APROBAR → sala de abordaje (módulo de Erick)
                                    RECHAZAR → rechazados
```

1. **Llega un pasajero:** se genera con datos aleatorios y se encola al final de la fila.
2. **Llamar siguiente:** el primero de la fila pasa a la ventanilla. Solo hay uno a la vez.
3. **Ventanilla:** se muestran el **pasaporte** y el **tiquete**, para comparar los datos.
4. **Maleta** (solo si lleva): se revisa obligatoriamente, objeto por objeto.
   - *Sacar objeto*: saca el objeto de encima de la maleta y lo pone sobre la mesa (otra pila).
   - *Decomisar*: quita el último objeto sacado (el de encima de la mesa) y lo guarda en decomisados.
   - En la mesa los objetos quedan **al revés**: lo que estaba encima de la maleta queda abajo.
   - Al decidir, lo de la mesa se devuelve a la maleta (reempacar). Como se vuelve a pasar de
     una pila a otra, el orden se invierte otra vez y la maleta **queda como estaba**.
5. **Decisión:**
   - **Aprobar** solo se habilita cuando la maleta ya se revisó completa (o si no lleva).
     El pasajero pasa a abordaje con `simulador.getAbordaje().llegarASala(p)`.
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
- Unos **3 de cada 4** vienen en regla. El resto trae **un** problema: vencido, nombre
  distinto al del tiquete o sin visa cuando la necesita.

**Maleta** (nueva): una `Pila` de objetos. Cada objeto tiene un nombre y un tipo:
`PERMITIDO`, `PROHIBIDO_LEVE` o `PROHIBIDO_GRAVE`.
- Más o menos **la mitad** de los pasajeros lleva maleta, con **3 a 7 objetos**.
- Casi siempre todo es permitido. De vez en cuando aparece uno leve y, más raro, uno grave.
- Catálogo inicial (ajustable):

| Permitidos | Prohibidos leves (se decomisan) | Prohibidos graves (rechazo) |
|---|---|---|
| ropa, zapatos, cepillo de dientes, libro, cargador, portátil, sombrero vueltiao, gafas de sol | botella de agua grande, tijeras, encendedor, fruta fresca, queso | fuegos artificiales, navaja grande, gas pimienta, bengala |

Todas las probabilidades quedan como constantes en el generador, para ajustarlas fácil.

## Estructuras que se usan

| Dónde | Estructura | Para qué |
|---|---|---|
| Fila de migración | `Cola<Pasajero>` | se atiende en orden de llegada |
| Maleta de cada pasajero | `Pila<ObjetoMaleta>` | lo último empacado sale primero |
| Mesa de revisión | `Pila<ObjetoMaleta>` | lo que se va sacando (queda en orden inverso); al reempacar se restaura el orden |
| Decomisados | `Arreglo<ObjetoMaleta>` | registro de lo que se quitó |
| Rechazados | `Arreglo<Pasajero>` | registro de los que no pasaron |

## Pantalla (boceto)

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

## Cambios en archivos compartidos (avisar al grupo)

- `modelo/`: nuevas clases `Pasaporte` y `ObjetoMaleta` (con su tipo). `Pasajero` pasa a
  tener un `Pasaporte`, con el número y la nacionalidad dentro, y opcionalmente una maleta.
  Son cambios que agregan cosas: lo que usa abordaje (clase y asistencia especial) no cambia.
- `simulacion/GeneradorPasajeros`: genera también el pasaporte (a veces con problemas) y la maleta.
- **Con Erick:** migración llama a `ModuloAbordaje.llegarASala(p)` con cada aprobado.
  Su pantalla mantiene por ahora su propio botón para hacer llegar pasajeros, para poder probar sola.

## Fuera de la versión 1

Quedan en [IDEAS.md](IDEAS.md): reglas que cambian cada día, contrabando absurdo, colados,
perro detector, varias ventanillas, deshacer, sprites y animaciones.

## Pasos

1. Aprobar este plan (PR).
2. Actualizar los esqueletos: `Pasaporte`, `ObjetoMaleta`, generador, `ModuloMigracion` y `PanelMigracion`.
3. Implementar `Cola` y `Pila` (mromeroto).
4. Implementar la lógica del módulo y el dibujo de la pantalla.
