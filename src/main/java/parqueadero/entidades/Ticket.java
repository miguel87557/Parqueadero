package parqueadero.entidades;

import parqueadero.utilidades.Energia;
import parqueadero.utilidades.Fechas;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * Recibo de un vehiculo. Es inmutable: cerrar o anular produce un recibo nuevo,
 * lo que permite deshacer el cambio si falla la escritura del archivo.
 */
public final class Ticket {

    private final String id;
    private final Vehiculo vehiculo;
    private final LocalDateTime ingreso;
    private final LocalDateTime salida;
    private final BigDecimal kwh;
    private final long valor;
    private final EstadoTicket estado;

    public Ticket(String id, Vehiculo vehiculo, LocalDateTime ingreso, LocalDateTime salida,
                  BigDecimal kwh, long valor, EstadoTicket estado) {
        this.id = id;
        this.vehiculo = vehiculo;
        this.ingreso = ingreso;
        this.salida = salida;
        this.kwh = kwh;
        this.valor = valor;
        this.estado = estado;
    }

    public static Ticket activo(String id, Vehiculo vehiculo, LocalDateTime ingreso) {
        return new Ticket(id, vehiculo, ingreso, null, BigDecimal.ZERO.setScale(1), 0, EstadoTicket.ACTIVO);
    }

    public Ticket cerrar(LocalDateTime salida, BigDecimal kwh, long valor) {
        return new Ticket(id, vehiculo, ingreso, salida, kwh, valor, EstadoTicket.CERRADO);
    }

    /** Un anulado guarda la hora de anulacion, 0 kWh y valor 0. */
    public Ticket anular(LocalDateTime cuando) {
        return new Ticket(id, vehiculo, ingreso, cuando, BigDecimal.ZERO.setScale(1), 0, EstadoTicket.ANULADO);
    }

    public boolean estaActivo() {
        return estado == EstadoTicket.ACTIVO;
    }

    /** Una linea del archivo tickets.csv. */
    public String aLineaCsv() {
        String electrico = vehiculo.esElectrico() ? "S" : "N";
        String cabeza = String.join(";", id, vehiculo.placa(), vehiculo.tipo().name(), electrico,
                Fechas.formatear(ingreso));
        return switch (estado) {
            case ACTIVO -> String.join(";", cabeza, "-", "-", "-", estado.name());
            case CERRADO -> String.join(";", cabeza, Fechas.formatear(salida), Energia.formatear(kwh),
                    String.valueOf(valor), estado.name());
            case ANULADO -> String.join(";", cabeza, Fechas.formatear(salida), "0.0", "0", estado.name());
        };
    }

    public String id() {
        return id;
    }

    public Vehiculo vehiculo() {
        return vehiculo;
    }

    public LocalDateTime ingreso() {
        return ingreso;
    }

    /** Hora de salida, o de anulacion; nulo si el recibo sigue activo. */
    public LocalDateTime salida() {
        return salida;
    }

    public BigDecimal kwh() {
        return kwh;
    }

    public long valor() {
        return valor;
    }

    public EstadoTicket estado() {
        return estado;
    }
}
