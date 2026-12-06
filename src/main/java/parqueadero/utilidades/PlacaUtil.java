package parqueadero.utilidades;

import java.util.Locale;

/** Normalizacion de placas: "abc-123" y "ABC 123" son la misma placa. */
public final class PlacaUtil {

    private PlacaUtil() {
    }

    public static String normalizar(String placa) {
        if (placa == null) {
            return "";
        }
        StringBuilder limpia = new StringBuilder();
        for (char c : placa.toCharArray()) {
            if (!Character.isWhitespace(c) && c != '-') {
                limpia.append(c);
            }
        }
        return limpia.toString().toUpperCase(Locale.ROOT);
    }
}
