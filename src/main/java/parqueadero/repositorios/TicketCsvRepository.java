package parqueadero.repositorios;

import parqueadero.entidades.EstadoTicket;
import parqueadero.entidades.Ticket;
import parqueadero.entidades.TipoVehiculo;
import parqueadero.entidades.Vehiculo;
import parqueadero.excepciones.ArchivoException;
import parqueadero.excepciones.DatosInvalidosException;
import parqueadero.excepciones.ParqueaderoException;
import parqueadero.utilidades.Energia;
import parqueadero.utilidades.Fechas;
import parqueadero.utilidades.Reglas;

import java.io.IOException;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Collection;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Guarda los recibos en datos/tickets.csv (UTF-8, separador ;).
 *
 * <p>El numero de recibo nunca se repite: ademas de mirar el archivo (incluso las lineas danadas),
 * se guarda el ultimo numero entregado en datos/consecutivo.txt.</p>
 */
public class TicketCsvRepository implements TicketRepository {

    public static final String ENCABEZADO = "ID;PLACA;TIPO;ELECTRICO;INGRESO;SALIDA;KWH;VALOR;ESTADO";
    private static final Pattern NUMERO_AL_INICIO = Pattern.compile("^\\s*T-(\\d+)");

    private final Path carpeta;
    private final Path archivo;
    private final Path consecutivo;
    private final ErrorLogRepository bitacora;
    private long ultimoNumero = 0;

    public TicketCsvRepository(Path carpeta, ErrorLogRepository bitacora) {
        this.carpeta = carpeta;
        this.archivo = carpeta.resolve("tickets.csv");
        this.consecutivo = carpeta.resolve("consecutivo.txt");
        this.bitacora = bitacora;
    }

    @Override
    public ResultadoCarga cargar() throws ArchivoException {
        try {
            Files.createDirectories(carpeta);
            ultimoNumero = Math.max(ultimoNumero, leerConsecutivo());
            if (!Files.exists(archivo)) {
                escribir(List.of());
                return new ResultadoCarga(List.of(), List.of(), 0);
            }
            String contenido = new String(Files.readAllBytes(archivo), StandardCharsets.UTF_8);
            if (contenido.startsWith("﻿")) {
                contenido = contenido.substring(1);
            }
            String[] lineas = contenido.split("\r?\n", -1);

            int posEncabezado = -1;
            for (int i = 0; i < lineas.length && posEncabezado < 0; i++) {
                if (!ignorable(lineas[i])) {
                    posEncabezado = i;
                }
            }
            if (posEncabezado < 0) {
                return new ResultadoCarga(List.of(), List.of(), 0); // vacio o solo comentarios
            }
            if (!lineas[posEncabezado].equals(ENCABEZADO)) {
                return archivarInvalido(lineas);
            }
            return leerRegistros(lineas, posEncabezado);
        } catch (IOException e) {
            throw new ArchivoException("No se pudo leer el archivo de tickets: " + e.getMessage(), e);
        }
    }

    private ResultadoCarga leerRegistros(String[] lineas, int posEncabezado) {
        List<Ticket> tickets = new ArrayList<>();
        Set<String> ids = new HashSet<>();
        Set<String> placasActivas = new HashSet<>();
        int carrosAdentro = 0;
        int motosAdentro = 0;
        int descartadas = 0;

        for (int i = posEncabezado + 1; i < lineas.length; i++) {
            String linea = lineas[i];
            if (ignorable(linea)) {
                continue;
            }
            recordarNumero(linea); // aunque la linea este danada, su numero no se reutiliza
            try {
                Ticket t = interpretar(linea);
                if (!ids.add(t.id())) {
                    throw new DatosInvalidosException("el recibo " + t.id() + " está repetido");
                }
                if (t.estaActivo()) {
                    if (!placasActivas.add(t.vehiculo().placa())) {
                        throw new DatosInvalidosException(
                                "la placa " + t.vehiculo().placa() + " ya tiene otro registro activo");
                    }
                    boolean enCarros = t.vehiculo().tipo().usaPuestoDeCarro();
                    if (enCarros && carrosAdentro >= Reglas.CUPOS_CARROS
                            || !enCarros && motosAdentro >= Reglas.CUPOS_MOTOS) {
                        throw new DatosInvalidosException("no hay cupo para este registro activo");
                    }
                    if (enCarros) {
                        carrosAdentro++;
                    } else {
                        motosAdentro++;
                    }
                }
                tickets.add(t);
            } catch (ParqueaderoException e) {
                descartadas++;
                bitacora.registrar("tickets.csv", i + 1, e.getMessage());
            }
        }
        return new ResultadoCarga(tickets, descartadas == 0 ? List.of() : List.of(
                descartadas + " línea(s) dañada(s) no se cargaron. Revise datos/errores.log."), descartadas);
    }

    /** Si el encabezado no es el esperado el archivo no se sobrescribe: se renombra y se empieza otro. */
    private ResultadoCarga archivarInvalido(String[] lineas) throws IOException {
        for (String linea : lineas) {
            if (!ignorable(linea)) {
                recordarNumero(linea);
            }
        }
        String nombre = "tickets_invalido_" + Fechas.SELLO_ARCHIVO.format(LocalDateTime.now()) + ".csv";
        Files.move(archivo, carpeta.resolve(nombre));
        escribir(List.of());
        return new ResultadoCarga(List.of(), List.of("El archivo tickets.csv tenía un encabezado distinto al esperado. "
                + "Se guardó como " + nombre + " y se empezó uno nuevo."), 0);
    }

    private Ticket interpretar(String linea) throws ParqueaderoException {
        String[] c = linea.split(";", -1);
        if (c.length != 9) {
            throw new DatosInvalidosException("se esperaban 9 campos y hay " + c.length);
        }
        if (!c[0].matches("T-\\d{4,15}")) {
            throw new DatosInvalidosException("número de recibo inválido \"" + c[0] + "\"");
        }
        TipoVehiculo tipo;
        try {
            tipo = TipoVehiculo.valueOf(c[2]);
        } catch (IllegalArgumentException e) {
            throw new DatosInvalidosException("tipo de vehículo inválido \"" + c[2] + "\"");
        }
        if (!c[3].equals("S") && !c[3].equals("N")) {
            throw new DatosInvalidosException("ELECTRICO debe ser S o N y dice \"" + c[3] + "\"");
        }
        Vehiculo vehiculo = tipo.crear(c[1], c[3].equals("S"));
        LocalDateTime ingreso = Fechas.parsear(c[4]);

        switch (c[8]) {
            case "ACTIVO" -> {
                if (!c[5].equals("-") || !c[6].equals("-") || !c[7].equals("-")) {
                    throw new DatosInvalidosException("un registro ACTIVO debe llevar - en SALIDA, KWH y VALOR");
                }
                return Ticket.activo(c[0], vehiculo, ingreso);
            }
            case "CERRADO" -> {
                LocalDateTime salida = salidaValida(c[5], ingreso);
                BigDecimal kwh = kwhDelArchivo(c[6], vehiculo);
                if (!c[7].matches("\\d{1,12}")) {
                    throw new DatosInvalidosException("VALOR inválido \"" + c[7] + "\"");
                }
                return new Ticket(c[0], vehiculo, ingreso, salida, kwh, Long.parseLong(c[7]), EstadoTicket.CERRADO);
            }
            case "ANULADO" -> {
                LocalDateTime cuando = salidaValida(c[5], ingreso);
                if (!c[6].equals("0.0") || !c[7].equals("0")) {
                    throw new DatosInvalidosException("un ANULADO debe tener KWH 0.0 y VALOR 0");
                }
                return Ticket.activo(c[0], vehiculo, ingreso).anular(cuando);
            }
            default -> throw new DatosInvalidosException("ESTADO inválido \"" + c[8] + "\"");
        }
    }

    private LocalDateTime salidaValida(String texto, LocalDateTime ingreso) throws ParqueaderoException {
        LocalDateTime salida = Fechas.parsear(texto);
        if (salida.isBefore(ingreso)) {
            throw new DatosInvalidosException("la salida es anterior al ingreso");
        }
        return salida;
    }

    private BigDecimal kwhDelArchivo(String texto, Vehiculo vehiculo) throws ParqueaderoException {
        if (!texto.matches("\\d{1,2}\\.\\d")) {
            throw new DatosInvalidosException("KWH inválido \"" + texto + "\" (use un decimal con punto, ej. 12.5)");
        }
        BigDecimal kwh = new BigDecimal(texto);
        if (kwh.compareTo(Reglas.MAX_KWH) > 0) {
            throw new DatosInvalidosException("KWH supera 80");
        }
        // Reutiliza la regla central: un no electrico no puede tener kWh.
        return Energia.parsear(texto, vehiculo.esElectrico());
    }

    @Override
    public void guardar(Collection<Ticket> tickets) throws ArchivoException {
        try {
            Files.createDirectories(carpeta);
            escribir(tickets);
        } catch (IOException e) {
            throw new ArchivoException("No se pudo guardar el archivo de tickets: " + e.getMessage(), e);
        }
    }

    @Override
    public String siguienteId() throws ArchivoException {
        try {
            Files.createDirectories(carpeta);
            ultimoNumero = Math.max(ultimoNumero, leerConsecutivo()) + 1;
            Files.writeString(consecutivo, String.valueOf(ultimoNumero), StandardCharsets.UTF_8);
            return String.format("T-%04d", ultimoNumero);
        } catch (IOException e) {
            throw new ArchivoException("No se pudo guardar el consecutivo de recibos: " + e.getMessage(), e);
        }
    }

    /** Escribe en un archivo temporal y luego lo mueve, para no dejar el CSV a medias si se va la luz. */
    private void escribir(Collection<Ticket> tickets) throws IOException {
        StringBuilder sb = new StringBuilder(ENCABEZADO).append('\n');
        for (Ticket t : tickets) {
            sb.append(t.aLineaCsv()).append('\n');
        }
        Path temporal = carpeta.resolve("tickets.csv.tmp");
        Files.writeString(temporal, sb.toString(), StandardCharsets.UTF_8);
        try {
            Files.move(temporal, archivo, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
        } catch (IOException e) {
            Files.move(temporal, archivo, StandardCopyOption.REPLACE_EXISTING);
        }
    }

    private long leerConsecutivo() throws IOException {
        if (!Files.exists(consecutivo)) {
            return 0;
        }
        try {
            return Long.parseLong(Files.readString(consecutivo, StandardCharsets.UTF_8).trim());
        } catch (NumberFormatException e) {
            return 0;
        }
    }

    private void recordarNumero(String linea) {
        Matcher m = NUMERO_AL_INICIO.matcher(linea);
        if (m.find() && m.group(1).length() <= 15) {
            ultimoNumero = Math.max(ultimoNumero, Long.parseLong(m.group(1)));
        }
    }

    private static boolean ignorable(String linea) {
        return linea.isBlank() || linea.stripLeading().startsWith("#");
    }
}
