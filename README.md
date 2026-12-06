# Parqueadero El Cacique

Aplicación de escritorio en **Java 21 + JavaFX** para controlar los cupos, calcular el cobro y guardar
todo en archivos de texto. Proyecto del parcial final de Programación de Computadores II
(Universidad Popular del Cesar).

## Cómo ejecutarlo

Requiere JDK 21 y Maven (IntelliJ IDEA ya trae Maven).

**En IntelliJ:** abra la carpeta como proyecto Maven (`pom.xml`), elija JDK 21 y ejecute la clase `parqueadero.Lanzador` (botón verde).

```powershell
mvn test            # corre las pruebas
mvn javafx:run      # abre la aplicación
```

Los archivos se crean en la carpeta `datos/` junto a donde se ejecuta la aplicación:
`tickets.csv`, `errores.log`, `consecutivo.txt` y `cierre_AAAA-MM-DD.txt`.

## Arquitectura en capas

```
vistas  ->  servicios  ->  repositorios  ->  archivos (datos/)
              \               \
               entidades, excepciones, utilidades (compartidas)
```

| Paquete | Responsabilidad |
|---|---|
| `vistas` | Ventana JavaFX. Solo conoce la interfaz `ParqueaderoService`. |
| `servicios` | Reglas del negocio: `ParqueaderoService` (interfaz), `ParqueaderoServiceImpl`, `CalculadoraTarifa`. |
| `repositorios` | Archivos de texto: `TicketRepository` y `CierreRepository` (interfaces) con sus implementaciones, y `ErrorLogRepository`. |
| `entidades` | `Vehiculo` (clase abstracta) con `Carro`, `Camioneta` y `Moto`; `Tarifable` (interfaz); `Ticket`, `Cuenta`, `CierreCaja`. |
| `excepciones` | Errores de negocio que parten de `ParqueaderoException`. |
| `utilidades` | Placas, fechas, dinero, energía y constantes de las reglas. |

## Conceptos del curso y dónde se ven

- **Clases, objetos, abstracción y encapsulamiento:** `Ticket` es inmutable y `Vehiculo` esconde su placa normalizada.
- **Herencia y polimorfismo:** `Camioneta extends Carro`; la calculadora usa `valorFraccion()` y `maximoPor24Horas()` sin saber el tipo.
- **Clase abstracta e interfaces:** `Vehiculo`, `Tarifable`, `ParqueaderoService`, `TicketRepository`, `CierreRepository`.
- **Excepciones propias:** placa inválida, vehículo ya adentro o no adentro, sin cupos, fecha o energía inválidas, archivo.
- **Archivos de texto:** CSV con `;`, bitácora de errores y cierre de caja.
- **JavaFX:** una sola ventana; los campos que no aplican se ocultan o se bloquean.

## Formato de `datos/tickets.csv`

```
ID;PLACA;TIPO;ELECTRICO;INGRESO;SALIDA;KWH;VALOR;ESTADO
T-0001;ABC123;CARRO;N;04/12/2026 07:30;04/12/2026 09:10;0.0;8400;CERRADO
T-0002;XYZ12D;MOTO;S;04/12/2026 23:00;-;-;-;ACTIVO
```

- Se admiten líneas vacías y comentarios (`#`). Una línea dañada no se carga y queda en `errores.log` con su número real.
- Si el encabezado no coincide, el archivo se renombra a `tickets_invalido_<AAAAMMddHHmmss>.csv` y se empieza uno nuevo.
- El número de recibo nunca se repite: se guarda también en `consecutivo.txt` y se revisan las líneas dañadas.
- Cada operación reescribe el archivo (primero a un temporal y luego se reemplaza).
