package parqueadero.servicios;

import parqueadero.entidades.Cuenta;
import parqueadero.entidades.Vehiculo;
import parqueadero.utilidades.Dinero;
import parqueadero.utilidades.Energia;
import parqueadero.utilidades.Reglas;

import java.math.BigDecimal;
import java.time.Duration;
import java.time.LocalDateTime;

/** Calcula cuanto paga un cliente. No sabe de archivos ni de pantallas. */
public class CalculadoraTarifa {

    /**
     * Cobra por fracciones de 15 minutos (la que empieza se cobra completa). Los primeros 10 minutos
     * son gratis, pero si se pasa de 10 se cobra todo desde la entrada. Cada fraccion nocturna
     * (que empieza entre 10:00 p. m. y 5:59 a. m.) vale 20 % mas. El maximo se aplica a cada bloque
     * de 24 horas contado desde la entrada. A los electricos se les rebaja la mitad del parqueo y
     * se suma la energia sin descuento; el redondeo hacia arriba se hace una sola vez, al final.
     */
    public Cuenta calcular(Vehiculo vehiculo, LocalDateTime ingreso, LocalDateTime salida, BigDecimal kwh) {
        long minutos = Duration.between(ingreso, salida).toMinutes();
        int fracciones = 0;
        int nocturnas = 0;
        long parqueo = 0;

        if (minutos > Reglas.MINUTOS_GRATIS) {
            fracciones = (int) ((minutos + Reglas.MINUTOS_FRACCION - 1) / Reglas.MINUTOS_FRACCION);
            long acumuladoDelBloque = 0;
            int bloque = 0;
            for (int i = 0; i < fracciones; i++) {
                int bloqueDeEstaFraccion = i / Reglas.FRACCIONES_POR_DIA;
                if (bloqueDeEstaFraccion != bloque) {
                    parqueo += Math.min(acumuladoDelBloque, vehiculo.maximoPor24Horas());
                    acumuladoDelBloque = 0;
                    bloque = bloqueDeEstaFraccion;
                }
                LocalDateTime inicio = ingreso.plusMinutes((long) i * Reglas.MINUTOS_FRACCION);
                long valor = vehiculo.valorFraccion();
                if (Reglas.esNocturno(inicio)) {
                    valor = valor * (100 + Reglas.RECARGO_NOCTURNO) / 100;
                    nocturnas++;
                }
                acumuladoDelBloque += valor;
            }
            parqueo += Math.min(acumuladoDelBloque, vehiculo.maximoPor24Horas());
        }

        long descuento = vehiculo.esElectrico() ? parqueo / 2 : 0;
        long energia = Energia.valor(kwh);
        long total = Dinero.redondearArriba(parqueo - descuento + energia);
        return new Cuenta(vehiculo, ingreso, salida, minutos, fracciones, nocturnas,
                parqueo, descuento, kwh, energia, total);
    }
}
