package de.uniks.stp25.settletp.controller.ingame.components;

import static de.uniks.stp25.settletp.util.ControllerUtil.*;

import de.uniks.stp25.settletp.*;
import de.uniks.stp25.settletp.model.*;
import de.uniks.stp25.settletp.model.enums.*;
import de.uniks.stp25.settletp.model.network.*;
import de.uniks.stp25.settletp.network.websocket.*;
import de.uniks.stp25.settletp.services.*;
import de.uniks.stp25.settletp.services.rest.*;
import de.uniks.stp25.settletp.util.*;
import io.reactivex.rxjava3.disposables.*;
import java.util.*;
import java.util.Map;
import java.util.function.*;
import javafx.collections.*;
import javafx.fxml.*;
import javafx.scene.control.*;
import javafx.scene.layout.*;
import javax.inject.*;
import org.fulib.fx.*;
import org.fulib.fx.annotation.controller.*;
import org.fulib.fx.annotation.event.*;
import org.fulib.fx.annotation.param.*;
import org.fulib.fx.constructs.forloop.*;
import org.fulib.fx.controller.*;

@Component(view = "ChatComponent.fxml")
public class ChatComponent extends VBox {

    public static final AppLogger log = AppLogger.of(ChatComponent.class);

    @Inject
    FulibFxApp app;

    @Inject
    public FxFor fxFor;
    @Inject
    public Subscriber subscriber;
    @Inject
    public Provider<ChatMessageComponent> messageComponentProvider;
    @Inject
    public MessageService messageService;
    @Inject
    WebSocketBus webSocketBus;
    @Inject
    SoundService soundService;

    @FXML
    private ListView<Message> messageListView;
    @FXML
    private TextField messageField;
    @FXML
    private Button sendButton;

    @Param("gameID")
    public String gameID;
    @Param("notifyForNewMessages")
    public Runnable notifyForNewMessages;

    private final ObservableList<Message> messages = FXCollections.observableArrayList();
    private boolean transparentBackground;
    private boolean renderWithoutChatBar = false;
    private Message editingMessage = null;

    @Inject
    public ChatComponent() {

    }

    @OnRender
    public void onRender() {
        messages.clear();
        subscriber.subscribe(
            messageService.getMessages("games", gameID)
                .observeOn(FulibFxApp.FX_SCHEDULER)
                .subscribe(
                    messageList -> {
                        // Filter out map voting messages from historical messages
                        messageList.stream()
                            .filter(message -> !message.body().startsWith("##MAPVOTE##")
                                && !message.body().startsWith("##MAPSELECTION##"))
                            .forEach(messages::add);
                    },
                    err -> log.error("CC", "Error loading messages: " + err)
                )
        );
        // WebSocket synchronization
        subscriber.subscribe(this.webSocketBus.gameMessageEvents(
                gameMsgEvent -> gameMsgEvent.event().contains(this.gameID))
            .observeOn(FulibFxApp.FX_SCHEDULER).subscribe(this::handleEvent, this::handleError)
        );
        // Send on Enter or button click
        messageField.setOnAction(e -> sendMessage());
        sendButton.setOnAction(e -> sendMessage());

        // set own opacity to 1% so clicks can be intercepted
        this.setStyle("-fx-background-color: rgba(0,0,0,0.01)");
    }

    @OnRender(1)
    public void renderMessages() {
        configureListView((App) app,
            messageListView,
            messages,
            message -> app.initAndRender(messageComponentProvider.get(),
                Map.of("item", message, "gameID", gameID, "layout",
                    (BooleanSupplier) this::getTransparentBackground, "editAction",
                    (Consumer<Message>) this::editMessage)),
            Comparator.comparing(Message::createdAt),
            true
        );
    }

    public void editMessage(Message message) {
        editingMessage = message;
        messageField.setText(message.body());
    }

    @OnDestroy
    public void destroy() {
        subscriber.dispose();
    }

    /**
     * Handle incoming WebSocket events for messages.
     */
    private void handleEvent(Event<Message> evt) {
        String evtName = evt.event();
        Message m = evt.data();

        // Filter out map voting messages - don't show them in chat
        if (m.body().startsWith("##MAPVOTE##") || m.body().startsWith("##MAPSELECTION##")) {
            return; // Skip voting messages
        }

        if (evtName.endsWith(".created")) {
            messages.add(m);

            soundService.playSoundEffect(SoundEnum.MESSAGE_SOUND);

            if (m.body().toLowerCase().replaceAll("\\s+", "").contains("ralfschumacher")) {
                soundService.playSoundEffect(SoundEnum.MESSAGE_SOUND2);
            } else {
                soundService.playText(m.body());
            }

            // notify so new message is received
            this.notifyForNewMessages.run();
        } else if (evtName.endsWith(".updated")) {
            messages.removeIf(x -> x._id().equals(m._id()));
            messages.add(m);
        } else if (evtName.endsWith(".deleted")) {
            messages.removeIf(x -> x._id().equals(m._id()));
        }
    }

    /**
     * Handle WebSocket errors.
     */
    private void handleError(Throwable err) {
        log.error("WS", "WebSocket error", err);
    }

    /**
     * Send a new chat message via REST and rely on WebSocket for updates.
     */
    private void sendMessage() {
        String content = messageField.getText().trim();
        if (content.isEmpty()) {
            return;
        }
        if (editingMessage != null) {
            subscriber.subscribe(
                messageService.updateMessage("games", gameID, editingMessage._id(),
                    content).observeOn(FulibFxApp.FX_SCHEDULER).subscribe(
                    sent -> {
                    },
                    err -> log.error("CC", "Error updating message: " + err)
                )
            );
            editingMessage = null;
        } else {
            Disposable d = messageService.createMessage("games", gameID, content)
                .observeOn(FulibFxApp.FX_SCHEDULER)
                .subscribe(
                    sent -> {
                    },
                    err -> log.error("CC", "Error sending message: " + err)
                );
            subscriber.subscribe(d);
        }
        messageField.clear();
    }

    public void setTransparentBackground() {
        this.transparentBackground = true;
    }

    public void setRenderWithoutChatBar(boolean dontRender) {
        if (this.renderWithoutChatBar != dontRender) {
            // change display state of chatBar dynamically
            this.messageField.setVisible(!dontRender);
            this.sendButton.setVisible(!dontRender);
            // request focus for chat bar
            if (!dontRender) {
                this.messageField.requestFocus();
            }
            this.renderWithoutChatBar = dontRender;
        }
    }

    public boolean getTransparentBackground() {
        return this.transparentBackground;
    }

    /**
     * this method clears all previous input to the chat field
     */
    public void clearInput() {
        this.messageField.setText("");
        // give focus to button so the key_type event from opening chat will not result in a typed c
        this.sendButton.requestFocus();
    }
}