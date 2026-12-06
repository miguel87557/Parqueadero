package parqueadero.repositories;

import parqueadero.entities.Ticket;

/**
 * Un recibo leído del archivo junto con el número real de su línea,
 * para que el servicio pueda reportar con exactitud si lo descarta.
 */
public record RegistroCargado(int numeroLinea, Ticket ticket) {
}
