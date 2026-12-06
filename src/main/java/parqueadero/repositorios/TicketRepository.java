package parqueadero.repositorios;

import parqueadero.entidades.Ticket;
import parqueadero.excepciones.ArchivoException;

import java.util.Collection;

/** Contrato de almacenamiento de recibos; el servicio no sabe si hay un CSV, una base de datos u otra cosa. */
public interface TicketRepository {

    ResultadoCarga cargar() throws ArchivoException;

    /** Reescribe todos los recibos. Se llama despues de cada operacion. */
    void guardar(Collection<Ticket> tickets) throws ArchivoException;

    /** Entrega el siguiente numero de recibo (T-0001, T-0002, ...) y nunca lo repite. */
    String siguienteId() throws ArchivoException;
}
