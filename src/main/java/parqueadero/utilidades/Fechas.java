package parqueadero.utilidades;

import parqueadero.excepciones.FechaInvalidaException;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.time.format.ResolverStyle;
import java.time.temporal.ChronoUnit;

/** Formatos de fecha del sistema (siempre independientes de la configuracion regional). */
public final class Fechas {

    public static final DateTimeFormatter FECHA_HORA =
            DateTimeFormatter.ofPattern("dd/MM/uuuu HH:mm").withResolverStyle(ResolverStyle.STRICT);
    public static final DateTimeFormatter FECHA =
            DateTimeFormatter.ofPattern("dd/MM/uuuu").withResolverStyle(ResolverStyle.STRICT);
    public static final DateTimeFormatter FECHA_HORA_SEGUNDOS =
            DateTimeFormatter.ofPattern("dd/MM/uuuu HH:mm:ss");
    public static final DateTimeFormatter SELLO_ARCHIVO = DateTimeFormatter.ofPattern("uuuuMMddHHmmss");
    public static final DateTimeFormatter FECHA_ISO = DateTimeFormatter.ofPattern("uuuu-MM-dd");

    private Fechas() {
    }

    public static LocalDateTime ahora() {
        return LocalDateTime.now().truncatedTo(ChronoUnit.MINUTES);
    }

    public static String formatear(LocalDateTime fecha) {
        return FECHA_HORA.format(fecha);
    }

    public static String formatear(LocalDate fecha) {
        return FECHA.format(fecha);
    }

    /** Lee "dd/MM/yyyy HH:mm" de forma estricta (no acepta 31/02 ni horas 25). */
    public static LocalDateTime parsear(String texto) throws FechaInvalidaException {
        if (texto == null || texto.isBlank()) {
            throw new FechaInvalidaException("Escriba la fecha y hora con el formato dd/MM/aaaa HH:mm.");
        }
        try {
            return LocalDateTime.parse(texto.trim(), FECHA_HORA);
        } catch (DateTimeParseException e) {
            throw new FechaInvalidaException(
                    "La fecha y hora \"" + texto.trim() + "\" no es válida. Use el formato dd/MM/aaaa HH:mm.");
        }
    }
}
