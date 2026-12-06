package parqueadero.repositories;

import parqueadero.utils.Fechas;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.time.LocalDateTime;

/** Bitacora datos/errores.log: cada linea descartada se agrega al final, sin borrar lo anterior. */
public class BitacoraErroresRepository {

    private final Path archivo;

    public BitacoraErroresRepository(Path carpeta) {
        this.archivo = carpeta.resolve("errores.log");
    }

    /** Si la bitacora no se puede escribir, se ignora: un log nunca debe tumbar la aplicacion. */
    public void registrar(String origen, int numeroLinea, String motivo) {
        String linea = "[" + Fechas.FECHA_HORA_SEGUNDOS.format(LocalDateTime.now()) + "] "
                + origen + " línea " + numeroLinea + ": " + motivo + System.lineSeparator();
        try {
            Files.createDirectories(archivo.getParent());
            Files.writeString(archivo, linea, StandardCharsets.UTF_8,
                    StandardOpenOption.CREATE, StandardOpenOption.APPEND);
        } catch (IOException e) {
            // se ignora a proposito
        }
    }
}
