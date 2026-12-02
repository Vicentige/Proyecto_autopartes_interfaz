# AutoPartesPro — Gestión de Repuestos, Clientes y Ventas

Aplicación de escritorio desarrollada en **Kotlin Multiplatform (KMP)** con **Compose Multiplatform** orientada a la gestión integral de una tienda y mesón de venta de repuestos automotrices. Permite administrar el catálogo de repuestos (originales y alternativos), el registro de clientes (particulares y talleres mecánicos con convenio) y el procesamiento de ventas con generación de boletas y persistencia permanente en archivos de texto plano.

---

## Tabla de Contenidos

1. [Descripción y Alcance de la Implementación](#descripción-y-alcance-de-la-implementación)
2. [Entidades Involucradas](#entidades-involucradas)
3. [Patrones de Diseño Aplicados](#patrones-de-diseño-aplicados)
4. [Estructura Modular del Proyecto](#estructura-modular-del-proyecto)
5. [Diagrama de Clases UML](#diagrama-de-clases-uml)
6. [Persistencia de Datos](#persistencia-de-datos)
7. [Requisitos e Instrucciones de Ejecución](#requisitos-e-instrucciones-de-ejecución)

---

## Descripción y Alcance de la Implementación

**AutoPartesPro** traslada un sistema de gestión comercial basado en Programación Orientada a Objetos hacia una **interfaz gráfica de escritorio nativa (Desktop JVM)**, prescindiendo completamente de la interacción por consola.

### Funcionalidades cubiertas (CRUD completo + Reglas de negocio)

* **Dashboard e Inicio (`PantallaInicio`):** Visualización resumida de métricas en tiempo real (cantidad de repuestos en catálogo, clientes registrados, ventas completadas, piezas vendidas y monto total recaudado con descuentos aplicados) más cambio dinámico entre **Tema Oscuro / Tema Claro**.
* **Gestión de Repuestos (`PantallaRepuestos`):**
  * **Create:** Formulario modal para registrar repuestos **Originales** (garantía en meses, certificado OEM) o **Alternativos** (fabricante genérico, kit de instalación), validando formato de SKU (`SKU-XXX`), costo base positivo y stock inicial no negativo.
  * **Read:** Listado reactivo con búsqueda en tiempo real por SKU, nombre o marca y cálculo polimórfico del precio de venta al público.
  * **Update:** Ajuste rápido de stock (`+N` / `-N` impidiendo stock negativo) y edición completa de atributos y tipo (`ORIGINAL` ↔ `ALTERNATIVO`).
  * **Delete:** Eliminación con diálogo de confirmación y protección de integridad referencial (impide eliminar repuestos con ventas asociadas).
* **Gestión de Clientes (`PantallaClientes`):**
  * **Create:** Registro de clientes validando **RUT chileno (algoritmo Módulo 11)**, normalización de puntos/mayúsculas y teléfono de 8 dígitos (`+56 9`), seleccionando si corresponde a Cliente Particular o Taller Mecánico.
  * **Read:** Listado interactivo con búsqueda por RUT normalizado, nombre o teléfono.
  * **Update:** Edición de nombre, teléfono y cambio dinámico de convenio comercial (`Particular` ↔ `Taller Mecánico 10%`).
  * **Delete:** Eliminación con confirmación previa y bloqueo si el cliente posee historial de compras.
* **Punto de Venta e Historial (`PantallaVentas`):**
  * **Create:** Carrito de compras interactivo con validación de stock disponible en vivo, selección de cliente mediante autocompletado, cálculo automático de descuentos según estrategia y emisión de **boleta conjunta unificada**.
  * **Read:** Historial completo de ventas con buscador por ID, cliente o repuesto y visualización de comprobante individual.
  * **Delete / Anulación:** Anulación de ventas con diálogo de confirmación, restituyendo automáticamente las unidades al inventario y actualizando los archivos locales.

---

## Entidades Involucradas

| Entidad / Clase | Paquete | Rol en el Dominio |
| :--- | :--- | :--- |
| **`Repuesto`** *(abstracta)* | `cl.ucm.autopartes.modelo` | Clase base del catálogo automotriz. Encapsula `codigoSKU`, `nombre`, `marca`, `costoBase` y `stock` (`private set`), y define los métodos polimórficos `calcularPrecioVenta()` y `obtenerFichaTecnica()`. |
| **`RepuestoOriginal`** | `cl.ucm.autopartes.modelo` | Subclase de `Repuesto`. Modela piezas certificadas con `garantiaMeses` y `certificadoOEM`. Aplica un 45% de margen comercial más recargo fijo de `$15.000` si posee certificación OEM. |
| **`RepuestoAlternativo`** | `cl.ucm.autopartes.modelo` | Subclase de `Repuesto`. Modela piezas genéricas con `fabricanteGenerico` e `incluyeKitInstalacion`. Aplica un 25% de margen comercial más `$4.500` si incluye kit de instalación. |
| **`EstrategiaDescuento`** *(interfaz)* | `cl.ucm.autopartes.modelo` | Contrato de cálculo de descuentos comerciales implementado por `DescuentoParticular` (0%) y `DescuentoTaller` (10%). |
| **`Cliente`** | `cl.ucm.autopartes.modelo` | Modela al comprador (particular o taller). Delega el cálculo de beneficios a su `EstrategiaDescuento` e incluye validadores de RUT (Módulo 11) y teléfono en su `companion object`. |
| **`Venta`** | `cl.ucm.autopartes.modelo` | Representa una transacción asociando un `Cliente`, un `Repuesto` y una `cantidad`. Calcula `montoTotal` usando polimorfismo + Strategy, gestiona el estado `completada` (`private set`) y genera comprobantes/boletas. |
| **`RepuestoFactory`** | `cl.ucm.autopartes.factory` | Fábrica creacional (`object`) que instancia `RepuestoOriginal` o `RepuestoAlternativo` según el tipo solicitado. |
| **`AutoPartesPro`** | `cl.ucm.autopartes.servicio` | Gestor de lógica de negocio y colecciones en memoria (`repuestos`, `clientes`, `ventas` encapsuladas como `private`). |
| **`AutoPartesConexion`** | `cl.ucm.autopartes.servicio` | Fachada principal que coordina las operaciones entre la interfaz gráfica, `AutoPartesPro`, `RepuestoFactory` y `RepositorioAutoPartes`. |
| **`RepositorioAutoPartes`** *(abstracta)* | `cl.ucm.autopartes.datos` | Contrato abstracto de persistencia definido en `commonMain` para desacoplar la lógica compartida del sistema de archivos JVM. |
| **`RepositorioArchivoAutoPartes`** | `cl.ucm.autopartes` *(desktopApp)* | Implementación concreta JVM basada en `java.io.File` para leer y escribir los archivos `.txt` en la carpeta `datos/`. |

---

## Patrones de Diseño Aplicados

1. **Creacional — Factory (`RepuestoFactory`):**
   * Centraliza la instanciación polimórfica de `RepuestoOriginal` y `RepuestoAlternativo` en un único punto, evitando que la fachada, la capa de persistencia o la UI acoplen lógica condicional (`when`) de creación de subclases.
2. **Estructural — Facade (`AutoPartesConexion`):**
   * Expone una API simplificada para las pantallas de Compose (`App`, `PantallaRepuestos`, `PantallaClientes`, `PantallaVentas`), ocultando la coordinación interna entre `AutoPartesPro`, `RepuestoFactory` y la sincronización automática hacia `RepositorioAutoPartes`.
3. **Comportamiento — Strategy (`EstrategiaDescuento`, `DescuentoParticular`, `DescuentoTaller`):**
   * Permite que `Cliente` delegue el cálculo del total con descuento a una estrategia intercambiable en tiempo de ejecución (por ejemplo, al cambiar un cliente entre Particular y Taller Mecánico desde la pantalla de edición).

---

## Estructura Modular del Proyecto

El proyecto está organizado siguiendo una arquitectura KMP por módulos y paquetes con separación de responsabilidades:

```text
AutoPartesPro/
├── build.gradle.kts                          # Configuración Gradle raíz
├── settings.gradle.kts                       # Definición de módulos (:shared y :desktopApp)
├── gradle/libs.versions.toml                 # Catálogo de dependencias KMP / Compose
├── datos/                                    # Persistencia local en texto plano
│   ├── repuestos.txt
│   ├── clientes.txt
│   └── ventas.txt
├── desktopApp/                               # Módulo de entrada Desktop (JVM)
│   └── src/main/kotlin/cl/ucm/autopartes/
│       └── main.kt                           # RepositorioArchivoAutoPartes + Window Compose
└── shared/                                   # Módulo compartido multiplataforma
    └── src/
        ├── commonMain/
        │   ├── composeResources/drawable/    # Ícono y recursos gráficos
        │   └── kotlin/cl/ucm/autopartes/
        │       ├── App.kt                    # Tema, barra de navegación y contenedor principal
        │       ├── Platform.kt               # Declaración expect (obtenerFechaActual)
        │       ├── modelo/                   # Entidades del dominio y patrón Strategy
        │       │   ├── Cliente.kt
        │       │   ├── EstrategiaDescuento.kt
        │       │   ├── Repuesto.kt
        │       │   ├── RepuestoAlternativo.kt
        │       │   ├── RepuestoOriginal.kt
        │       │   └── Venta.kt
        │       ├── factory/                  # Patrón Creacional Factory
        │       │   └── RepuestoFactory.kt
        │       ├── datos/                    # Contrato abstracto de persistencia
        │       │   └── RepositorioAutoPartes.kt
        │       ├── servicio/                 # Lógica de negocio y Patrón Facade
        │       │   ├── AutoPartesPro.kt
        │       │   └── AutoPartesConexion.kt
        │       └── ui/                       # Capa de presentación (Compose Multiplatform)
        │           ├── PantallaInicio.kt
        │           ├── PantallaRepuestos.kt
        │           ├── PantallaClientes.kt
        │           └── PantallaVentas.kt
        ├── jvmMain/kotlin/cl/ucm/autopartes/
        │   └── Platform.jvm.kt               # Implementación actual JVM (LocalDate)
        ├── commonTest/                       # Pruebas unitarias comunes
        └── jvmTest/                          # Pruebas unitarias JVM
```

---

## Diagrama de Clases UML

El siguiente diagrama refleja fielmente la jerarquía, visibilidades, constructores, métodos y relaciones implementadas en el código fuente (también disponible como archivo editable en `UML_AutoPartesPro.drawio`):

```mermaid
classDiagram
    direction TB

    class RepositorioAutoPartes {
        <<abstract>>
        +cargarRepuestos()* MutableList~Repuesto~
        +cargarClientes()* MutableList~Cliente~
        +cargarVentas(mapaClientes: Map~String, Cliente~, mapaRepuestos: Map~String, Repuesto~)* MutableList~Venta~
        +guardarRepuestos(repuestos: List~Repuesto~)* Unit
        +guardarClientes(clientes: List~Cliente~)* Unit
        +guardarVentas(ventas: List~Venta~)* Unit
    }

    class RepositorioArchivoAutoPartes {
        -carpetaDatos: File
        -archivoRepuestos: File
        -archivoClientes: File
        -archivoVentas: File
        +RepositorioArchivoAutoPartes(carpetaDatos: File)
        +cargarRepuestos() MutableList~Repuesto~
        +cargarClientes() MutableList~Cliente~
        +cargarVentas(mapaClientes: Map~String, Cliente~, mapaRepuestos: Map~String, Repuesto~) MutableList~Venta~
        +guardarRepuestos(repuestos: List~Repuesto~) Unit
        +guardarClientes(clientes: List~Cliente~) Unit
        +guardarVentas(ventas: List~Venta~) Unit
    }

    class AutoPartesConexion {
        <<facade>>
        -manager: AutoPartesPro
        -repositorio: RepositorioAutoPartes?
        +AutoPartesConexion(manager: AutoPartesPro, repositorio: RepositorioAutoPartes?)
        +AutoPartesConexion(repositorio: RepositorioAutoPartes)
        +cargarDatosIniciales() Unit
        +registrarRepuesto(tipo: String, sku: String, nombre: String, marca: String, costo: Double, stock: Int, extra1: String, extra2: Boolean) Repuesto
        +listarRepuestos() List~Repuesto~
        +buscarRepuesto(sku: String) Repuesto?
        +actualizarStockRepuesto(sku: String, cantidad: Int) Boolean
        +actualizarRepuesto(sku: String, nuevoTipo: String, nuevoNombre: String, nuevaMarca: String, nuevoCostoBase: Double, extra1: String, extra2: Boolean) Boolean
        +eliminarRepuesto(sku: String) Boolean
        +registrarCliente(rut: String, nombre: String, telefono: String, esTallerMecanico: Boolean) Cliente
        +listarClientes() List~Cliente~
        +buscarCliente(rut: String) Cliente?
        +actualizarCliente(rut: String, nuevoNombre: String, nuevoTelefono: String, esTallerMecanico: Boolean) Boolean
        +eliminarCliente(rut: String) Boolean
        +registrarVentaCarrito(cliente: Cliente, carrito: Map~Repuesto, Int~) List~Venta~
        +anularVenta(idVenta: Int) Boolean
        +listarVentas() List~Venta~
        +cantidadTotalVentas() Int
        +cantidadTotalPiezasVendidas() Int
        +montoTotalRecaudado() Double
    }

    class AutoPartesPro {
        -repuestos: MutableList~Repuesto~
        -clientes: MutableList~Cliente~
        -ventas: MutableList~Venta~
        +AutoPartesPro(repuestosIniciales: MutableList~Repuesto~, clientesIniciales: MutableList~Cliente~, ventasIniciales: MutableList~Venta~)
        +agregarRepuesto(r: Repuesto) Boolean
        +buscarRepuesto(sku: String) Repuesto?
        +eliminarRepuesto(sku: String) Boolean
        +actualizarStockRepuesto(sku: String, cantidad: Int) Boolean
        +actualizarRepuesto(sku: String, nuevoNombre: String, nuevaMarca: String, nuevoCostoBase: Double) Boolean
        +actualizarRepuesto(sku: String, nuevoTipo: String, nuevoNombre: String, nuevaMarca: String, nuevoCostoBase: Double, extra1: String, extra2: Boolean) Boolean
        +listarRepuestos() List~Repuesto~
        +agregarCliente(c: Cliente) Boolean
        +buscarCliente(rut: String) Cliente?
        +eliminarCliente(rut: String) Boolean
        +actualizarCliente(rut: String, nuevoNombre: String, nuevoTelefono: String, nuevaEstrategia: EstrategiaDescuento) Boolean
        +actualizarCliente(rut: String, nuevoNombre: String, nuevoTelefono: String, esTallerMecanico: Boolean) Boolean
        +listarClientes() List~Cliente~
        +buscarClientePorTelefono(telefono: String) Cliente?
        +cargarVentaInicial(v: Venta) Boolean
        +registrarVenta(v: Venta) Boolean
        +registrarVenta(cliente: Cliente, carrito: Map~Repuesto, Int~) List~Venta~
        +generarSiguienteIdVenta() Int
        +buscarVenta(idVenta: Int) Venta?
        +anularVenta(idVenta: Int) Boolean
        +listarVentas() List~Venta~
        +cantidadTotalVentas() Int
        +cantidadTotalPiezasVendidas() Int
        +montoTotalRecaudado() Double
        +resumenVentas() String
    }

    class RepuestoFactory {
        <<factory>>
        +crearRepuesto(tipo: String, sku: String, nombre: String, marca: String, costo: Double, stock: Int, extra1: String, extra2: Boolean)$ Repuesto
    }

    class Repuesto {
        <<abstract>>
        +codigoSKU: String
        +nombre: String
        +marca: String
        +costoBase: Double
        +stock: Int (private set)
        +enStock: Boolean
        +Repuesto(codigoSKU: String, nombre: String, marca: String, costoBase: Double, stockInicial: Int)
        +Repuesto(codigoSKU: String, nombre: String, costoBase: Double)
        +actualizarStock(cantidad: Int) Boolean
        +tieneStockSuficiente(cantidad: Int) Boolean
        +calcularPrecioVenta()* Double
        +obtenerFichaTecnica()* String
    }

    class RepuestoOriginal {
        +garantiaMeses: Int
        +certificadoOEM: Boolean
        +RepuestoOriginal(codigoSKU: String, nombre: String, marca: String, costoBase: Double, stock: Int, garantiaMeses: Int, certificadoOEM: Boolean)
        +RepuestoOriginal(codigoSKU: String, nombre: String, marca: String, costoBase: Double, stock: Int)
        +calcularPrecioVenta() Double
        +obtenerFichaTecnica() String
    }

    class RepuestoAlternativo {
        +fabricanteGenerico: String
        +incluyeKitInstalacion: Boolean
        +RepuestoAlternativo(codigoSKU: String, nombre: String, marca: String, costoBase: Double, stock: Int, fabricanteGenerico: String, incluyeKitInstalacion: Boolean)
        +RepuestoAlternativo(codigoSKU: String, nombre: String, marca: String, costoBase: Double, stock: Int)
        +calcularPrecioVenta() Double
        +obtenerFichaTecnica() String
    }

    class Cliente {
        +rut: String
        +nombre: String
        +telefono: String
        +estrategiaDescuento: EstrategiaDescuento
        +esTallerMecanico: Boolean
        +Cliente(rut: String, nombre: String, telefono: String, estrategiaDescuento: EstrategiaDescuento)
        +Cliente(rut: String, nombre: String, telefono: String, esTallerMecanico: Boolean)
        +Cliente(rut: String, nombre: String, telefono: String)
        +calcularTotalConDescuento(totalBruto: Double) Double
        +obtenerFicha() String
        +normalizarRut(rut: String)$ String
        +validarRut(rut: String)$ Boolean
        +validarTelefono(telefono: String)$ Boolean
    }

    class Venta {
        +idVenta: Int
        +fecha: String
        +cliente: Cliente
        +repuesto: Repuesto
        +cantidad: Int
        +montoTotal: Double
        +completada: Boolean (private set)
        +Venta(idVenta: Int, fecha: String, cliente: Cliente, repuesto: Repuesto, cantidad: Int, completadaInicial: Boolean)
        +Venta(idVenta: Int, cliente: Cliente, repuesto: Repuesto, cantidad: Int)
        +procesarVenta() Boolean
        +anularVenta() Boolean
        +generarComprobante() String
        +generarBoletaConjunta(ventas: List~Venta~)$ String
    }

    class EstrategiaDescuento {
        <<interface>>
        +descripcion: String
        +porcentaje: Double
        +aplicarDescuento(totalBruto: Double)* Double
    }

    class DescuentoParticular {
        +descripcion: String
        +porcentaje: Double
        +DescuentoParticular()
        +aplicarDescuento(totalBruto: Double) Double
    }

    class DescuentoTaller {
        +descripcion: String
        +porcentaje: Double
        +DescuentoTaller()
        +aplicarDescuento(totalBruto: Double) Double
    }

    RepositorioAutoPartes <|-- RepositorioArchivoAutoPartes
    AutoPartesConexion "1" *-- "1" AutoPartesPro
    AutoPartesConexion "1" o-- "0..1" RepositorioAutoPartes
    AutoPartesConexion ..> RepuestoFactory : «use»
    AutoPartesPro ..> RepuestoFactory : «use»
    RepositorioArchivoAutoPartes ..> RepuestoFactory : «use»
    RepuestoFactory ..> RepuestoOriginal : «create»
    RepuestoFactory ..> RepuestoAlternativo : «create»

    AutoPartesPro "1" *-- "0..*" Repuesto
    AutoPartesPro "1" *-- "0..*" Cliente
    AutoPartesPro "1" *-- "0..*" Venta

    Repuesto <|-- RepuestoOriginal
    Repuesto <|-- RepuestoAlternativo

    Venta "0..*" --> "1" Cliente : cliente
    Venta "0..*" --> "1" Repuesto : repuesto

    Cliente "1" o-- "1" EstrategiaDescuento : estrategiaDescuento
    EstrategiaDescuento <|.. DescuentoParticular
    EstrategiaDescuento <|.. DescuentoTaller
```

---

## Persistencia de Datos

Los datos se almacenan en archivos de texto plano delimitados por punto y coma (`;`) dentro de la carpeta `datos/`, sincronizándose automáticamente en cada operación CRUD:

* **`datos/repuestos.txt`:** `TIPO;SKU;NOMBRE;MARCA;COSTO_BASE;STOCK;EXTRA1;EXTRA2`
* **`datos/clientes.txt`:** `RUT;NOMBRE;TELEFONO;ES_TALLER_MECANICO`
* **`datos/ventas.txt`:** `ID_VENTA;FECHA;RUT_CLIENTE;SKU_REPUESTO;CANTIDAD;MONTO_TOTAL;COMPLETADA`

---

## Requisitos e Instrucciones de Ejecución

* **JDK:** Java 17 o superior recomendado.
* **Gestor de dependencias:** Gradle Wrapper incluido en la raíz del proyecto (`gradlew` / `gradlew.bat`).

### Ejecutar la aplicación de escritorio (Windows)

```powershell
.\gradlew.bat :desktopApp:run
```

### Ejecutar en Linux / macOS

```bash
./gradlew :desktopApp:run
```

### Ejecutar pruebas unitarias

```powershell
.\gradlew.bat :shared:jvmTest
```
