# AutoPartesPro — Sistema de Gestión de Repuestos, Clientes y Ventas

Aplicación de escritorio desarrollada en **Kotlin Multiplatform (KMP)** con **Compose Multiplatform (Material 3)** para la asignatura **INF-223 Programación Avanzada (Evaluación Unidad 3)** de la **Universidad Católica del Maule (UCM)**.

**Integrantes (Sección 2):** Vicente González · Gonzalo Fuenzalida · Matías Saldías · Franco Gajardo

---

## Tabla de Contenidos

1. [Problema a Resolver y Usuarios del Sistema](#problema-a-resolver-y-usuarios-del-sistema)
2. [Descripción y Alcance de la Implementación](#descripción-y-alcance-de-la-implementación)
3. [Entidades Involucradas](#entidades-involucradas)
4. [Patrones de Diseño Aplicados](#patrones-de-diseño-aplicados)
5. [Estructura Modular del Proyecto](#estructura-modular-del-proyecto)
6. [Diagrama de Clases UML](#diagrama-de-clases-uml)
7. [Persistencia de Datos y Manejo de Errores](#persistencia-de-datos-y-manejo-de-errores)
8. [Requisitos e Instrucciones de Ejecución](#requisitos-e-instrucciones-de-ejecución)

---

## Problema a Resolver y Usuarios del Sistema

Las tiendas y mesones de venta de repuestos automotrices suelen gestionar su inventario de piezas **originales (OEM)** y **alternativas (genéricas)**, los clientes particulares y talleres mecánicos en convenio, y el historial de ventas mediante planillas dispersas o registros manuales. Esto provoca descalces de stock, errores en el cálculo de márgenes/descuentos y pérdida de trazabilidad al anular ventas.

**AutoPartesPro** reemplaza esos registros por una **aplicación gráfica de escritorio nativa (Desktop JVM)**, prescindiendo completamente de la consola e integrando operaciones **CRUD completas**, validaciones en vivo, persistencia permanente en disco y arquitectura desacoplada por capas.

* **Usuarios objetivo:** Vendedores de mesón y encargados de bodega/inventario de locales automotrices que necesitan consultar stock, cotizar según tipo de pieza y convenio del cliente, procesar compras con boleta unificada y monitorear los productos con mayor salida.

---

## Descripción y Alcance de la Implementación

### Funcionalidades cubiertas (CRUD completo + Reglas de negocio)

* **Dashboard e Inicio (`PantallaInicio`):**
  * Tarjetas KPI en tiempo real: total de repuestos en catálogo, clientes registrados, boletas emitidas, piezas vendidas y monto total recaudado con descuentos aplicados.
  * **Gráfico de barras horizontales "Top Repuestos Más Vendidos" (Top 5):** calcula y escala proporcionalmente las piezas con mayor volumen de ventas completadas.
  * Cambio dinámico entre **Tema Oscuro / Tema Claro** y botón de salida controlada desde la barra superior.
* **Gestión de Repuestos (`PantallaRepuestos`):**
  * **Create:** Diálogo modal para registrar repuestos **Originales (OEM automático)** (garantía en meses) o **Alternativos** (fabricante genérico, kit de instalación), con validación en vivo de formato SKU (`SKU-XXX`), costo base positivo, stock `>= 0`, bloqueo del carácter `;` y botones Guardar / Limpiar / Cancelar.
  * **Read:** Listado reactivo con botón filtro cíclico por tipo (**Cualquiera / Original / Alternativo**) y búsqueda en tiempo real por SKU, nombre o marca, mostrando el tipo (`ORIGINAL (OEM)` / `ALTERNATIVO`), atributos polimórficos, stock y precio de venta calculado.
  * **Update:** Diálogo dedicado para variar stock (`+N` / `-N` impidiendo saldo negativo) y diálogo de edición completa de atributos y tipo (`ORIGINAL` ↔ `ALTERNATIVO`) conservando SKU y stock.
  * **Delete:** Eliminación con confirmación previa e integridad referencial (bloquea el borrado si existen ventas asociadas).
* **Gestión de Clientes (`PantallaClientes`):**
  * **Create:** Registro validando **RUT chileno (algoritmo Módulo 11)**, normalización de puntos/mayúsculas, nombre sin `;` y teléfono de 8 dígitos (`+56 9`), eligiendo entre Cliente Particular o Taller Mecánico (10% dcto.).
  * **Read:** Listado interactivo con búsqueda por RUT normalizado (con o sin puntos), nombre o teléfono.
  * **Update:** Edición de nombre, teléfono y cambio dinámico de convenio comercial (`Particular` ↔ `Taller Mecánico`) en ejecución.
  * **Delete:** Eliminación con confirmación previa y bloqueo si el cliente posee historial de compras.
* **Punto de Venta e Historial (`PantallaVentas`):**
  * **Create:** Carrito de compras en 2 columnas con botones `-`/`+` y **campo numérico editable validado contra el stock disponible**, buscador de clientes con menú desplegable sin pérdida de foco, cálculo automático de descuentos según Strategy y emisión de **boleta conjunta unificada**.
  * **Read:** Historial de compras con total recaudado, buscador por ID/cliente/repuesto y visor de comprobante individual.
  * **Delete / Anulación:** Anulación de ventas con diálogo de confirmación, restituyendo automáticamente las unidades al stock y actualizando los archivos locales.

---

## Entidades Involucradas

| Entidad / Clase | Paquete | Rol en el Sistema |
| :--- | :--- | :--- |
| **`Repuesto`** *(abstracta)* | `cl.ucm.autopartes.modelo` | Clase base del catálogo automotriz. Encapsula `codigoSKU`, `nombre`, `marca`, `costoBase` y `stock` (`private set`), y define los métodos polimórficos `calcularPrecioVenta()` y `obtenerFichaTecnica()`. |
| **`RepuestoOriginal`** | `cl.ucm.autopartes.modelo` | Subclase de `Repuesto`. Modela piezas certificadas con `garantiaMeses` y `certificadoOEM`. Aplica un 45% de margen comercial más recargo fijo de `$15.000` si posee certificación OEM. |
| **`RepuestoAlternativo`** | `cl.ucm.autopartes.modelo` | Subclase de `Repuesto`. Modela piezas genéricas con `fabricanteGenerico` e `incluyeKitInstalacion`. Aplica un 25% de margen comercial más `$4.500` si incluye kit de instalación. |
| **`EstrategiaDescuento`** *(interfaz)* | `cl.ucm.autopartes.modelo` | Contrato de cálculo de descuentos comerciales implementado por `DescuentoParticular` (0%) y `DescuentoTaller` (10%). |
| **`Cliente`** | `cl.ucm.autopartes.modelo` | Modela al comprador (particular o taller). Delega el cálculo de beneficios a su `EstrategiaDescuento` e incluye validadores de RUT (Módulo 11), normalización y teléfono en su `companion object`. |
| **`Venta`** | `cl.ucm.autopartes.modelo` | Clase de asociación entre `Cliente` y `Repuesto`. Calcula `montoTotal` usando polimorfismo + Strategy, gestiona el estado `completada` (`private set`) y genera comprobantes individuales y boletas conjuntas. |
| **`RepuestoFactory`** | `cl.ucm.autopartes.factory` | Fábrica creacional (`object` Singleton + Factory Method) que instancia `RepuestoOriginal` o `RepuestoAlternativo` según el tipo solicitado. |
| **`AutoPartesPro`** | `cl.ucm.autopartes.servicio` | Gestor de lógica de negocio y colecciones en memoria (`repuestos`, `clientes`, `ventas` encapsuladas como `private` y expuestas mediante copias `toList()`), más cálculo del ranking Top 5. |
| **`AutoPartesConexion`** | `cl.ucm.autopartes.servicio` | Fachada estructural (Facade) que coordina la GUI con `AutoPartesPro`, `RepuestoFactory` y `RepositorioAutoPartes`, garantizando rollback transaccional RAM ↔ Disco. |
| **`RepositorioAutoPartes`** *(abstracta)* | `cl.ucm.autopartes.datos` | Contrato abstracto de persistencia definido en `commonMain` (con registro de avisos de carga) para desacoplar la lógica compartida del sistema de archivos JVM. |
| **`RepositorioArchivoAutoPartes`** | `cl.ucm.autopartes` *(desktopApp)* | Implementación concreta JVM basada en `java.io.File` para leer y guardar de forma segura los archivos `.txt` en `datos/`. |

---

## Patrones de Diseño Aplicados

El sistema integra **tres patrones de diseño orientados a objetos**, cubriendo explícitamente las tres categorías exigidas:

1. **Creacional — Factory Method + Singleton (`RepuestoFactory`):**
   * Definido como `object` en Kotlin, centraliza la instanciación polimórfica de `RepuestoOriginal` y `RepuestoAlternativo` retornando la abstracción `Repuesto`. Evita duplicar condicionales de construcción en la fachada, el gestor o el cargador de archivos.
2. **Estructural — Facade (`AutoPartesConexion`):**
   * Actúa como única puerta de entrada para toda la interfaz Compose (`App`, `PantallaRepuestos`, `PantallaClientes`, `PantallaVentas`). Oculta la coordinación entre `AutoPartesPro`, `RepuestoFactory` y `RepositorioAutoPartes`, evitando que la UI instancie entidades del dominio o manipule archivos directamente, y garantizando consistencia RAM ↔ Disco mediante rollback ante fallos de escritura.
3. **De Comportamiento — Strategy (`EstrategiaDescuento`, `DescuentoParticular`, `DescuentoTaller`):**
   * Elimina condicionales rígidos en `Venta` delegando el cálculo de descuentos a la estrategia asociada a cada `Cliente`. Permite cambiar el convenio de un cliente en tiempo de ejecución desde la pantalla de edición sin recrear el objeto, respetando el principio Open/Closed (SOLID).

---

## Estructura Modular del Proyecto

El proyecto sigue la arquitectura modular de **Kotlin Multiplatform (KMP)** separando presentación, dominio, servicio/patrones y persistencia:

```text
AutoPartesPro/
├── README.md                                 # Documentación principal y diagrama UML
├── build.gradle.kts                          # Configuración Gradle raíz
├── settings.gradle.kts                       # Definición de módulos (:shared y :desktopApp)
├── gradle/libs.versions.toml                 # Catálogo de dependencias KMP / Compose
├── datos/                                    # Persistencia local en texto plano (delimitado por ';')
│   ├── repuestos.txt
│   ├── clientes.txt
│   └── ventas.txt
├── desktopApp/                               # Módulo de entrada Desktop (JVM)
│   └── src/main/kotlin/cl/ucm/autopartes/
│       └── main.kt                           # RepositorioArchivoAutoPartes + Window Compose
└── shared/                                   # Módulo compartido multiplataforma
    └── src/
        ├── commonMain/
        │   ├── composeResources/drawable/    # Logo PNG (logo.png) y recursos gráficos
        │   └── kotlin/cl/ucm/autopartes/
        │       ├── App.kt                    # Tema, barra de navegación, avisos iniciales y contenedor
        │       ├── Platform.kt               # Declaración expect (obtenerFechaActual)
        │       ├── modelo/                   # Entidades del dominio y Patrón Strategy
        │       │   ├── Cliente.kt
        │       │   ├── EstrategiaDescuento.kt
        │       │   ├── Repuesto.kt
        │       │   ├── RepuestoAlternativo.kt
        │       │   ├── RepuestoOriginal.kt
        │       │   └── Venta.kt
        │       ├── factory/                  # Patrón Creacional (Factory Method + Singleton)
        │       │   └── RepuestoFactory.kt
        │       ├── datos/                    # Contrato abstracto de persistencia
        │       │   └── RepositorioAutoPartes.kt
        │       ├── servicio/                 # Lógica de negocio y Patrón Estructural (Facade)
        │       │   ├── AutoPartesPro.kt
        │       │   └── AutoPartesConexion.kt
        │       └── ui/                       # Capa de presentación (Compose Multiplatform)
        │           ├── PantallaInicio.kt
        │           ├── PantallaRepuestos.kt
        │           ├── PantallaClientes.kt
        │           └── PantallaVentas.kt
        └── jvmMain/kotlin/cl/ucm/autopartes/
            └── Platform.jvm.kt               # Implementación actual JVM (java.time.LocalDate)
```

---

## Diagrama de Clases UML

El siguiente diagrama sigue las convenciones UML del curso (los atributos de tipo objeto o colecciones se modelan mediante relaciones de composición/agregación y se omiten constructores y *getters* derivados; `Venta` modela la **Clase de Asociación** entre `Repuesto` y `Cliente`).

```mermaid
classDiagram
    direction TB

    class RepositorioAutoPartes {
        <<abstract>>
        +obtenerAvisosCarga() List~String~
        +limpiarAvisosCarga()
        +cargarRepuestos()* MutableList~Repuesto~
        +cargarClientes()* MutableList~Cliente~
        +cargarVentas(mapaClientes, mapaRepuestos)* MutableList~Venta~
        +guardarRepuestos(repuestos)*
        +guardarClientes(clientes)*
        +guardarVentas(ventas)*
    }

    class RepositorioArchivoAutoPartes {
        -File carpetaDatos
        -File archivoRepuestos
        -File archivoClientes
        -File archivoVentas
        +cargarRepuestos() MutableList~Repuesto~
        +cargarClientes() MutableList~Cliente~
        +cargarVentas(mapaClientes, mapaRepuestos) MutableList~Venta~
        +guardarRepuestos(repuestos)
        +guardarClientes(clientes)
        +guardarVentas(ventas)
    }

    class AutoPartesConexion {
        <<facade>>
        +cargarDatosIniciales() List~String~
        +obtenerAvisosIniciales() List~String~
        +registrarRepuesto(tipo, sku, nombre, marca, costo, stock, extra1, extra2) Repuesto
        +listarRepuestos() List~Repuesto~
        +buscarRepuesto(sku) Repuesto?
        +actualizarStockRepuesto(sku, cantidad) Boolean
        +actualizarRepuesto(sku, nuevoTipo, nuevoNombre, nuevaMarca, nuevoCostoBase, extra1, extra2) Boolean
        +eliminarRepuesto(sku) Boolean
        +registrarCliente(rut, nombre, telefono, esTallerMecanico) Cliente
        +listarClientes() List~Cliente~
        +buscarCliente(rut) Cliente?
        +actualizarCliente(rut, nuevoNombre, nuevoTelefono, esTallerMecanico) Boolean
        +eliminarCliente(rut) Boolean
        +registrarVentaCarrito(cliente, carrito) List~Venta~
        +anularVenta(idVenta) Boolean
        +listarVentas() List~Venta~
        +cantidadTotalVentas() Int
        +cantidadTotalPiezasVendidas() Int
        +montoTotalRecaudado() Double
        +topRepuestosMasVendidos(limite) List~Pair~
    }

    class AutoPartesPro {
        +agregarRepuesto(r) Boolean
        +buscarRepuesto(sku) Repuesto?
        +eliminarRepuesto(sku) Boolean
        +actualizarStockRepuesto(sku, cantidad) Boolean
        +actualizarRepuesto(sku, nuevoNombre, nuevaMarca, nuevoCostoBase) Boolean
        +actualizarRepuesto(sku, nuevoTipo, nuevoNombre, nuevaMarca, nuevoCostoBase, extra1, extra2) Boolean
        +listarRepuestos() List~Repuesto~
        +agregarCliente(c) Boolean
        +buscarCliente(rut) Cliente?
        +eliminarCliente(rut) Boolean
        +actualizarCliente(rut, nuevoNombre, nuevoTelefono, nuevaEstrategia) Boolean
        +actualizarCliente(rut, nuevoNombre, nuevoTelefono, esTallerMecanico) Boolean
        +listarClientes() List~Cliente~
        +buscarClientePorTelefono(telefono) Cliente?
        +cargarVentaInicial(v) Boolean
        +registrarVenta(v) Boolean
        +registrarVenta(cliente, carrito) List~Venta~
        +generarSiguienteIdVenta() Int
        +buscarVenta(idVenta) Venta?
        +anularVenta(idVenta) Boolean
        +listarVentas() List~Venta~
        +cantidadTotalVentas() Int
        +cantidadTotalPiezasVendidas() Int
        +montoTotalRecaudado() Double
        +topRepuestosMasVendidos(limite) List~Pair~
        +resumenVentas() String
    }

    class RepuestoFactory {
        <<singleton>>
        +crearRepuesto(tipo, sku, nombre, marca, costo, stock, extra1, extra2)$ Repuesto
    }

    class Repuesto {
        <<abstract>>
        -String codigoSKU
        -String nombre
        -String marca
        -Double costoBase
        -Int stock
        +actualizarStock(cantidad) Boolean
        +tieneStockSuficiente(cantidad) Boolean
        +calcularPrecioVenta()* Double
        +obtenerFichaTecnica()* String
    }

    class RepuestoOriginal {
        -Int garantiaMeses
        -Boolean certificadoOEM
        +calcularPrecioVenta() Double
        +obtenerFichaTecnica() String
    }

    class RepuestoAlternativo {
        -String fabricanteGenerico
        -Boolean incluyeKitInstalacion
        +calcularPrecioVenta() Double
        +obtenerFichaTecnica() String
    }

    class Cliente {
        -String rut
        -String nombre
        -String telefono
        +calcularTotalConDescuento(totalBruto) Double
        +obtenerFicha() String
        +normalizarRut(rut)$ String
        +validarRut(rut)$ Boolean
        +validarTelefono(telefono)$ Boolean
    }

    class Venta {
        -Int idVenta
        -String fecha
        -Int cantidad
        -Double montoTotal
        -Boolean completada
        +procesarVenta() Boolean
        +anularVenta() Boolean
        +generarComprobante() String
        +generarBoletaConjunta(ventas)$ String
    }

    class EstrategiaDescuento {
        <<interface>>
        +String descripcion
        +Double porcentaje
        +aplicarDescuento(totalBruto)* Double
    }

    class DescuentoParticular {
        +String descripcion
        +Double porcentaje
        +aplicarDescuento(totalBruto) Double
    }

    class DescuentoTaller {
        +String descripcion
        +Double porcentaje
        +aplicarDescuento(totalBruto) Double
    }

    %% Herencia de Persistencia
    RepositorioAutoPartes <|-- RepositorioArchivoAutoPartes

    %% Composición (rombo negro) y Agregación (rombo blanco) en la Fachada
    AutoPartesConexion "1" *-- "1" AutoPartesPro : compone
    RepositorioAutoPartes "0..1" --o "1" AutoPartesConexion : agrega

    %% Dependencias hacia el Patrón Creacional (Factory / Singleton)
    AutoPartesConexion ..> RepuestoFactory : «use»
    AutoPartesPro ..> RepuestoFactory : «use»
    RepositorioArchivoAutoPartes ..> RepuestoFactory : «use»
    RepuestoFactory ..> Repuesto : «create»

    %% Composiciones en AutoPartesPro (rombos negros reemplazan las listas internas)
    AutoPartesPro "1" *-- "0..*" Repuesto : compone
    AutoPartesPro "1" *-- "0..*" Cliente : compone
    AutoPartesPro "1" *-- "0..*" Venta : compone

    %% Herencia de Repuestos
    Repuesto <|-- RepuestoOriginal
    Repuesto <|-- RepuestoAlternativo

    %% Asociación Repuesto - Cliente con Venta como Clase de Asociación
    Repuesto "0..*" -- "0..*" Cliente : compra
    Venta .. Repuesto : clase de asociación
    Venta .. Cliente : clase de asociación

    %% Patrón de Comportamiento (Strategy): Agregación en Cliente + Realización
    EstrategiaDescuento "1" --o "1" Cliente : agrega
    EstrategiaDescuento <|.. DescuentoParticular
    EstrategiaDescuento <|.. DescuentoTaller
```

### Resumen de Relaciones del Modelo UML

| Origen | Destino | Tipo de Relación | Multiplicidad | Justificación |
| :--- | :--- | :--- | :---: | :--- |
| `AutoPartesConexion` | `AutoPartesPro` | **Composición** (rombo negro ◆) | `1` — `1` | La fachada crea y gestiona el ciclo de vida del gestor de negocio interno. |
| `AutoPartesConexion` | `RepositorioAutoPartes` | **Agregación** (rombo blanco ◇) | `1` — `0..1` | El repositorio es inyectado por referencia desde `main.kt` (opcional). |
| `AutoPartesPro` | `Repuesto`, `Cliente`, `Venta` | **Composición** (rombo negro ◆) | `1` — `0..*` | Representa las colecciones internas encapsuladas que administra el sistema. |
| `Cliente` | `EstrategiaDescuento` | **Agregación** (rombo blanco ◇) | `1` — `1` | Estrategia de descuento intercambiable en tiempo de ejecución (Patrón Strategy). |
| `Cliente` — `Repuesto` | `Venta` | **Clase de Asociación** | `0..*` — `0..*` | `Venta` modela cada enlace de compra entre un cliente y un repuesto (con cantidad, fecha y monto). |
| `RepuestoOriginal` / `RepuestoAlternativo` | `Repuesto` | **Herencia** (triángulo blanco ▷) | — | Especialización polimórfica de `calcularPrecioVenta()` y `obtenerFichaTecnica()`. |
| `RepositorioArchivoAutoPartes` | `RepositorioAutoPartes` | **Herencia** (triángulo blanco ▷) | — | Implementación concreta JVM (`java.io.File`) del contrato abstracto en `commonMain`. |
| `DescuentoParticular` / `DescuentoTaller` | `EstrategiaDescuento` | **Realización** (punteada + ▷) | — | Implementaciones concretas del contrato de descuentos comerciales. |
| `AutoPartesConexion`, `AutoPartesPro`, `RepositorioArchivoAutoPartes` | `RepuestoFactory` | **Dependencia** (`«use»`) | — | Delegan la creación polimórfica de repuestos a la fábrica creacional. |
| `RepuestoFactory` | `Repuesto` | **Dependencia** (`«create»`) | — | Instancia subclases concretas retornando la abstracción `Repuesto`. |

---

## Persistencia de Datos y Manejo de Errores

Los datos se almacenan en archivos de texto plano delimitados por punto y coma (`;`) dentro de la carpeta `datos/`, cargándose automáticamente al iniciar y sincronizándose en cada operación CRUD:

* **`datos/repuestos.txt`:** `TIPO;SKU;NOMBRE;MARCA;COSTO_BASE;STOCK;EXTRA1;EXTRA2`
* **`datos/clientes.txt`:** `RUT;NOMBRE;TELEFONO;ES_TALLER_MECANICO`
* **`datos/ventas.txt`:** `ID_VENTA;FECHA;RUT_CLIENTE;SKU_REPUESTO;CANTIDAD;MONTO_TOTAL;COMPLETADA`

### Medidas de robustez implementadas
* **Lectura protegida con retroalimentación visual:** Tanto la apertura de archivos como cada línea individual están envueltas en bloques `try-catch`. Si existen líneas corruptas o errores de I/O, la aplicación carga los registros válidos y muestra un **`AlertDialog` de avisos** directamente en la interfaz gráfica (`App.kt`).
* **Consistencia RAM ↔ Disco (Rollback):** Si una escritura en disco falla al crear, editar, eliminar o registrar/anular ventas, `AutoPartesConexion` revierte automáticamente el cambio en memoria antes de informar el error en pantalla.
* **Protección contra corrupción del delimitador `;`:** Los formularios de la UI y `AutoPartesConexion` bloquean el carácter `;` (y saltos de línea), y `RepositorioArchivoAutoPartes` sanitiza los campos como defensa adicional al escribir.
* **Resolución robusta de la ruta `datos/`:** `resolverCarpetaDatos()` busca la carpeta de datos desde el directorio de trabajo y desde la ruta de compilación subiendo niveles, evitando pérdidas de ruta al ejecutar desde distintas subcarpetas.

---

## Requisitos e Instrucciones de Ejecución

* **JDK:** Java 17 o superior recomendado.
* **Gestor de compilación:** Gradle Wrapper incluido en la raíz del proyecto (`gradlew` / `gradlew.bat`), sin bibliotecas externas fuera de Kotlin Multiplatform / Compose y la biblioteca estándar de Kotlin/JVM.

> **Importante:** Antes de ejecutar los comandos, abre una terminal ubicada en la **carpeta raíz del proyecto (`AutoPartesPro`)**, es decir, donde se encuentran los archivos `gradlew.bat`, `gradlew`, `build.gradle.kts` y `settings.gradle.kts` (por ejemplo, ejecutando `cd AutoPartesPro` tras descomprimir el `.zip`).

### Ejecutar la aplicación de escritorio (Windows)

```powershell
.\gradlew.bat :desktopApp:run
```

### Ejecutar en Linux / macOS

```bash
./gradlew :desktopApp:run
```

### Ejecutar desde IntelliJ IDEA (alternativa)

Abre directamente la carpeta raíz `AutoPartesPro` en **IntelliJ IDEA**, espera a que finalice la sincronización de Gradle y ejecuta la función `main()` en `desktopApp/src/main/kotlin/cl/ucm/autopartes/main.kt` (o la tarea Gradle `:desktopApp:run`).
