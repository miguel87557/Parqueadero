package parqueadero.entidades;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * Detalle de lo que debe pagar un cliente al salir.
 *
 * @param parqueo   valor del parqueo ya con recargo nocturno y maximos por 24 h
 * @param descuento mitad del parqueo para vehiculos electricos
 * @param energia   kWh por el precio del kWh (sin descuento)
 * @param total     parqueo - descuento + energia, redondeado una sola vez hacia arriba
 */
public record Cuenta(Vehiculo vehiculo, LocalDateTime ingreso, LocalDateTime salida, long minutos,
                     int fracciones, int fraccionesNocturnas, long parqueo, long descuento,
                     BigDecimal kwh, long energia, long total) {
}
