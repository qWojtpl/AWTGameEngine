package pl.AWTGameEngine.engine.panels;

import javafx.embed.swing.JFXPanel;
import javafx.scene.web.WebView;
import pl.AWTGameEngine.Dependencies;
import pl.AWTGameEngine.components.base.ObjectComponent;
import pl.AWTGameEngine.engine.Logger;
import pl.AWTGameEngine.engine.physics.PhysXManager;
import pl.AWTGameEngine.engine.graphics.WebGraphicsManager;
import pl.AWTGameEngine.engine.helpers.FXHelper;
import pl.AWTGameEngine.objects.render.Camera;
import pl.AWTGameEngine.scenes.Scene;
import pl.AWTGameEngine.windows.BaseWindow;
import pl.AWTGameEngine.windows.HeadlessWindow;
import pl.AWTGameEngine.windows.Window;

import java.awt.*;

public class WebPanel extends JFXPanel implements PanelObject {

    private final Scene scene;
    private final BaseWindow window;
    private WebView webView;
    private final Camera camera;
    private WebGraphicsManager graphicsManager;

    public WebPanel(Scene scene) {
        this.scene = scene;
        this.window = scene.getWindow();
        setLayout(null);
        setBackground(Color.BLACK);

        this.camera = new Camera(this);

        PhysXManager.getInstance().createPhysXScene(scene);

        if(!(window instanceof HeadlessWindow) && (scene.equals(window.getCurrentScene()) || window.getCurrentScene() == null)) {
            ((Window) window).add(this);
        }

    }

    @Override
    public void onSceneLoad() {
        if(window instanceof HeadlessWindow) {
            return;
        }

        FXHelper.synchronizedCall(() -> {
            this.webView = new WebView();
            // transparent
            javafx.scene.Scene fxScene = new javafx.scene.Scene(webView, new javafx.scene.paint.Color(0, 0, 0, 0));
            webView.setStyle("-fx-background-color: transparent;");
            webView.getEngine().setUserStyleSheetLocation("data:,body{background:transparent !important;}");
            com.sun.webkit.WebPage webPage = com.sun.javafx.webkit.Accessor.getPageFor(webView.getEngine());
            webPage.setBackgroundColor((new javafx.scene.paint.Color(0, 0, 0, 0)).hashCode());
            //

            setFocusable(true);
//            webView.setFocusTraversable(false);

            webView.getScene().addEventFilter(javafx.scene.input.KeyEvent.KEY_PRESSED, (event) -> {
                getWindow().getKeyListener().asKeyPress(event.getCode().getCode());
                getWindow().getKeyListener().asKeyType(event.getCode().getCode());
            });
            webView.getScene().addEventFilter(javafx.scene.input.KeyEvent.KEY_TYPED, (event) -> {
                getWindow().getKeyListener().asKeyType(event.getCharacter().charAt(0));
            });
            webView.getScene().addEventFilter(javafx.scene.input.KeyEvent.KEY_RELEASED, (event) -> {
                getWindow().getKeyListener().asKeyRelease(event.getCode().getCode());
            });


            setScene(fxScene);

            loadWebView();

            return null;
        });
    }

    private void loadWebView() {
        Logger.info("Loading WebView file...");
        StringBuilder htmlString = new StringBuilder();
        for(String line : Dependencies.getResourceManager().getResource(Dependencies.getAppProperties().getProperty("webViewPath") + "webview.html")) {
            if(line.contains("@{CUSTOM-USER-STYLES}")) {
                htmlString.append(scene.getCustomStyles());
                continue;
            }
            htmlString.append(line);
        }
        Logger.info("WebView file loaded.");
        webView.getEngine().setJavaScriptEnabled(true);
        webView.contextMenuEnabledProperty().setValue(false);
        webView.getEngine().loadContent(htmlString.toString());
        graphicsManager = new WebGraphicsManager(webView);
        Logger.info("WebView loaded.");
        for(ObjectComponent component : getParentScene().getSceneEventHandler().getComponents("onWebViewInitialization")) {
            component.onWebViewInitialization();
        }
    }

    @Override
    public void updateRender() {
        if(window.getCurrentScene() == null) {
            return;
        }
        if(graphicsManager == null) {
            return;
        }
        for(ObjectComponent component : scene.getSceneEventHandler().getComponents("onWebRenderRequest#WebGraphicsManager")) {
            component.onWebRenderRequest(graphicsManager);
        }
    }

    @Override
    public void unload() {
        PhysXManager.getInstance().removePhysXScene(scene);
        if(!(window instanceof HeadlessWindow)) {
            ((Window) window).remove(this);
        }
    }

    @Override
    public Scene getParentScene() {
        return this.scene;
    }

    public BaseWindow getWindow() {
        return this.window;
    }

    public WebView getWebView() {
        return this.webView;
    }

    public Camera getCamera() {
        return this.camera;
    }

    public WebGraphicsManager getGraphicsManager() {
        return this.graphicsManager;
    }

    @Override
    public void printToGraphics(Graphics2D g) {
        super.print(g);
    }

}
