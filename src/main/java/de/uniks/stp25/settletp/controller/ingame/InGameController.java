package de.uniks.stp25.settletp.controller.ingame;

import static de.uniks.stp25.settletp.util.ControllerUtil.configureListView;
import static de.uniks.stp25.settletp.util.ControllerUtil.scrollToBottom;

import de.uniks.stp25.settletp.App;
import de.uniks.stp25.settletp.controller.SimpleController;
import de.uniks.stp25.settletp.controller.ingame.components.DevelopmentCardMenuComponent;
import de.uniks.stp25.settletp.controller.ingame.components.DiscardComponent;
import de.uniks.stp25.settletp.controller.ingame.components.EventMessageComponent;
import de.uniks.stp25.settletp.controller.ingame.components.FigureTextures;
import de.uniks.stp25.settletp.controller.ingame.components.HudComponent;
import de.uniks.stp25.settletp.controller.ingame.components.PlayerComponent;
import de.uniks.stp25.settletp.controller.ingame.components.TimeDiceComponent;
import de.uniks.stp25.settletp.controller.ingame.components.TradeOfferFromOriginComponent;
import de.uniks.stp25.settletp.model.Game;
import de.uniks.stp25.settletp.model.Move;
import de.uniks.stp25.settletp.model.Player;
import de.uniks.stp25.settletp.model.State;
import de.uniks.stp25.settletp.model.User;
import de.uniks.stp25.settletp.model.cache.ActiveGameCache;
import de.uniks.stp25.settletp.model.cache.GameOverCache;
import de.uniks.stp25.settletp.model.enums.SoundEnum;
import de.uniks.stp25.settletp.model.token.TokenProvider;
import de.uniks.stp25.settletp.network.websocket.WebSocketBus;
import de.uniks.stp25.settletp.services.ActiveGameService;
import de.uniks.stp25.settletp.services.BoardService;
import de.uniks.stp25.settletp.services.SoundService;
import de.uniks.stp25.settletp.services.annotation.OnEvent;
import de.uniks.stp25.settletp.util.AppLogger;
import de.uniks.stp25.settletp.util.ControllerUtil;
import java.util.Comparator;
import java.util.Map;
import javafx.animation.PauseTransition;
import javafx.application.Platform;
import javafx.beans.value.ChangeListener;
import javafx.collections.FXCollections;
import javafx.collections.ListChangeListener;
import javafx.collections.MapChangeListener;
import javafx.collections.ObservableList;
import javafx.fxml.FXML;
import javafx.scene.Node;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.ListView;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Pane;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.util.Duration;
import javax.inject.Inject;
import javax.inject.Provider;
import org.fulib.fx.annotation.controller.Controller;
import org.fulib.fx.annotation.controller.Title;
import org.fulib.fx.annotation.event.OnDestroy;
import org.fulib.fx.annotation.event.OnInit;
import org.fulib.fx.annotation.event.OnRender;
import org.fulib.fx.annotation.param.Param;
import org.fulib.fx.controller.Subscriber;


/**
 * Controller responsible for rendering the game board as a collection of modular components.
 */
@Controller
@Title("Luna Settlers - In Game")
public class InGameController extends SimpleController {

    public static final AppLogger log = AppLogger.of(InGameController.class);

    @FXML
    public StackPane overlayPane;
    @FXML
    public HBox gameOverlayBox;
    // Pane that hosts the rendered board (formerly mapBox in FXML)
    @FXML
    public Pane boardPane;
    @FXML
    public ListView<Move> eventLogListView;
    private final ListChangeListener<Move> moveAddedListener = e -> {
        if (e.next() && e.wasAdded()) {
            scrollToBottom(eventLogListView);
        }
    };
    @FXML
    public ListView<Player> playersList;
    private final MapChangeListener<String, User> userChangeListener = change -> {
        if (playersList != null) {
            Platform.runLater(playersList::refresh);
        }
    };
    @FXML
    public Label username;
    @FXML
    public Label turnLabel;
    @FXML
    public Button burgerMenuButton;
    @FXML
    public VBox fullScreenVbox;
    @FXML
    public HBox centerBox;
    @FXML
    public StackPane centerPane;
    @FXML
    public VBox topBarBox;
    // -------- Board rendering helpers --------
    @Inject
    public Provider<HudComponent> hudComponentProvider;
    @Inject
    public Provider<PlayerComponent> playerComponentProvider;
    @Inject
    public Provider<TimeDiceComponent> timeDiceComponentProvider;
    @Inject
    public Provider<EventMessageComponent> eventMessageComponentProvider;
    @Inject
    public Provider<DiscardComponent> discardMenuComponentProvider;
    @Inject
    public Provider<TradeOfferFromOriginComponent> tradeOfferFromOriginComponentProvider;
    @Inject
    public Provider<DevelopmentCardMenuComponent> developementCardMenuComponentProvider;
    @Inject
    public Provider<SoundService> soundServiceProvider;
    @Inject
    public ActiveGameCache activeGameCache;
    @Inject
    public GameOverCache gameOverCache;
    @Inject
    public ActiveGameService activeGameService;
    @Inject
    public BoardService boardService;
    @Inject
    public TokenProvider tokenProvider;
    @Param("game")
    public Game game;
    @Inject
    Subscriber subscriber;
    @Inject
    WebSocketBus webSocketBus;
    ObservableList<Player> players = FXCollections.observableArrayList();
    /* -------------------- new geometry / binding service -------------------- */
    final ObservableList<Map<String, String>> states = FXCollections.observableArrayList();
    Move move;
    @Inject
    App app;
    private ChangeListener<State> currentStateListener;
    @FXML
    private VBox ownPlayerContainer;
    private HudComponent hudComponent;
    // Component shown for players in the list (opponents)
    private PlayerComponent listPlayerComponent;
    // Component that displays the own/active player at the bottom bar
    private PlayerComponent ownPlayerComponent;
    private TimeDiceComponent timeDiceComponent;
    private DiscardComponent discardMenuComponent;
    private TradeOfferFromOriginComponent tradeOfferFromOriginComponent;
    private DevelopmentCardMenuComponent developmentCardMenuComponent;
    private final Pane overlayPaneDim = new Pane();

    // --- Helper for player list filtering ---
    private javafx.collections.transformation.FilteredList<Player> otherPlayersList;
    private ChangeListener<Player> otherPlayersFilterListener;

    @Inject
    public InGameController() {
    }

    @OnInit
    public void init() {
        currentStateListener = (observable, oldValue, newValue) -> handleFinishedGame();

        activeGameService.addDispatcher(this);
        activeGameCache.getUsers().addListener(userChangeListener);
        activeGameCache.getState().addListener(currentStateListener);

        players = activeGameCache.getPlayers();
    }

    @OnRender
    public void setupBoard() {
        boardService.initialize(game, boardPane);
        boardService.setupBoardRendering();
    }

    @OnRender(1)
    public void renderEventLog() {
        configureListView(app, eventLogListView, activeGameCache.getMoves(),
            move -> app.initAndRender(eventMessageComponentProvider.get(), Map.of("move", move)));
        activeGameCache.getMoves().addListener(moveAddedListener);
    }

    @OnRender(1)
    public void renderTimeDice() {
        timeDiceComponent = timeDiceComponentProvider.get();
        app.initAndRender(timeDiceComponent, Map.of("parentPane", centerPane));
    }


    @OnRender(1)
    public void renderPlayerList() {

        // Create a filtered view on the players list that will constantly exclude the
        // currently active player. This avoids recreating Sorted/Filtered lists every
        // time the current player changes and therefore prevents listener leaks.

        otherPlayersList = new javafx.collections.transformation.FilteredList<>(players);

        // Listener that updates the predicate whenever the current player changes.
        otherPlayersFilterListener = (obs, oldPlayer, newPlayer) -> {
            if (newPlayer == null) {
                return;
            }
            otherPlayersList.setPredicate(p -> !p.userId().equals(newPlayer.userId()));
        };

        // Register listener and apply predicate once with current value (if available)
        activeGameCache.getCurrentPlayerProperty().addListener(otherPlayersFilterListener);
        if (activeGameCache.getCurrentPlayerProperty().get() != null) {
            Player cp = activeGameCache.getCurrentPlayerProperty().get();
            otherPlayersList.setPredicate(p -> !p.userId().equals(cp.userId()));
        }

        configureListView(app, playersList, otherPlayersList, player -> {
            var user = activeGameCache.getUsers().get(player.userId());
            if (user == null) {
                log.warn("InGameController", "User for player {} is null, skipping render.",
                    player.userId());
                user = new User(player.userId(), "", "online", "", "", null);
            }
            listPlayerComponent = playerComponentProvider.get();
            return app.initAndRender(listPlayerComponent, Map.of("player", player, "user", user));
        }, Comparator.comparing(p -> {
            var user = activeGameCache.getUsers().get(p.userId());
            String name = user != null ? user.name() : null;
            return name != null ? name : "";
        }));
    }

    @OnRender(5)
    public void renderOwnPlayer() {
        activeGameCache.getCurrentPlayerProperty().addListener((obs, oldPlayer, newPlayer) -> {
            if (newPlayer == null) {
                return;
            }
            Platform.runLater(() -> {
                // Remove and properly dispose previously rendered component to avoid leaks
                if (!ownPlayerContainer.getChildren().isEmpty()) {
                    Node previous = ownPlayerContainer.getChildren().get(0);
                    app.destroy(previous);
                    ownPlayerContainer.getChildren().clear();
                }

                User user = tokenProvider.getCurrentUser();
                ownPlayerComponent = playerComponentProvider.get();
                app.initAndRender(ownPlayerComponent,
                    Map.of("player", newPlayer, "user", user, "parentVBox", ownPlayerContainer));
            });
        });
    }

    @OnRender(3)
    public void renderHud() {
        hudComponent = hudComponentProvider.get();
        app.initAndRender(hudComponent,
            Map.of("parent", topBarBox, "parentOverlay", overlayPane, "inGameController", this));
    }

    @OnRender(5)
    public void renderDevCardMenu() {
        developmentCardMenuComponent = developementCardMenuComponentProvider.get();
        app.initAndRender(developmentCardMenuComponent, Map.of("parentOverlay", overlayPane));
    }

    @OnEvent("drop")
    public void renderDiscardMenu() {
        double delay = TimeDiceComponent.getDiceAnimationCompleteMilli();
        PauseTransition pause = new PauseTransition(Duration.millis(delay));
        pause.setOnFinished(event -> {
            overlayPane.getChildren().add(overlayPaneDim);
            ControllerUtil.dimmer(overlayPaneDim);
            discardMenuComponent = discardMenuComponentProvider.get();
            app.initAndRender(discardMenuComponent, Map.of("parentOverlay", overlayPane));
        });
        pause.play();
    }

    @OnEvent("offer")
    public void renderOfferMenu() {
        tradeOfferFromOriginComponent = tradeOfferFromOriginComponentProvider.get();
        app.initAndRender(tradeOfferFromOriginComponent,
            Map.of("parentOverlay", overlayPane, "TimeDiceComponent", timeDiceComponent));
    }

    // ______ Event and Turn handler ________
    @OnEvent("founding-roll")
    private void handleFoundingRoll(Map<String, Object> event1) {
        log.info("Event", "Founding roll event received: {}", event1);
        activeGameService.rollDiceForFounding();
    }

    @OnEvent("founding-settlement-1")
    private void handleFoundingSettlement1(Map<String, Object> event) {
        boardService.currentFoundingAction = "founding-settlement-1";
        event.get("type"); // Just to ensure the event is processed
        // reset any previous previews so building preview starts fresh
        boardService.activateSettlementPreview();
    }

    @OnEvent("founding-road-1")
    private void handleFoundingRoad() {
        boardService.currentFoundingAction = "founding-road-1";
        boardService.deactivateSettlementPreview();
        // reset previous road preview so it can be reactivated
        boardService.deactivateRoadPreview();
        boardService.activateRoadPreview();

    }

    @OnEvent("founding-settlement-2")
    private void handleFoundingSettlement2() {
        boardService.currentFoundingAction = "founding-settlement-2";
        boardService.activateSettlementPreview();
    }

    @OnEvent("founding-road-2")
    private void handleFoundingRoad2() {
        boardService.currentFoundingAction = "founding-road-2";
        boardService.deactivateSettlementPreview();
        // reset previous road preview so it can be reactivated
        boardService.deactivateRoadPreview();
        boardService.activateRoadPreview();
    }

    @OnEvent("roll")
    private void handleRoll() {
        activeGameService.rollDice();

        java.util.Map<String, String> state = activeGameService.getGameStateLabel();
        if (state != null && !state.isEmpty()) {
            setRollText(state.getOrDefault("name", ""));
        }
    }

    @OnEvent("rob")
    private void handleRobMessage() {
        overlayPane.getChildren().remove(overlayPaneDim);
    }

    private void handleFinishedGame() {
        if (activeGameCache.getState().get() != null
            && activeGameCache.getState().get().winner() != null) {
            soundServiceProvider.get().playSoundEffect(SoundEnum.WIN_MATCH_SOUND);
            app.show("/login/mainMenu/mainLobby/gameLobby/inGame/gameOver");
        }
    }

    private void pauseForDiceResultBuild(Map<String, String> newState) {
        double delay = TimeDiceComponent.getDiceResultViewDurationMilli();
        PauseTransition pause = new PauseTransition(Duration.millis(delay));
        pause.setOnFinished(event -> {
            log.info("Ingame", "Pause done, setting build text");
            setBuildText(newState.get("name"));
        });
        pause.play();
    }

    private void pauseForDiceResultRob(Map<String, String> newState) {
        double delay = TimeDiceComponent.getDiceAnimationCompleteMilli();
        PauseTransition pause = new PauseTransition(Duration.millis(delay));
        pause.setOnFinished(event -> {
            log.info("Ingame", "Pause done, setting robber text");
            setRobberText(newState.get("name"));
        });
        pause.play();
    }

    private void setFoundingSettlement1Text(String name) {
        turnLabel.setText(name + "'s Turn: " + "Founding First Outpost");
    }

    private void setFoundingRoad1Text(String name) {
        turnLabel.setText(name + "'s Turn: " + "Founding First Hyperlane");
    }

    private void setFoundingSettlement2Text(String name) {
        turnLabel.setText(name + "'s Turn: " + "Founding Second Outpost");
    }

    private void setFoundingRoad2Text(String name) {
        turnLabel.setText(name + "'s Turn: " + "Founding Second Hyperlane");
    }

    private void setRollText(String name) {
        turnLabel.setText(name + "'s Turn: " + "Rolling...");
    }

    private void setBuildText(String name) {
        turnLabel.setText(name + "'s Turn: " + "Building...");
    }

    private void setRobberText(String name) {
        turnLabel.setText(name + "'s Turn: " + "Placing Robber...");
    }

    @OnEvent("change-label")
    public void changeLabel(Map<String, Map<String, String>> event) {
        Map<String, String> newState = event.get("state");
        Platform.runLater(() -> setLabelText(newState));
        if (newState != null) {
            states.add(newState);
        }
    }

    @OnEvent("not-my-turn")
    private void handleNotMyTurn() {
        boardService.deactivateRoadPreview();
        boardService.deactivateSettlementPreview();
        boardService.deactivateCityPreview();
        // Update turn label based on the current game state
        java.util.Map<String, String> state = activeGameService.getGameStateLabel();
        if (state != null && !state.isEmpty()) {
            setLabelText(state);
        }
        overlayPane.getChildren().remove(overlayPaneDim);
    }

    private void setLabelText(java.util.Map<String, String> state) {
        switch (state.get("action")) {
            case "founding-settlement-1" -> setFoundingSettlement1Text(state.get("name"));
            case "founding-settlement-2" -> setFoundingSettlement2Text(state.get("name"));
            case "founding-road-1" -> setFoundingRoad1Text(state.get("name"));
            case "founding-road-2" -> setFoundingRoad2Text(state.get("name"));
            case "roll" -> setRollText(state.get("name"));
            case "build" -> pauseForDiceResultBuild(state);
            case "rob" -> pauseForDiceResultRob(state);
        }
    }

    @OnEvent("eventlog-update")
    private void handleEventLogUpdate(Map<String, Object> event) {
        move = (Move) event.get("move");
    }

    @OnDestroy
    public void destroy() {
        // Init GOC just before AGC is cleaned
        gameOverCache.setGameId(game._id());

        FigureTextures.clear();

        // Remove dynamically registered listeners to prevent memory leaks and duplicate callbacks
        activeGameCache.getMoves().removeListener(moveAddedListener);
        activeGameCache.getUsers().removeListener(userChangeListener);
        activeGameCache.getState().removeListener(currentStateListener);
        boardService.clean();

        activeGameCache.clean();
        activeGameService.clean();
        boardPane.getChildren().clear();
        this.players.clear();
        this.subscriber.dispose();
        dispose();
        activeGameService.removeDispatcher(this);
        hudComponent.destroy();
        if (listPlayerComponent != null) {
            listPlayerComponent.destroy();
        }
        if (ownPlayerComponent != null) {
            ownPlayerComponent.destroy();
        }

        // Remove player list filter listener to avoid leaking this controller instance
        if (otherPlayersFilterListener != null) {
            activeGameCache.getCurrentPlayerProperty().removeListener(otherPlayersFilterListener);
        }
        timeDiceComponent.destroy();
        if (discardMenuComponent != null) {
            discardMenuComponent.destroy();
        }
        if (tradeOfferFromOriginComponent != null) {
            tradeOfferFromOriginComponent.destroy();
        }
        if (developmentCardMenuComponent != null) {
            developmentCardMenuComponent.destroy();
        }

        log.info("InGameController", "Destroyed");
    }
}
