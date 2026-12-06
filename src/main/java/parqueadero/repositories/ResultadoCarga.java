package parqueadero.repositories;

import parqueadero.entities.Ticket;

import java.util.List;

/**
 * Lo que devuelve la carga del archivo de tickets.
 *
 * @param registros   recibos válidos, en el orden del archivo, con su número de línea
 * @param avisos      mensajes para el usuario (por ejemplo, archivo inválido renombrado)
 * @param descartadas cantidad de líneas dañadas que el repositorio no pudo cargar
 */
public record ResultadoCarga(List<RegistroCargado> registros, List<String> avisos, int descartadas) {

    public List<Ticket> tickets() {
        return registros.stream().map(RegistroCargado::ticket).toList();
    }
}
