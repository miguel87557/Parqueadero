package parqueadero.entidades;

import java.math.BigDecimal;
import java.time.LocalDate;

/** Resumen de un dia, contado por la fecha de salida. */
public record CierreCaja(LocalDate dia, Resumen carros, Resumen camionetas, Resumen motos,
                         BigDecimal kwhTotales, long valorEnergia) {

    /** Cantidad de vehiculos y plata cobrada. */
    public record Resumen(int cantidad, long valor) {
    }

    public int cantidadTotal() {
        return carros.cantidad() + camionetas.cantidad() + motos.cantidad();
    }

    public long valorTotal() {
        return carros.valor() + camionetas.valor() + motos.valor();
    }
}
