package parqueadero.repositories;

import parqueadero.entities.EstadoTicket;
import parqueadero.entities.Ticket;
import parqueadero.entities.TipoVehiculo;
import parqueadero.entities.Vehiculo;
import parqueadero.exceptions.ArchivoException;
import parqueadero.exceptions.DatosInvalidosException;
import parqueadero.exceptions.ParqueaderoException;
import parqueadero.utils.Energia;
import parqueadero.utils.Fechas;
import parqueadero.utils.Reglas;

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
    private final BitacoraErroresRepository bitacora;
    private long ultimoNumero = 0;

    public TicketCsvRepository(Path carpeta, BitacoraErroresRepository bitacora) {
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
        List<RegistroCargado> registros = new ArrayList<>();
        Set<String> ids = new HashSet<>();
        int descartadas = 0;

        for (int i = posEncabezado + 1; i < lineas.length; i++) {
            String linea = lineas[i];
            if (ignorable(linea)) {
                continue;
            }
            recordarNumero(linea); // aunque la linea este danada, su numero no se reutiliza
            try {
                Ticket ticket = interpretar(linea);
                if (!ids.add(ticket.id())) {
                    throw new DatosInvalidosException("el recibo " + ticket.id() + " está repetido");
                }
                registros.add(new RegistroCargado(i + 1, ticket));
            } catch (ParqueaderoException e) {
                descartadas++;
                registrarDescarte(i + 1, e.getMessage());
            }
        }
        return new ResultadoCarga(registros, List.of(), descartadas);
    }

    @Override
    public void registrarDescarte(int numeroLinea, String motivo) {
        bitacora.registrar("tickets.csv", numeroLinea, motivo);
    }

    /** Una línea del archivo tickets.csv: el formato del archivo es asunto de este repositorio. */
    private static String aLineaCsv(Ticket ticket) {
        Vehiculo vehiculo = ticket.vehiculo();
        String cabeza = String.join(";", ticket.id(), vehiculo.placa(), vehiculo.tipo().name(),
                vehiculo.esElectrico() ? "S" : "N", Fechas.formatear(ticket.ingreso()));
        return switch (ticket.estado()) {
            case ACTIVO -> String.join(";", cabeza, "-", "-", "-", "ACTIVO");
            case CERRADO -> String.join(";", cabeza, Fechas.formatear(ticket.salida()),
                    Energia.formatear(ticket.kwh()), String.valueOf(ticket.valor()), "CERRADO");
            case ANULADO -> String.join(";", cabeza, Fechas.formatear(ticket.salida()), "0.0", "0", "ANULADO");
        };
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
        String[] campos = linea.split(";", -1);
        if (campos.length != 9) {
            throw new DatosInvalidosException("se esperaban 9 campos y hay " + campos.length);
        }
        if (!campos[0].matches("T-\\d{4,15}")) {
            throw new DatosInvalidosException("número de recibo inválido \"" + campos[0] + "\"");
        }
        TipoVehiculo tipo;
        try {
            tipo = TipoVehiculo.valueOf(campos[2]);
        } catch (IllegalArgumentException e) {
            throw new DatosInvalidosException("tipo de vehículo inválido \"" + campos[2] + "\"");
        }
        if (!campos[3].equals("S") && !campos[3].equals("N")) {
            throw new DatosInvalidosException("ELECTRICO debe ser S o N y dice \"" + campos[3] + "\"");
        }
        Vehiculo vehiculo = tipo.crear(campos[1], campos[3].equals("S"));
        LocalDateTime ingreso = Fechas.parsear(campos[4]);

        switch (campos[8]) {
            case "ACTIVO" -> {
                if (!campos[5].equals("-") || !campos[6].equals("-") || !campos[7].equals("-")) {
                    throw new DatosInvalidosException("un registro ACTIVO debe llevar - en SALIDA, KWH y VALOR");
                }
                return Ticket.activo(campos[0], vehiculo, ingreso);
            }
            case "CERRADO" -> {
                LocalDateTime salida = salidaValida(campos[5], ingreso);
                BigDecimal kwh = kwhDelArchivo(campos[6], vehiculo);
                if (!campos[7].matches("\\d{1,12}")) {
                    throw new DatosInvalidosException("VALOR inválido \"" + campos[7] + "\"");
                }
                return new Ticket(campos[0], vehiculo, ingreso, salida, kwh, Long.parseLong(campos[7]), EstadoTicket.CERRADO);
            }
            case "ANULADO" -> {
                LocalDateTime cuando = salidaValida(campos[5], ingreso);
                if (!campos[6].equals("0.0") || !campos[7].equals("0")) {
                    throw new DatosInvalidosException("un ANULADO debe tener KWH 0.0 y VALOR 0");
                }
                return Ticket.activo(campos[0], vehiculo, ingreso).anular(cuando);
            }
            default -> throw new DatosInvalidosException("ESTADO inválido \"" + campos[8] + "\"");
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
        for (Ticket ticket : tickets) {
            sb.append(aLineaCsv(ticket)).append('\n');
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
