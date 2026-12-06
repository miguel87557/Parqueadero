package parqueadero.services;

import parqueadero.entities.CierreCaja;
import parqueadero.entities.CierreCaja.Resumen;
import parqueadero.entities.Cuenta;
import parqueadero.entities.EstadoTicket;
import parqueadero.entities.Ticket;
import parqueadero.entities.TipoVehiculo;
import parqueadero.entities.Vehiculo;
import parqueadero.exceptions.ArchivoException;
import parqueadero.exceptions.DatosInvalidosException;
import parqueadero.exceptions.FechaInvalidaException;
import parqueadero.exceptions.ParqueaderoException;
import parqueadero.exceptions.PlacaInvalidaException;
import parqueadero.exceptions.SinCuposException;
import parqueadero.exceptions.VehiculoNoAdentroException;
import parqueadero.exceptions.VehiculoYaAdentroException;
import parqueadero.repositories.CierreRepository;
import parqueadero.repositories.RegistroCargado;
import parqueadero.repositories.ResultadoCarga;
import parqueadero.repositories.TicketRepository;
import parqueadero.utils.Energia;
import parqueadero.utils.Fechas;
import parqueadero.utils.PlacaUtil;
import parqueadero.utils.Reglas;

import java.math.BigDecimal;
import java.nio.file.Path;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;

public class ParqueaderoServiceImpl implements ParqueaderoService {

    private final TicketRepository tickets;
    private final CierreRepository cierres;
    private final CalculadoraTarifa calculadora;
    private final List<Ticket> registros = new ArrayList<>();
    private final List<String> avisos = new ArrayList<>();

    /** Al crearse lee el archivo, asi que todo queda como estaba al cerrar la aplicacion. */
    public ParqueaderoServiceImpl(TicketRepository tickets, CierreRepository cierres,
                                  CalculadoraTarifa calculadora) throws ArchivoException {
        this.tickets = tickets;
        this.cierres = cierres;
        this.calculadora = calculadora;
        ResultadoCarga carga = tickets.cargar();
        avisos.addAll(carga.avisos());
        int descartadas = carga.descartadas();
        for (RegistroCargado cargado : carga.registros()) {
            String motivo = motivoDeDescarte(cargado.ticket());
            if (motivo == null) {
                registros.add(cargado.ticket());
            } else {
                tickets.registrarDescarte(cargado.numeroLinea(), motivo);
                descartadas++;
            }
        }
        if (descartadas > 0) {
            avisos.add(descartadas + " línea(s) dañada(s) no se cargaron. Revise datos/errores.log.");
        }
    }

    /**
     * Reglas que debe cumplir un recibo leído del archivo: placa válida, recibo no repetido, salida
     * posterior a la entrada, kWh en rango y solo para eléctricos, y si está activo, sin placa repetida
     * ni cupos excedidos. Devuelve el motivo del descarte, o null si el recibo es válido.
     */
    private String motivoDeDescarte(Ticket ticket) {
        Vehiculo vehiculo = ticket.vehiculo();
        try {
            PlacaUtil.normalizarYValidar(vehiculo.placa(), vehiculo.tipo());
        } catch (PlacaInvalidaException e) {
            return e.getMessage();
        }
        if (registros.stream().anyMatch(existente -> existente.id().equals(ticket.id()))) {
            return "el recibo " + ticket.id() + " está repetido";
        }
        if (!ticket.estaActivo() && ticket.salida().isBefore(ticket.ingreso())) {
            return "la salida es anterior al ingreso";
        }
        if (ticket.kwh().compareTo(Reglas.MAX_KWH) > 0) {
            return "los kWh superan el máximo de " + Reglas.MAX_KWH;
        }
        if (ticket.kwh().signum() > 0 && !vehiculo.esElectrico()) {
            return "un vehículo que no es eléctrico no puede tener kWh";
        }
        if (!ticket.estaActivo()) {
            return null;
        }
        if (buscarActivo(vehiculo.placa()).isPresent()) {
            return "la placa " + vehiculo.placa() + " ya tiene otro registro activo";
        }
        boolean puestoDeCarro = vehiculo.tipo().usaPuestoDeCarro();
        int capacidad = puestoDeCarro ? Reglas.CUPOS_CARROS : Reglas.CUPOS_MOTOS;
        return ocupados(puestoDeCarro) >= capacidad ? "no hay cupo para este registro activo" : null;
    }

    @Override
    public synchronized Ticket registrarEntrada(String placa, TipoVehiculo tipo, boolean electrico,
                                                LocalDateTime ingreso) throws ParqueaderoException {
        if (tipo == null) {
            throw new DatosInvalidosException("Elija el tipo de vehículo.");
        }
        if (ingreso == null) {
            throw new FechaInvalidaException("Indique la fecha y hora de entrada.");
        }
        Vehiculo vehiculo = tipo.crear(PlacaUtil.normalizarYValidar(placa, tipo), electrico);
        if (buscarActivo(vehiculo.placa()).isPresent()) {
            throw new VehiculoYaAdentroException("El vehículo " + vehiculo.placa() + " ya está adentro.");
        }
        if (tipo.usaPuestoDeCarro() ? cuposLibresCarros() == 0 : cuposLibresMotos() == 0) {
            throw new SinCuposException(tipo.usaPuestoDeCarro()
                    ? "No quedan puestos libres para carros y camionetas."
                    : "No quedan puestos libres para motos.");
        }
        Ticket nuevo = Ticket.activo(tickets.siguienteId(), vehiculo, ingreso);
        registros.add(nuevo);
        try {
            tickets.guardar(registros);
        } catch (ArchivoException e) {
            registros.remove(nuevo);
            throw e;
        }
        return nuevo;
    }

    @Override
    public synchronized Cuenta calcularCuenta(String placa, LocalDateTime salida, String kwh)
            throws ParqueaderoException {
        Ticket t = activoObligatorio(placa);
        validarSalida(t, salida);
        BigDecimal energia = Energia.parsear(kwh, t.vehiculo().esElectrico());
        return calculadora.calcular(t.vehiculo(), t.ingreso(), salida, energia);
    }

    @Override
    public synchronized Cuenta registrarSalida(String placa, LocalDateTime salida, String kwh)
            throws ParqueaderoException {
        Cuenta cuenta = calcularCuenta(placa, salida, kwh);
        Ticket antes = activoObligatorio(placa);
        reemplazar(antes, antes.cerrar(salida, cuenta.kwh(), cuenta.total()));
        return cuenta;
    }

    @Override
    public synchronized Ticket anular(String placa, LocalDateTime cuando) throws ParqueaderoException {
        Ticket antes = activoObligatorio(placa);
        validarSalida(antes, cuando);
        Ticket anulado = antes.anular(cuando);
        reemplazar(antes, anulado);
        return anulado;
    }

    @Override
    public synchronized Path generarCierre(LocalDate dia) throws ParqueaderoException {
        return cierres.guardar(calcularCierre(dia));
    }

    /** Se cuenta por el dia de salida; los anulados y los que siguen adentro no cuentan. */
    @Override
    public synchronized CierreCaja calcularCierre(LocalDate dia) {
        int[] cantidad = new int[TipoVehiculo.values().length];
        long[] valor = new long[TipoVehiculo.values().length];
        BigDecimal kwh = BigDecimal.ZERO.setScale(1);
        for (Ticket t : registros) {
            if (t.estado() == EstadoTicket.CERRADO && t.salida().toLocalDate().equals(dia)) {
                int pos = t.vehiculo().tipo().ordinal();
                cantidad[pos]++;
                valor[pos] += t.valor();
                kwh = kwh.add(t.kwh());
            }
        }
        return new CierreCaja(dia,
                new Resumen(cantidad[TipoVehiculo.CARRO.ordinal()], valor[TipoVehiculo.CARRO.ordinal()]),
                new Resumen(cantidad[TipoVehiculo.CAMIONETA.ordinal()], valor[TipoVehiculo.CAMIONETA.ordinal()]),
                new Resumen(cantidad[TipoVehiculo.MOTO.ordinal()], valor[TipoVehiculo.MOTO.ordinal()]),
                kwh, Energia.valor(kwh));
    }

    @Override
    public synchronized List<Ticket> vehiculosAdentro() {
        return registros.stream().filter(Ticket::estaActivo)
                .sorted(Comparator.comparing(Ticket::ingreso)).toList();
    }

    @Override
    public synchronized Optional<Ticket> buscarAdentro(String placa) {
        return buscarActivo(PlacaUtil.normalizar(placa));
    }

    @Override
    public synchronized int cuposLibresCarros() {
        return Reglas.CUPOS_CARROS - ocupados(true);
    }

    @Override
    public synchronized int cuposLibresMotos() {
        return Reglas.CUPOS_MOTOS - ocupados(false);
    }

    @Override
    public List<String> avisosDeInicio() {
        return List.copyOf(avisos);
    }

    private int ocupados(boolean puestoDeCarro) {
        return (int) registros.stream()
                .filter(t -> t.estaActivo() && t.vehiculo().tipo().usaPuestoDeCarro() == puestoDeCarro)
                .count();
    }

    private Optional<Ticket> buscarActivo(String placaNormalizada) {
        return registros.stream()
                .filter(t -> t.estaActivo() && t.vehiculo().placa().equals(placaNormalizada)).findFirst();
    }

    private Ticket activoObligatorio(String placa) throws VehiculoNoAdentroException {
        return buscarAdentro(placa).orElseThrow(() -> new VehiculoNoAdentroException(
                "El vehículo con placa " + PlacaUtil.normalizar(placa) + " no está adentro del parqueadero."));
    }

    private void validarSalida(Ticket t, LocalDateTime salida) throws FechaInvalidaException {
        if (salida == null) {
            throw new FechaInvalidaException("Indique la fecha y hora.");
        }
        if (salida.isBefore(t.ingreso())) {
            throw new FechaInvalidaException("Nadie puede salir antes de haber entrado: el ingreso fue el "
                    + Fechas.formatear(t.ingreso()) + ".");
        }
    }

    /** Cambia el recibo y guarda; si el archivo falla, deja todo como estaba. */
    private void reemplazar(Ticket antes, Ticket despues) throws ArchivoException {
        int pos = registros.indexOf(antes);
        registros.set(pos, despues);
        try {
            tickets.guardar(registros);
        } catch (ArchivoException e) {
            registros.set(pos, antes);
            throw e;
        }
    }
}
