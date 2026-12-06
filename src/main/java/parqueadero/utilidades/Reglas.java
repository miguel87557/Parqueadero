package parqueadero.utilidades;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/** Constantes y reglas simples del negocio, en un solo lugar para no repetir numeros magicos. */
public final class Reglas {

    public static final int CUPOS_CARROS = 40;
    public static final int CUPOS_MOTOS = 25;

    public static final int MINUTOS_GRATIS = 10;
    public static final int MINUTOS_FRACCION = 15;
    /** Una fraccion es de 15 minutos, asi que un dia (24 h) tiene 96. */
    public static final int FRACCIONES_POR_DIA = 24 * 60 / MINUTOS_FRACCION;

    /** Recargo nocturno en porcentaje. */
    public static final int RECARGO_NOCTURNO = 20;
    public static final int HORA_INICIO_NOCHE = 22;
    public static final int HORA_FIN_NOCHE = 6;

    public static final long PRECIO_KWH = 900;
    public static final BigDecimal MAX_KWH = new BigDecimal("80");

    public static final long MULTIPLO_REDONDEO = 50;

    private Reglas() {
    }

    /** Noche: de 10:00 p. m. a 5:59 a. m. */
    public static boolean esNocturno(LocalDateTime momento) {
        int hora = momento.getHour();
        return hora >= HORA_INICIO_NOCHE || hora < HORA_FIN_NOCHE;
    }
}
