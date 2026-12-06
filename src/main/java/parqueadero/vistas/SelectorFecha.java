package parqueadero.vistas;

import javafx.animation.KeyFrame;
import javafx.animation.Timeline;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.control.CheckBox;
import javafx.scene.control.Label;
import javafx.scene.control.TextField;
import javafx.scene.layout.HBox;
import javafx.util.Duration;
import parqueadero.excepciones.FechaInvalidaException;
import parqueadero.utilidades.Fechas;

import java.time.LocalDateTime;

/** Permite usar la hora del computador o escribir una fecha y hora a mano (dd/MM/aaaa HH:mm). */
public class SelectorFecha extends HBox {

    private final CheckBox usarComputador = new CheckBox("Usar la hora del computador");
    private final TextField campo = new TextField();

    public SelectorFecha() {
        super(10);
        setAlignment(Pos.CENTER_LEFT);
        setPadding(new Insets(4, 0, 4, 0));

        campo.setPromptText("dd/MM/aaaa HH:mm");
        campo.setPrefColumnCount(12);
        usarComputador.setSelected(true);
        campo.disableProperty().bind(usarComputador.selectedProperty());
        mostrarHoraActual();

        Timeline reloj = new Timeline(new KeyFrame(Duration.seconds(1), e -> {
            if (usarComputador.isSelected()) {
                mostrarHoraActual();
            }
        }));
        reloj.setCycleCount(Timeline.INDEFINITE);
        reloj.play();

        getChildren().addAll(new Label("Fecha y hora de la operación:"), usarComputador, campo);
    }

    private void mostrarHoraActual() {
        campo.setText(Fechas.formatear(Fechas.ahora()));
    }

    public LocalDateTime obtener() throws FechaInvalidaException {
        return usarComputador.isSelected() ? Fechas.ahora() : Fechas.parsear(campo.getText());
    }
}
