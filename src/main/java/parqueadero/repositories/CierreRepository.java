package parqueadero.repositories;

import parqueadero.entities.CierreCaja;
import parqueadero.exceptions.ArchivoException;

import java.nio.file.Path;

/** Contrato de almacenamiento de los cierres de caja. */
public interface CierreRepository {

    /** Guarda el cierre y devuelve la ruta del archivo generado. */
    Path guardar(CierreCaja cierre) throws ArchivoException;
}
