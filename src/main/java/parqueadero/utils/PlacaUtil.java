package parqueadero.utils;

import parqueadero.entities.TipoVehiculo;
import parqueadero.exceptions.PlacaInvalidaException;

import java.util.Locale;

/** Placas: "abc-123" y "ABC 123" son la misma placa. */
public final class PlacaUtil {

    private PlacaUtil() {
    }

    public static String normalizar(String placa) {
        if (placa == null) {
            return "";
        }
        StringBuilder limpia = new StringBuilder();
        for (char caracter : placa.toCharArray()) {
            if (!Character.isWhitespace(caracter) && caracter != '-') {
                limpia.append(caracter);
            }
        }
        return limpia.toString().toUpperCase(Locale.ROOT);
    }

    /** Normaliza la placa y comprueba que cumpla el formato del tipo de vehículo. */
    public static String normalizarYValidar(String placaEscrita, TipoVehiculo tipo) throws PlacaInvalidaException {
        String placa = normalizar(placaEscrita);
        if (!tipo.formatoPlaca().matcher(placa).matches()) {
            throw new PlacaInvalidaException("La placa \"" + placaEscrita + "\" no es válida para "
                    + tipo.etiqueta().toLowerCase(Locale.ROOT) + ". " + tipo.ayudaPlaca());
        }
        return placa;
    }
}
