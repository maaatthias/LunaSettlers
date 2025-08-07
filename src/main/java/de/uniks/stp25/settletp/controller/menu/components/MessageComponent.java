package de.uniks.stp25.settletp.controller.menu.components;

import de.uniks.stp25.settletp.model.Message;
import de.uniks.stp25.settletp.model.enums.*;
import de.uniks.stp25.settletp.model.token.TokenProvider;
import de.uniks.stp25.settletp.services.*;
import de.uniks.stp25.settletp.services.rest.MessageService;
import de.uniks.stp25.settletp.util.AppLogger;
import de.uniks.stp25.settletp.util.Dialog;
import java.time.ZoneId;
import java.time.ZonedDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Objects;
import java.util.function.Consumer;
import javafx.beans.binding.Bindings;
import javafx.fxml.FXML;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.input.MouseButton;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.scene.text.Text;
import javafx.stage.Popup;
import javax.inject.Inject;
import org.fulib.fx.FulibFxApp;
import org.fulib.fx.annotation.controller.Component;
import org.fulib.fx.annotation.event.OnRender;
import org.fulib.fx.annotation.param.Param;
import org.fulib.fx.controller.Subscriber;

@Component(view = "MessageComponent.fxml")
public class MessageComponent extends HBox {

    public static Popup activeDeletePopup;

    @FXML
    private Text messageText;
    @FXML
    private Label timeStamp;
    @FXML
    private Region spacer;
    @FXML
    public StackPane bubble;
    @FXML
    private VBox messageBox;

    public static final AppLogger logger = AppLogger.of(MessageComponent.class);

    @Inject
    TokenProvider tokenProvider;
    @Inject
    MessageService messageService;
    @Inject
    Subscriber subscriber;
    @Inject
    SoundService soundService;

    String groupId;

    @Param("item")
    public Message messageItem;

    @Param("editAction")
    public Consumer<Message> editAction;

    @Inject
    public MessageComponent() {
        // Constructor
    }

    @OnRender
    public void renderMessage() {
        // Fill content
        messageText.setText(messageItem.body());
        ZonedDateTime utcTime = ZonedDateTime.parse(messageItem.createdAt());
        ZonedDateTime cestTime = utcTime.withZoneSameInstant(ZoneId.of("Europe/Berlin"));

        if (messageText.getText().toLowerCase().replaceAll("\\s+", "").contains("ralfschumacher")) {
            soundService.playSoundEffect(SoundEnum.MESSAGE_SOUND2);
        } else {
            soundService.playText(messageText.getText());
        }

        DateTimeFormatter formatter = DateTimeFormatter.ofPattern("HH:mm dd.MM");
        timeStamp.setText(cestTime.format(formatter));

        // Wrap text to message box width minus 10 px padding
        messageText.wrappingWidthProperty().bind(
            Bindings.subtract(messageBox.widthProperty(), 10)
        );

        // Determine ownership
        String currentUserId = tokenProvider.getCurrentUser()._id();
        String senderId = messageItem.sender();
        boolean isOwn = senderId.equals(currentUserId);

        // Layout alignment
        this.setAlignment(isOwn ? Pos.CENTER_RIGHT : Pos.CENTER_LEFT);
        getChildren().setAll(isOwn ? spacer : bubble, isOwn ? bubble : spacer);

        // === Delete Popup ===
        Popup deletePopup = new Popup();
        Button deleteButton = new Button("Delete");
        Button editButton = new Button("Edit");
        VBox vBox = new VBox();
        vBox.getChildren().addAll(deleteButton, editButton);
        deleteButton.setStyle("-fx-background-color: #831707;" +
            "-fx-background-radius: 10;" +
            " -fx-text-fill: white;" +
            " -fx-border-radius: 10;" +
            "-fx-border-width: 2;" +
            " -fx-border-color: #4B282A;" +
            " -fx-font-size: 24px;" +
            " -fx-padding: 6 12;");
        editButton.setStyle("-fx-background-color: #b86807;" +
            "-fx-background-radius: 10;" +
            " -fx-text-fill: white;" +
            " -fx-border-radius: 10;" +
            "-fx-border-width: 2;" +
            " -fx-border-color: #4B282A;" +
            " -fx-font-size: 24px;" +
            " -fx-padding: 6 12;");
        deletePopup.getContent().add(vBox);

        // === Confirmation Popup ===
        Popup confirmPopup = new Popup();
        VBox confirmBox = new VBox(10);
        confirmBox.getStylesheets().add(Objects.requireNonNull(Dialog.class.getResource(
                "/de/uniks/stp25/settletp/style/general.css"
            )).toExternalForm()
        );
        confirmBox.getStyleClass().add("confirm-popup");
        Label confirmLabel = new Label("Are you sure?");
        confirmLabel.setAlignment(Pos.CENTER);
        confirmLabel.setMaxWidth(Double.MAX_VALUE);
        VBox.setMargin(confirmLabel, new Insets(0, 0, 15, 0));
        Button yesButton = new Button("Delete");
        yesButton.getStyleClass().add("auth-button-red");
        Button cancelButton = new Button("Cancel");
        cancelButton.getStyleClass().add("auth-button");
        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);
        yesButton.setDefaultButton(true);
        HBox confirmButtons = new HBox(10, yesButton, spacer, cancelButton);
        HBox.setMargin(confirmButtons, new Insets(0, 15, 0, 15));
        confirmBox.getChildren().addAll(confirmLabel, confirmButtons);
        confirmPopup.getContent().add(confirmBox);

        // === Event handlers ===

        // Show delete popup on right-click
        bubble.setOnMousePressed(event -> {
            if (event.getButton() == MouseButton.SECONDARY && isOwn) {
                if (activeDeletePopup != null) {
                    activeDeletePopup.hide();
                }
                deletePopup.show(bubble, event.getScreenX(), event.getScreenY());
                activeDeletePopup = deletePopup;
            } else {
                deletePopup.hide();
            }
        });

        // Hide delete popup on other clicks
        this.setOnMousePressed(event -> {
            if (event.getButton() != MouseButton.SECONDARY) {
                if (activeDeletePopup != null) {
                    activeDeletePopup.hide();
                    activeDeletePopup = null;
                }
                confirmPopup.hide();
            }
        });

        // Show a confirmation popup when delete is clicked
        deleteButton.setOnAction(e -> {
            double x = deletePopup.getX();
            double y = deletePopup.getY();
            deletePopup.hide();
            activeDeletePopup = null;
            confirmPopup.show(bubble, x, y);
        });

        editButton.setOnAction(e -> {
            editAction.accept(messageItem);
            deletePopup.hide();
            activeDeletePopup = null;
        });

        // Confirm deletion
        yesButton.setOnAction(e -> {
            confirmPopup.hide();
            deleteMessage();
        });

        // Cancel deletion
        cancelButton.setOnAction(e -> confirmPopup.hide());
    }

    private void deleteMessage() {
        subscriber.subscribe(
            this.messageService.deleteMessage("groups", groupId, this.messageItem._id())
                .observeOn(FulibFxApp.FX_SCHEDULER)
                .subscribe(
                    message -> logger.info("Message Component", "Message deleted successfully"),
                    throwable -> logger.error("Message Component", "Error deleting message",
                        throwable)
                )
        );
    }
}