package parqueadero.utilidades;

/** Ayudas para manejar pesos colombianos sin decimales. */
public final class Dinero {

    private Dinero() {
    }

    /** Redondea hacia arriba al multiplo de $50 mas cercano (no hay monedas mas pequenas). */
    public static long redondearArriba(long valor) {
        long m = Reglas.MULTIPLO_REDONDEO;
        return (valor + m - 1) / m * m;
    }

    /** 8400 -> "$8.400" */
    public static String formatear(long valor) {
        String digitos = String.valueOf(Math.abs(valor));
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < digitos.length(); i++) {
            if (i > 0 && (digitos.length() - i) % 3 == 0) {
                sb.append('.');
            }
            sb.append(digitos.charAt(i));
        }
        return (valor < 0 ? "-$" : "$") + sb;
    }
}
