package de.uniks.stp25.settletp.controller.ingame.components;

import de.uniks.stp25.settletp.model.*;
import de.uniks.stp25.settletp.model.cache.*;
import de.uniks.stp25.settletp.services.*;
import de.uniks.stp25.settletp.util.*;
import java.util.*;
import java.util.Map;
import javafx.application.*;
import javafx.beans.value.*;
import javafx.collections.*;
import javafx.fxml.*;
import javafx.scene.control.*;
import javafx.scene.image.*;
import javafx.scene.layout.*;
import javafx.scene.paint.*;
import javax.inject.*;
import org.fulib.fx.annotation.controller.*;
import org.fulib.fx.annotation.event.*;
import org.fulib.fx.annotation.param.*;

@Component(view = "PlayerComponent.fxml")
public class PlayerComponent extends StackPane {

    @FXML
    public Label playerNameLabel;
    @FXML
    public ImageView playerAvatarImage;
    @FXML
    public Label resourceCountLabel;
    @FXML
    public Label victoryPointCountLabel;
    @FXML
    public Label longestRoadCountLabel;
    @FXML
    public Label alienInvasionCountLabel;
    @FXML
    public ImageView backgroundImage;
    @FXML
    public ImageView victoryPointImageView;
    @FXML
    public ImageView longestRoadImageView;
    @FXML
    public ImageView resourceImageView;
    @FXML
    public ImageView alienInvasionImageView;
    @FXML
    public ImageView devCardImageView;
    @FXML
    public Label devCardCountLabel;

    @Inject
    public ActiveGameCache activeGameCache;

    @Inject
    public ActiveGameService activeGameService;

    private final List<MapChangeListener<String, User>> listeners = new ArrayList<>();
    private ChangeListener<Player> currentPlayerListener;


    @Param("player")
    Player player;

    @Param("user")
    User user;

    @Param("parentVBox")
    VBox parentVBox;

    private final ListChangeListener<Player> playerAddedListener = e -> {
        for (Player p : activeGameCache.getPlayers()) {
            if (p.userId().equals(player.userId())) {
                player = p;
                // Update development card count when player data changes
                updateDevCardCount();
            }
        }
        highlightVictoryPoints(activeGameCache.getPlayers().stream()
            .noneMatch(p -> p.victoryPoints() > player.victoryPoints()));

        highlightLargestArmy(player.hasLargestArmy());

        //highlightLongestRoad(player.hasLongestRoad());

        if (activeGameCache.getState().get() != null
            && activeGameCache.getState().get().longestRoadHolder() != null) {
            highlightLongestRoad(
                activeGameCache.getState().get().longestRoadHolder().equals(player.userId()));
        }
    };

    public String id;

    @Inject
    public PlayerComponent() {
    }

    @OnInit
    public void init() {
        listeners.add(change -> {
            if (user == null || user._id() == null) {
                return;
            }
            if (change.getKey().equals(user._id())) {
                if (change.wasAdded()) {
                    user = change.getValueAdded();
                }
                renderUserInfo();
            }
        });

        listeners.forEach(it -> this.activeGameCache.getUsers().addListener(it));
        activeGameCache.getPlayers().addListener(playerAddedListener);
    }

    @OnRender
    public void render() {
        if (parentVBox != null) {
            parentVBox.getChildren().addFirst(this);
            resourceCountLabel.setVisible(false);
            resourceImageView.setVisible(false);

            currentPlayerListener = (obs, oldPlayer, newPlayer) -> Platform.runLater(() -> {
                if (activeGameCache.getCurrentPlayerProperty().get() != null) {
                    victoryPointCountLabel.setText(
                        activeGameCache.getCurrentPlayerProperty().get().victoryPoints() + "");

                    longestRoadCountLabel.setText(player.longestRoad() + "");

                    alienInvasionCountLabel.setText(countOpenAlienCards() + "");

                    updateDevCardCount();

                    if (player.resources() != null) {
                        resourceCountLabel.setText(
                            activeGameCache.getCurrentPlayerProperty().get().resources()
                                .values()
                                .stream().mapToInt(Integer::intValue).sum() + "");
                    } else {
                        resourceCountLabel.setText("0");
                    }
                }
            });
            activeGameCache.getCurrentPlayerProperty().addListener(currentPlayerListener);
        }
    }

    private static final Map<String, Image> backgroundCache = new HashMap<>();

    @OnRender
    public void renderPlayer() {
        if (player.resources() != null) {
            resourceCountLabel.setText(
                player.resources().values().stream().mapToInt(Integer::intValue).sum() + "");
        } else {
            resourceCountLabel.setText("0");
        }

        victoryPointCountLabel.setText(player.victoryPoints() + "");
        longestRoadCountLabel.setText(player.longestRoad() + "");
        alienInvasionCountLabel.setText(countOpenAlienCards() + "");
        updateDevCardCount();

        if (player.color() != null && player.color().startsWith("#")) {
            backgroundImage.setImage(backgroundCache.computeIfAbsent(player.color(),
                c -> ControllerUtil.tintImage(backgroundImage.getImage(),
                    Color.web(player.color()))));
        }

        highlightVictoryPoints(activeGameCache.getPlayers().stream()
            .noneMatch(p -> p.victoryPoints() > player.victoryPoints()));

        highlightLargestArmy(player.hasLargestArmy());

        if (activeGameCache.getState().get() != null
            && activeGameCache.getState().get().longestRoadHolder() != null) {
            highlightLongestRoad(
                activeGameCache.getState().get().longestRoadHolder().equals(player.userId()));
        }

        // highlightLongestRoad(player.hasLongestRoad());
    }

    @OnRender
    public void renderUserInfo() {
        if (user == null) {
            return; // nothing to render yet
        }
        playerNameLabel.setText(user.name() != null ? user.name() : "");
        playerAvatarImage.setImage(AvatarUtil.loadAvatar(user.avatar(), 100, 100));
    }

    private int countOpenAlienCards() {
        if (player.developmentCards() == null) {
            return 0;
        }
        int amount = 0;
        for (DevelopmentCard card : player.developmentCards()) {
            if (card.revealed() && card.type().equals(("knight"))) {
                amount++;
            }
        }
        return amount;
    }

    private int countUnrevealedDevCards() {
        if (player.developmentCards() == null) {
            return 0;
        }
        int amount = 0;
        for (DevelopmentCard card : player.developmentCards()) {
            if (!card.revealed()) {
                amount++;
            }
        }
        return amount;
    }

    public void highlightLongestRoad(boolean highlight) {
        if (highlight) {
            longestRoadCountLabel.setStyle("-fx-text-fill: gold;");
        } else {
            longestRoadCountLabel.setStyle("");
        }
    }

    public void highlightVictoryPoints(boolean highlight) {
        if (highlight) {
            victoryPointCountLabel.setStyle("-fx-text-fill: gold;");
        } else {
            victoryPointCountLabel.setStyle("");
        }
    }

    public void highlightLargestArmy(boolean highlight) {
        if (highlight) {
            alienInvasionCountLabel.setStyle("-fx-text-fill: gold;");
        } else {
            alienInvasionCountLabel.setStyle("");
        }
    }

    private void updateDevCardCount() {
        int devCardCount = countUnrevealedDevCards();
        devCardCountLabel.setText(String.valueOf(devCardCount));
    }

    @OnDestroy
    public void destroy() {
        listeners.forEach(it -> this.activeGameCache.getUsers().removeListener(it));
        if (currentPlayerListener != null) {
            activeGameCache.getCurrentPlayerProperty().removeListener(currentPlayerListener);
        }
        activeGameCache.getPlayers().removeListener(playerAddedListener);
    }

    public static void clearCache() {
        backgroundCache.clear();
    }

}
