package de.uniks.stp25.settletp.util;

import de.uniks.stp25.settletp.App;
import de.uniks.stp25.settletp.model.network.Event;
import io.reactivex.rxjava3.core.Observable;
import io.reactivex.rxjava3.disposables.Disposable;
import java.util.Comparator;
import java.util.function.Consumer;
import java.util.function.Function;
import javafx.animation.FadeTransition;
import javafx.application.Platform;
import javafx.collections.ObservableList;
import javafx.collections.transformation.SortedList;
import javafx.geometry.Orientation;
import javafx.scene.Node;
import javafx.scene.Scene;
import javafx.scene.control.Hyperlink;
import javafx.scene.control.Label;
import javafx.scene.control.ListCell;
import javafx.scene.control.ListView;
import javafx.scene.control.ScrollBar;
import javafx.scene.control.Tooltip;
import javafx.scene.image.Image;
import java.util.concurrent.ConcurrentHashMap;
import javafx.scene.image.PixelReader;
import javafx.scene.image.PixelWriter;
import javafx.scene.image.WritableImage;
import javafx.scene.input.KeyCombination;
import javafx.scene.paint.Color;
import javafx.stage.PopupWindow;
import javafx.stage.Stage;
import javafx.stage.Window;
import javafx.util.Duration;
import org.fulib.fx.FulibFxApp;

public class ControllerUtil {

    private static final String KEY_FULLSCREEN = "fullscreen";

    public static void setLockedFullscreen(Boolean isFullscreenLocked, Stage stage,
        PersistenceManager persistenceManager) {
        if (isFullscreenLocked) {
            stage.setFullScreenExitKeyCombination(KeyCombination.NO_MATCH);
            stage.setFullScreenExitHint("");
        } else {
            stage.setFullScreenExitKeyCombination(KeyCombination.valueOf("ESCAPE"));
            stage.setFullScreenExitHint("Press ESC to exit full screen");
        }
        persistenceManager.put(KEY_FULLSCREEN, isFullscreenLocked);
        stage.setFullScreen(isFullscreenLocked);
    }

    public static boolean isFullscreenLocked(Stage stage, PersistenceManager persistenceManager) {
        // Handle null persistenceManager (e.g., in test environments)
        if (persistenceManager == null) {
            return stage.isFullScreen();
        }

        Boolean savedFullscreen = persistenceManager.get(KEY_FULLSCREEN, boolean.class);
        if (savedFullscreen != null
            && savedFullscreen != stage.isFullScreen()) { // sync program and save
            setLockedFullscreen(savedFullscreen, stage, persistenceManager);
        }
        return stage.isFullScreen();
    }

    /**
     * @param event    Event to subscribe changes
     * @param onEvent  What to do for all events (e.g. log message)
     * @param onAdd    What to do, if a create Event is sent
     * @param onUpdate What to do, if an update Event is sent
     * @param onRemove What to do, if a remove Event is sent
     * @param onError  What to do, if an error occurs
     * @param <T>      EventType (e.g. User, Game)
     * @return Disposable to dispose
     */
    public static <T> Disposable subscribeEvent(Observable<Event<T>> event,
        Consumer<Event<T>> onEvent, Consumer<Event<T>> onAdd, Consumer<Event<T>> onUpdate,
        Consumer<Event<T>> onRemove, Consumer<Throwable> onError) {
        return event.observeOn(FulibFxApp.FX_SCHEDULER).subscribe(evt -> {
                if (evt != null && evt.data() != null) {
                    onEvent.accept(evt);
                    if (evt.event().contains("created")) {
                        onAdd.accept(evt);
                    } else if (evt.event().contains("updated")) {
                        onUpdate.accept(evt);
                    } else if (evt.event().contains("deleted")) {
                        onRemove.accept(evt);
                    }
                }
            }, onError::accept
        );
    }

    /**
     * @param event    Event to subscribe changes
     * @param onAdd    What to do, if a create Event is sent
     * @param onUpdate What to do, if an update Event is sent
     * @param onRemove What to do, if a remove Event is sent
     * @param onError  What to do, if an error occurs
     * @param <T>      EventType (e.g. User, Game)
     * @return Disposable to dispose
     */
    public static <T> Disposable subscribeEvent(Observable<Event<T>> event,
        Consumer<Event<T>> onAdd, Consumer<Event<T>> onUpdate, Consumer<Event<T>> onRemove,
        Consumer<Throwable> onError) {
        return subscribeEvent(event, evt -> {
        }, onAdd, onUpdate, onRemove, onError);
    }

    /**
     * Configures a Listview to display and update the Contents of the passed list
     *
     * @param app        App that destroys the node
     * @param listView   ListView to add the Children to
     * @param list       List of Data that is required for the Components
     * @param createNode Function how to create the Node
     * @param comparator How the List should be sorted
     */
    public static <Data> void configureListView(
        App app, ListView<Data> listView, ObservableList<Data> list,
        Function<Data, Node> createNode, Comparator<Data> comparator
    ) {
        configureListView(app, listView, list, createNode, comparator, false);
    }

    /**
     * This time without ListView
     *
     * @param app        App that destroys the node
     * @param listView   ListView to add the Children to
     * @param list       List of Data that is required for the Components
     * @param createNode Function how to create the Node
     */
    public static <Data> void configureListView(
        App app, ListView<Data> listView, ObservableList<Data> list,
        Function<Data, Node> createNode
    ) {
        configureListView(app, listView, list, createNode, true);
    }

    /**
     * Configures a Listview to display and update the Contents of the passed list
     *
     * @param app            App that destroys the node
     * @param listView       ListView to add the Children to
     * @param list           List of Data that is required for the Components
     * @param createNode     Function how to create the Node
     * @param comparator     How the List should be sorted
     * @param scrollToBottom Whether the list should scroll to the bottom on initialization
     */
    public static <Data> void configureListView(
        App app,
        ListView<Data> listView,
        ObservableList<Data> list,
        Function<Data, Node> createNode,
        Comparator<Data> comparator,
        boolean scrollToBottom
    ) {
        listView.setCellFactory(param -> new ListCell<>() {
            private Node graphicNode;
            private Data data;
            private boolean shouldScrollToBottom = scrollToBottom;

            @Override
            protected void updateItem(Data data, boolean empty) {
                super.updateItem(data, empty);

                if (empty || data == null) {
                    if (graphicNode != null) {
                        app.destroy(graphicNode);
                    }
                    graphicNode = null;
                    this.data = null;
                    setGraphic(null);
                } else {
                    if (this.data != data) {
                        if (graphicNode != null) {
                            app.destroy(graphicNode);
                        }
                        this.data = data;
                        graphicNode = createNode.apply(data);
                    }
                    setGraphic(graphicNode);
                }
                setPrefWidth(listView.getWidth() - 60); // Subtracting padding
                setMaxWidth(listView.getWidth() - 60);
                setStyle("-fx-background-color: transparent;");
            }

            @Override
            protected void layoutChildren() {
                super.layoutChildren();

                // If this is the last item, scroll to it after it's been laid out
                if (shouldScrollToBottom && getIndex() == getListView().getItems().size() - 1) {
                    shouldScrollToBottom = false;
                    Platform.runLater(() -> getListView().scrollTo(getIndex()));
                }
            }
        });

        SortedList<Data> sortedList = new SortedList<>(list, comparator);

        listView.setItems(sortedList);
    }

    /**
     * Configures a Listview to display and update the Contents of the passed list
     *
     * @param app            App that destroys the node
     * @param listView       ListView to add the Children to
     * @param list           List of Data that is required for the Components
     * @param createNode     Function how to create the Node
     * @param scrollToBottom Whether the list should scroll to the bottom on initialization
     */
    public static <Data> void configureListView(
        App app,
        ListView<Data> listView,
        ObservableList<Data> list,
        Function<Data, Node> createNode,
        boolean scrollToBottom
    ) {
        listView.setCellFactory(param -> new ListCell<>() {
            private Node graphicNode;
            private Data data;
            private boolean shouldScrollToBottom = scrollToBottom;

            @Override
            protected void updateItem(Data data, boolean empty) {
                super.updateItem(data, empty);

                if (empty || data == null) {
                    if (graphicNode != null) {
                        app.destroy(graphicNode);
                    }
                    graphicNode = null;
                    this.data = null;
                    setGraphic(null);
                } else {
                    if (this.data != data) {
                        if (graphicNode != null) {
                            app.destroy(graphicNode);
                        }
                        this.data = data;
                        graphicNode = createNode.apply(data);
                    }
                    setGraphic(graphicNode);
                }
                setPrefWidth(listView.getWidth() - 60); // Subtracting padding
                setMaxWidth(listView.getWidth() - 60);
                setStyle("-fx-background-color: transparent;");
            }

            @Override
            protected void layoutChildren() {
                super.layoutChildren();

                // If this is the last item, scroll to it after it's been laid out
                if (shouldScrollToBottom && getIndex() == getListView().getItems().size() - 1) {
                    shouldScrollToBottom = false;
                    Platform.runLater(() -> getListView().scrollTo(getIndex()));
                }
            }
        });

        SortedList<Data> sortedList = new SortedList<>(list);

        listView.setItems(sortedList);
    }

    public static void scrollToBottom(ListView<?> listView) {
        Platform.runLater(() -> {
            listView.applyCss();
            listView.layout();

            // Delay again to allow final layout to settle
            Platform.runLater(() -> {
                listView.layout(); // Ensure cell heights are now final

                for (Node node : listView.lookupAll(".scroll-bar")) {
                    if (node instanceof ScrollBar sb
                        && sb.getOrientation() == Orientation.VERTICAL) {
                        sb.setValue(sb.getMax());
                    }
                }
            });
        });
    }

    /**
     * Returns a tinted variant of the supplied image. The calculation is expensive because all
     * pixels have to be processed individually. To avoid repeating the same work over and over –
     * e.g. every time the mouse hovers a vertex hit-box – the results are cached in memory. The
     * cache is keyed by the *identity* of the source {@link Image} instance and the requested
     * {@link Color}.  This is safe because the base textures are loaded once via
     * {@code FigureTextures.forType(…)} and then shared by all components.  If additional unique
     * {@code Image} instances are used elsewhere they will simply create their own cache entries.
     * <p>
     * The cache keeps strong references to the tinted results because they are lightweight (PNG
     * with transparency, ~5–10 KB).  If memory ever becomes a concern this can easily be changed to
     * {@link java.lang.ref.SoftReference}s without touching the public API.
     */
    // Use WeakHashMap so that entries are automatically removed once the original un-tinted
    // Image instance is no longer referenced anywhere in the application. This prevents the
    // cache from retaining dozens of identical images that were loaded multiple times via FXML
    // (each load creates a new Image instance with the same URL).
    // Default cache keyed by Image identity (weak) – keeps behaviour for callers that don't send
    // an explicit cache key.
    private static final java.util.Map<Image, java.util.Map<Color, Image>> TINT_CACHE =
        java.util.Collections.synchronizedMap(new java.util.WeakHashMap<>());

    // Additional cache that can be addressed via a stable, external key – e.g. the playerId. This
    // avoids creating duplicate tinted images when the same base texture is loaded multiple times
    // via independent Image instances.
    private static final java.util.Map<String, java.util.Map<Color, Image>> TINT_CACHE_BY_KEY =
        new ConcurrentHashMap<>();

    public static Image tintImage(Image src, Color tint) {
        if (src == null || tint == null) {
            return src;
        }

        // Fast path: check if we have already created the tinted version
        java.util.Map<Color, Image> inner = TINT_CACHE.computeIfAbsent(src,
            k -> new java.util.concurrent.ConcurrentHashMap<>());
        Image cached = inner.get(tint);
        if (cached != null) {
            return cached;
        }

        int width = (int) src.getWidth();
        int height = (int) src.getHeight();

        // The JavaFX Image API loads image data lazily.  When an Image is constructed from a
        // string that does not resolve to a valid file / URL (as happens in the unit tests where
        // a tiny data-URL is supplied), width and height may still be reported as 0 at this
        // point.  Creating a WritableImage with zero dimensions results in an
        // IllegalArgumentException.  In this situation we simply return the original source image
        // unmodified – tinting a 0×0 image would have no visible effect anyway.  The caller will
        // still receive a non-null Image instance and can continue without error.
        if (width <= 0 || height <= 0) {
            return src;
        }

        WritableImage dest = new WritableImage(width, height);
        PixelReader reader = src.getPixelReader();
        PixelWriter writer = dest.getPixelWriter();

        double rTint = tint.getRed();
        double gTint = tint.getGreen();
        double bTint = tint.getBlue();

        for (int y = 0; y < height; y++) {
            for (int x = 0; x < width; x++) {
                Color c = reader.getColor(x, y);
                Color newC = new Color(
                    c.getRed() * rTint,
                    c.getGreen() * gTint,
                    c.getBlue() * bTint,
                    c.getOpacity());
                writer.setColor(x, y, newC);
            }
        }

        // Store in cache for subsequent calls
        inner.put(tint, dest);
        return dest;
    }

    /**
     * Variant of {@link #tintImage(Image, Color)} that uses an explicit, stable cache key (e.g.
     * a player id).  This prevents duplicate tinted images when the same base texture is loaded
     * multiple times through separate Image instances.
     */
    public static Image tintImage(Image src, Color tint, String cacheKey) {
        if (src == null || tint == null) {
            return src;
        }

        if (cacheKey == null) {
            // Fallback to identity based cache to avoid NPE and keep old behaviour.
            return tintImage(src, tint);
        }

        java.util.Map<Color, Image> inner = TINT_CACHE_BY_KEY.computeIfAbsent(cacheKey,
            k -> new ConcurrentHashMap<>());
        Image cached = inner.get(tint);
        if (cached != null) {
            return cached;
        }

        // No cached version – create a new tinted variant and store it.
        Image tinted = tintImage(src, tint); // Uses the existing implementation for actual work.
        inner.put(tint, tinted);
        return tinted;
    }

    public static void fadeInTooltip(Tooltip tooltip) {
        if (tooltip.getScene() != null && tooltip.getScene().getRoot() != null) {
            tooltip.getScene().getRoot().setOpacity(0);
            FadeTransition fadeIn = new FadeTransition(Duration.millis(250),
                tooltip.getScene().getRoot());
            fadeIn.setFromValue(0);
            fadeIn.setToValue(1);
            fadeIn.play();
        }
    }

    public static void fadeOutTooltip(Tooltip tooltip, Runnable onFinished) {
        if (tooltip.getScene() != null && tooltip.getScene().getRoot() != null) {
            FadeTransition fadeOut = new FadeTransition(Duration.millis(250),
                tooltip.getScene().getRoot());
            fadeOut.setFromValue(1);
            fadeOut.setToValue(0);
            fadeOut.setOnFinished(e -> {
                if (onFinished != null) {
                    onFinished.run();
                }
            });
            fadeOut.play();
        } else {
            if (onFinished != null) {
                onFinished.run();
            }
        }
    }

    /**
     * Updates a resource count label's text and inline color based on the given count.
     */
    public static void updateResourceCountLabel(Label label, int count) {
        // show absolute value
        label.setText(String.valueOf(Math.abs(count)));
        // choose inline color
        String color;
        if (count > 0) {
            color = "rgba(0, 255, 30, 1)"; // green
        } else if (count < 0) {
            color = "rgba(202, 16, 16, 1)"; // red
        } else {
            color = "white";
        }
        // apply inline style
        label.setStyle("-fx-text-fill: " + color + " !important;");
    }

    public static void dimmer(Node node) {
        node.setStyle("-fx-background-color: rgba(0, 0, 0, 0.6);");
    }

    /**
     * removes the custom color option from the java fx color picker
     */
    public static void hideColorPickerCustomLink() {
        for (Window win : Window.getWindows()) {
            if (!(win instanceof PopupWindow popup)) {
                continue;
            }
            Scene scene = popup.getScene();
            if (scene == null || scene.getRoot() == null) {
                continue;
            }
            if (scene.getRoot().lookup(".color-palette") == null) {
                continue;
            }
            for (Node n : scene.getRoot().lookupAll(".hyperlink")) {
                if (n instanceof Hyperlink hl) {
                    hl.setOpacity(0);
                    hl.setFocusTraversable(false);
                    hl.setOnAction(javafx.event.Event::consume);
                }
            }
        }
    }
}
