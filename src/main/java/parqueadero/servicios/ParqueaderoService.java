package parqueadero.servicios;

import parqueadero.entidades.CierreCaja;
import parqueadero.entidades.Cuenta;
import parqueadero.entidades.Ticket;
import parqueadero.entidades.TipoVehiculo;
import parqueadero.excepciones.ParqueaderoException;

import java.nio.file.Path;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

/** Lo que la pantalla puede pedirle al negocio. La vista solo conoce esta interfaz. */
public interface ParqueaderoService {

    Ticket registrarEntrada(String placa, TipoVehiculo tipo, boolean electrico, LocalDateTime ingreso)
            throws ParqueaderoException;

    /** Muestra el detalle de la cuenta sin cobrar ni cambiar nada. */
    Cuenta calcularCuenta(String placa, LocalDateTime salida, String kwh) throws ParqueaderoException;

    /** Cobra y cierra el recibo. */
    Cuenta registrarSalida(String placa, LocalDateTime salida, String kwh) throws ParqueaderoException;

    /** Anula un registro hecho por error: libera el puesto, no cobra y deja constancia. */
    Ticket anular(String placa, LocalDateTime cuando) throws ParqueaderoException;

    /** Genera datos/cierre_AAAA-MM-DD.txt con lo que salio ese dia. */
    Path generarCierre(LocalDate dia) throws ParqueaderoException;

    CierreCaja calcularCierre(LocalDate dia);

    List<Ticket> vehiculosAdentro();

    Optional<Ticket> buscarAdentro(String placa);

    int cuposLibresCarros();

    int cuposLibresMotos();

    /** Mensajes de la carga inicial (archivo invalido renombrado, lineas danadas). */
    List<String> avisosDeInicio();
}
