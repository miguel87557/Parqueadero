package parqueadero.utilidades;

import parqueadero.excepciones.EnergiaInvalidaException;

import java.math.BigDecimal;
import java.util.Locale;

/** Lectura y escritura de kWh. */
public final class Energia {

    private Energia() {
    }

    /**
     * Interpreta lo que escribe el portero: punto o coma, un decimal como maximo, de 0 a 80.
     * Vacio equivale a 0. Un vehiculo no electrico no puede tener kWh.
     */
    public static BigDecimal parsear(String texto, boolean electrico) throws EnergiaInvalidaException {
        String t = texto == null ? "" : texto.trim();
        if (t.isEmpty()) {
            return BigDecimal.ZERO.setScale(1);
        }
        if (!t.matches("\d{1,3}([.,]\d)?")) {
            throw new EnergiaInvalidaException(
                    "Los kWh \"" + t + "\" no son validos. Escriba un numero con maximo un decimal, por ejemplo 12.5 o 12,5.");
        }
        BigDecimal kwh = new BigDecimal(t.replace(',', '.')).setScale(1);
        if (kwh.compareTo(Reglas.MAX_KWH) > 0) {
            throw new EnergiaInvalidaException("Nadie carga mas de 80 kWh.");
        }
        if (!electrico && kwh.signum() > 0) {
            throw new EnergiaInvalidaException("Un vehiculo que no es electrico no puede tener kWh.");
        }
        return kwh;
    }

    /** Siempre con un decimal y punto: 12.5 (sin importar la configuracion regional). */
    public static String formatear(BigDecimal kwh) {
        return kwh.setScale(1, java.math.RoundingMode.HALF_UP).toPlainString();
    }

    public static long valor(BigDecimal kwh) {
        return kwh.multiply(BigDecimal.valueOf(Reglas.PRECIO_KWH))
                .setScale(0, java.math.RoundingMode.HALF_UP).longValueExact();
    }

    /** Solo para formatear mensajes: evita depender del Locale. */
    static String comoTexto(double d) {
        return String.format(Locale.ROOT, "%.1f", d);
    }
}
