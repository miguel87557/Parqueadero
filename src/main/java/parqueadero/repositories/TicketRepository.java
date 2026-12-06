package parqueadero.repositories;

import parqueadero.entities.Ticket;
import parqueadero.exceptions.ArchivoException;

import java.util.Collection;

/** Contrato de almacenamiento de recibos; el servicio no sabe si hay un CSV, una base de datos u otra cosa. */
public interface TicketRepository {

    ResultadoCarga cargar() throws ArchivoException;

    /** Reescribe todos los recibos. Se llama despues de cada operacion. */
    void guardar(Collection<Ticket> tickets) throws ArchivoException;

    /** Deja constancia en la bitácora de un registro que el servicio decidió no cargar. */
    void registrarDescarte(int numeroLinea, String motivo);

    /** Entrega el siguiente numero de recibo (T-0001, T-0002, ...) y nunca lo repite. */
    String siguienteId() throws ArchivoException;
}
