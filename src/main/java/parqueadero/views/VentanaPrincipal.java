package parqueadero.views;

import javafx.beans.property.ReadOnlyStringWrapper;
import javafx.geometry.Insets;
import javafx.scene.Node;
import javafx.scene.Scene;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.CheckBox;
import javafx.scene.control.ComboBox;
import javafx.scene.control.DatePicker;
import javafx.scene.control.Label;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.TextArea;
import javafx.scene.control.TextField;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;
import javafx.stage.Window;
import parqueadero.entities.CierreCaja;
import parqueadero.entities.Cuenta;
import parqueadero.entities.Ticket;
import parqueadero.entities.TipoVehiculo;
import parqueadero.exceptions.FechaInvalidaException;
import parqueadero.exceptions.ParqueaderoException;
import parqueadero.services.ParqueaderoService;
import parqueadero.utils.Dinero;
import parqueadero.utils.Energia;
import parqueadero.utils.Fechas;
import parqueadero.utils.Reglas;

import java.nio.file.Path;
import java.time.LocalDate;
import java.util.function.Function;

/** Unica ventana de la aplicacion. Solo habla con la interfaz ParqueaderoService. */
public class VentanaPrincipal extends BorderPane {

    @FunctionalInterface
    private interface Accion {
        void ejecutar() throws Exception;
    }

    private final ParqueaderoService servicio;
    private final SelectorFecha fecha = new SelectorFecha();

    private final Label cuposCarros = new Label();
    private final Label cuposMotos = new Label();
    private final TableView<Ticket> tabla = new TableView<>();

    private final TextField placaEntrada = new TextField();
    private final ComboBox<TipoVehiculo> tipoEntrada = new ComboBox<>();
    private final CheckBox electricoEntrada = new CheckBox("Vehículo eléctrico (convenio Alcaldía)");

    private final TextField placaSalida = new TextField();
    private final Label etiquetaKwh = new Label("kWh cargados:");
    private final TextField kwhSalida = new TextField();

    private final TextField placaAnular = new TextField();
    private final DatePicker diaCierre = new DatePicker(LocalDate.now());
    private final TextArea detalle = new TextArea();

    public VentanaPrincipal(ParqueaderoService servicio) {
        this.servicio = servicio;
        getStyleClass().add("raiz");
        setPadding(new Insets(12));

        Label titulo = new Label("Parqueadero El Cacique");
        titulo.getStyleClass().add("titulo");
        VBox encabezado = new VBox(4, titulo, fecha);
        encabezado.setPadding(new Insets(0, 0, 10, 0));
        setTop(encabezado);

        setLeft(construirOperaciones());
        setCenter(construirCentro());
        refrescar();
    }

    public Scene crearEscena() {
        Scene escena = new Scene(this, 1050, 720);
        Estilos.aplicar(escena);
        return escena;
    }

    /** Muestra los mensajes de la carga inicial (archivo inválido renombrado, líneas dañadas). */
    public void mostrarAvisosDeInicio(Window dueno) {
        for (String aviso : servicio.avisosDeInicio()) {
            Alert alerta = new Alert(Alert.AlertType.WARNING, aviso);
            alerta.setHeaderText(null);
            alerta.initOwner(dueno);
            alerta.showAndWait();
        }
    }

    // ---------------------------------------------------------------- construccion de la pantalla

    private VBox construirOperaciones() {
        // Entrada
        placaEntrada.setPromptText("Placa (ej. ABC-123)");
        tipoEntrada.getItems().addAll(TipoVehiculo.values());
        tipoEntrada.getSelectionModel().select(TipoVehiculo.CARRO);
        tipoEntrada.valueProperty().addListener((obs, antes, tipo) -> ajustarConvenio(tipo));
        Button registrar = new Button("Registrar entrada");
        registrar.setOnAction(e -> ejecutar(this::registrarEntrada));
        registrar.setDefaultButton(false);
        VBox entrada = seccion("Entrada", placaEntrada, tipoEntrada, electricoEntrada, registrar);

        // Salida
        placaSalida.setPromptText("Placa del vehículo que sale");
        kwhSalida.setPromptText("ej. 12.5 o 12,5 (máx. 80)");
        placaSalida.textProperty().addListener((obs, antes, ahora) -> {
            actualizarCampoKwh();
            detalle.clear();
        });
        Button calcular = new Button("Ver cuenta");
        calcular.setOnAction(e -> ejecutar(this::verCuenta));
        Button cobrar = new Button("Cobrar y registrar salida");
        cobrar.getStyleClass().add("principal");
        cobrar.setOnAction(e -> ejecutar(this::cobrarSalida));
        VBox salida = seccion("Salida", placaSalida, etiquetaKwh, kwhSalida, new HBox(8, calcular, cobrar));

        // Anulacion
        placaAnular.setPromptText("Placa registrada por error");
        Button anular = new Button("Anular registro");
        anular.setOnAction(e -> ejecutar(this::anular));
        VBox anulacion = seccion("Anulación", placaAnular, anular);

        // Cierre
        Button cierre = new Button("Generar cierre de caja");
        cierre.setOnAction(e -> ejecutar(this::generarCierre));
        VBox cierreCaja = seccion("Cierre de caja", new Label("Día (por fecha de salida):"), diaCierre, cierre);

        ajustarConvenio(tipoEntrada.getValue());
        actualizarCampoKwh();

        VBox columna = new VBox(10, entrada, salida, anulacion, cierreCaja);
        columna.setPrefWidth(330);
        columna.setPadding(new Insets(0, 12, 0, 0));
        return columna;
    }

    private VBox construirCentro() {
        cuposCarros.getStyleClass().add("cupo");
        cuposMotos.getStyleClass().add("cupo");
        HBox cupos = new HBox(24, cuposCarros, cuposMotos);

        tabla.getColumns().add(columna("Recibo", Ticket::id, 90));
        tabla.getColumns().add(columna("Placa", t -> t.vehiculo().placa(), 90));
        tabla.getColumns().add(columna("Tipo", t -> t.vehiculo().tipo().etiqueta(), 100));
        tabla.getColumns().add(columna("Eléctrico", t -> t.vehiculo().esElectrico() ? "Sí" : "No", 80));
        tabla.getColumns().add(columna("Ingreso", t -> Fechas.formatear(t.ingreso()), 140));
        tabla.setPlaceholder(new Label("No hay vehículos adentro."));
        tabla.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY_FLEX_LAST_COLUMN);
        tabla.getSelectionModel().selectedItemProperty().addListener((obs, antes, t) -> {
            if (t != null) {
                placaSalida.setText(t.vehiculo().placa());
                placaAnular.setText(t.vehiculo().placa());
            }
        });
        VBox.setVgrow(tabla, Priority.ALWAYS);

        detalle.setEditable(false);
        detalle.setPrefRowCount(11);
        detalle.setPromptText("Aquí aparece el detalle de la cuenta al cobrar.");
        detalle.getStyleClass().add("detalle");

        Label vehiculos = new Label("Vehículos adentro");
        vehiculos.getStyleClass().add("subtitulo");
        Label cuenta = new Label("Detalle de la cuenta");
        cuenta.getStyleClass().add("subtitulo");
        return new VBox(8, cupos, vehiculos, tabla, cuenta, detalle);
    }

    private static VBox seccion(String titulo, Node... contenido) {
        Label etiqueta = new Label(titulo);
        etiqueta.getStyleClass().add("subtitulo");
        VBox caja = new VBox(6, etiqueta);
        caja.getChildren().addAll(contenido);
        caja.getStyleClass().add("seccion");
        caja.setPadding(new Insets(10));
        return caja;
    }

    private static TableColumn<Ticket, String> columna(String titulo, Function<Ticket, String> valor, double ancho) {
        TableColumn<Ticket, String> c = new TableColumn<>(titulo);
        c.setCellValueFactory(celda -> new ReadOnlyStringWrapper(valor.apply(celda.getValue())));
        c.setPrefWidth(ancho);
        return c;
    }

    // ---------------------------------------------------------------- reglas de la pantalla

    /** La camioneta no tiene convenio electrico: la casilla se bloquea para no permitir combinaciones imposibles. */
    private void ajustarConvenio(TipoVehiculo tipo) {
        boolean acepta = tipo != null && tipo.aceptaConvenioElectrico();
        electricoEntrada.setDisable(!acepta);
        if (!acepta) {
            electricoEntrada.setSelected(false);
        }
    }

    /** Los kWh solo se piden si el vehiculo que sale es electrico. */
    private void actualizarCampoKwh() {
        boolean electrico = servicio.buscarAdentro(placaSalida.getText())
                .map(t -> t.vehiculo().esElectrico()).orElse(false);
        etiquetaKwh.setVisible(electrico);
        etiquetaKwh.setManaged(electrico);
        kwhSalida.setVisible(electrico);
        kwhSalida.setManaged(electrico);
        if (!electrico) {
            kwhSalida.clear();
        }
    }

    // ---------------------------------------------------------------- acciones

    private void registrarEntrada() throws ParqueaderoException {
        Ticket t = servicio.registrarEntrada(placaEntrada.getText(), tipoEntrada.getValue(),
                electricoEntrada.isSelected(), fecha.obtener());
        detalle.setText("Entrada registrada.\nRecibo: " + t.id() + "\nVehículo: " + t.vehiculo()
                + "\nIngreso: " + Fechas.formatear(t.ingreso()));
        placaEntrada.clear();
        placaEntrada.requestFocus();
    }

    private void verCuenta() throws ParqueaderoException {
        Cuenta c = servicio.calcularCuenta(placaSalida.getText(), fecha.obtener(), kwhSalida.getText());
        detalle.setText("(Vista previa: todavía no se ha cobrado)\n\n" + describir(c));
    }

    private void cobrarSalida() throws ParqueaderoException {
        Cuenta c = servicio.registrarSalida(placaSalida.getText(), fecha.obtener(), kwhSalida.getText());
        detalle.setText("SALIDA REGISTRADA\n\n" + describir(c));
        placaSalida.clear();
        mostrar(Alert.AlertType.INFORMATION, "Total a pagar: " + Dinero.formatear(c.total()));
    }

    private void anular() throws ParqueaderoException {
        Ticket t = servicio.anular(placaAnular.getText(), fecha.obtener());
        detalle.setText("Registro anulado.\nRecibo: " + t.id() + "\nVehículo: " + t.vehiculo()
                + "\nAnulado el: " + Fechas.formatear(t.salida()) + "\nNo se cobra nada y el puesto quedó libre.");
        placaAnular.clear();
    }

    private void generarCierre() throws ParqueaderoException {
        LocalDate dia = diaCierre.getValue();
        if (dia == null) {
            throw new FechaInvalidaException("Elija el día del cierre.");
        }
        Path archivo = servicio.generarCierre(dia);
        CierreCaja c = servicio.calcularCierre(dia);
        detalle.setText("CIERRE DE CAJA " + Fechas.formatear(dia)
                + "\nCarros: " + c.carros().cantidad() + " - " + Dinero.formatear(c.carros().valor())
                + "\nCamionetas: " + c.camionetas().cantidad() + " - " + Dinero.formatear(c.camionetas().valor())
                + "\nMotos: " + c.motos().cantidad() + " - " + Dinero.formatear(c.motos().valor())
                + "\nEnergía (ya incluida): " + Energia.formatear(c.kwhTotales()) + " kWh - "
                + Dinero.formatear(c.valorEnergia())
                + "\nTOTAL: " + c.cantidadTotal() + " - " + Dinero.formatear(c.valorTotal())
                + "\n\nArchivo: " + archivo.toAbsolutePath());
    }

    private static String describir(Cuenta cuenta) {
        long horas = cuenta.minutos() / 60;
        long minutos = cuenta.minutos() % 60;
        StringBuilder sb = new StringBuilder();
        sb.append("Vehículo: ").append(cuenta.vehiculo()).append('\n');
        sb.append("Entrada: ").append(Fechas.formatear(cuenta.ingreso())).append('\n');
        sb.append("Salida:  ").append(Fechas.formatear(cuenta.salida())).append('\n');
        sb.append("Tiempo: ").append(horas).append(" h ").append(minutos).append(" min\n");
        if (cuenta.minutos() <= Reglas.MINUTOS_GRATIS) {
            sb.append("Fracciones: 0 (los primeros ").append(Reglas.MINUTOS_GRATIS).append(" minutos son gratis)\n");
        } else {
            sb.append("Fracciones: ").append(cuenta.fracciones()).append(" (")
                    .append(cuenta.fraccionesNocturnas()).append(" nocturnas)\n");
        }
        sb.append("Parqueo: ").append(Dinero.formatear(cuenta.parqueo())).append('\n');
        sb.append("Descuento eléctrico: -").append(Dinero.formatear(cuenta.descuento())).append('\n');
        sb.append("Energía: ").append(Energia.formatear(cuenta.kwh())).append(" kWh = ")
                .append(Dinero.formatear(cuenta.energia())).append('\n');
        sb.append("TOTAL A PAGAR: ").append(Dinero.formatear(cuenta.total()));
        return sb.toString();
    }

    // ---------------------------------------------------------------- soporte

    /** Toda accion pasa por aqui: un error se muestra en un mensaje y la aplicacion sigue abierta. */
    private void ejecutar(Accion accion) {
        try {
            accion.ejecutar();
        } catch (ParqueaderoException e) {
            mostrar(Alert.AlertType.WARNING, e.getMessage());
        } catch (Exception e) {
            mostrar(Alert.AlertType.ERROR, "Ocurrió un error inesperado: " + e.getMessage());
        } finally {
            refrescar();
        }
    }

    private void refrescar() {
        tabla.getItems().setAll(servicio.vehiculosAdentro());
        cuposCarros.setText("Puestos libres de carros: " + servicio.cuposLibresCarros() + " de " + Reglas.CUPOS_CARROS);
        cuposMotos.setText("Puestos libres de motos: " + servicio.cuposLibresMotos() + " de " + Reglas.CUPOS_MOTOS);
        actualizarCampoKwh();
    }

    static void mostrar(Alert.AlertType tipo, String mensaje) {
        Alert alerta = new Alert(tipo, mensaje);
        alerta.setHeaderText(null);
        alerta.showAndWait();
    }
}
