package parqueadero.repositorios;

import parqueadero.entidades.Ticket;

import java.util.List;

/**
 * Lo que devuelve la carga del archivo de tickets.
 *
 * @param tickets    recibos validos, en el orden del archivo
 * @param avisos     mensajes para el usuario (por ejemplo, archivo invalido renombrado)
 * @param descartadas cantidad de lineas danadas que no se cargaron
 */
public record ResultadoCarga(List<Ticket> tickets, List<String> avisos, int descartadas) {
}
