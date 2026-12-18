package pl.AWTGameEngine.scenes;

import pl.AWTGameEngine.annotations.Command;
import pl.AWTGameEngine.components.net.base.NetComponent;
import pl.AWTGameEngine.components.base.ObjectComponent;
import pl.AWTGameEngine.engine.*;
import pl.AWTGameEngine.engine.deserializers.PrefabDeserializer;
import pl.AWTGameEngine.engine.enums.RenderEngine;
import pl.AWTGameEngine.engine.panels.PanelObject;
import pl.AWTGameEngine.engine.physics.PhysXManager;
import pl.AWTGameEngine.exceptions.DuplicateMaterialException;
import pl.AWTGameEngine.exceptions.PrefabAlreadyExistsException;
import pl.AWTGameEngine.exceptions.scenes.GameObjectAddToSceneException;
import pl.AWTGameEngine.objects.GameObject;
import pl.AWTGameEngine.objects.Prefab;
import pl.AWTGameEngine.objects.render.Material;
import pl.AWTGameEngine.objects.transform.Vector3;
import pl.AWTGameEngine.windows.BaseWindow;

import java.util.*;
import java.util.concurrent.ConcurrentHashMap;

public class Scene {

    private final String name;
    private final ConcurrentHashMap<String, GameObject> gameObjects = new ConcurrentHashMap<>();
    private final ConcurrentHashMap<String, Prefab> prefabs = new ConcurrentHashMap<>();
    private final ConcurrentHashMap<String, Material> materials = new ConcurrentHashMap<>();
    private final BaseWindow window;
    private final RenderEngine renderEngine;
    private PanelObject panel;
    private EventHandler sceneEventHandler;
    private String customStyles = "";
    private SceneOptions originalOptions;
    private final HashMap<String, RenderEngine> loadAfterLoad = new HashMap<>();

    public Scene(String name, BaseWindow window, RenderEngine renderEngine) {
        this.name = name;
        this.window = window;
        this.renderEngine = renderEngine;
        setSceneEventHandler(new EventHandler());
        addMaterial(Material.getDefaultMaterial());
    }

    @Command("name")
    public String getName() {
        return this.name;
    }

    public EventHandler getSceneEventHandler() {
        return this.sceneEventHandler;
    }

    public String getCustomStyles() {
        return this.customStyles;
    }

    public SceneOptions getOriginalOptions() {
        return this.originalOptions;
    }

    public void setSceneEventHandler(EventHandler sceneEventHandler) {
        this.sceneEventHandler = sceneEventHandler;
    }

    public void setCustomStyles(String styles) {
        this.customStyles = styles;
    }

    public void setOriginalOptions(SceneOptions options) {
        this.originalOptions = options;
    }

    public void setPanel(PanelObject panel) {
        this.panel = panel;
    }

    public void addPrefab(Prefab prefab) {
        if(prefabs.containsKey(prefab.getIdentifier())) {
            throw new PrefabAlreadyExistsException(prefab.getIdentifier());
        }
        this.prefabs.put(prefab.getIdentifier(), prefab);
    }

    public void addMaterial(Material material) {
        if(materials.containsKey(material.getName())) {
            throw new DuplicateMaterialException(material.getName());
        }
        Logger.info("Created material: " + material.getName());
        this.materials.put(material.getName(), material);
    }

    public Material getMaterial(String name) {
        return this.materials.getOrDefault(name, null);
    }

    public GameObject createGameObjectFromPrefab(String identifier, String prefabIdentifier, Vector3 position, Vector3 size) {
        return createGameObjectFromPrefab(identifier, getPrefab(prefabIdentifier), position, size);
    }

    public GameObject createGameObjectFromPrefab(String identifier, Prefab prefab, Vector3 position, Vector3 size) {
        GameObject object = createGameObject(identifier);
        object.setPosition(position);
        object.setSize(size);
        PrefabDeserializer.injectPrefab(prefab, object, true);
        return object;
    }

    @Command(value = "create", argumentNames = "id")
    public GameObject createGameObject(String identifier) {
        GameObject go = new GameObject(identifier, this);
        try {
            addGameObject(go);
        } catch(RuntimeException e) {
            return null;
        }
        return go;
    }

    public void addGameObject(GameObject object) {
        if(object.getIdentifier().contains("$")) {
            String errorMsg = "Cannot add object with identifier which contains $ sign - this sign is reserved.";
            Logger.error(errorMsg);
            throw new GameObjectAddToSceneException(errorMsg);
        }
        if(gameObjects.containsKey(object.getIdentifier())) {
            String errorMsg = "Cannot add object with identifier "
                    + object.getIdentifier() + ", object with this identifier already exists in this scene.";
            Logger.error(errorMsg);
            throw new GameObjectAddToSceneException(errorMsg);
        }
        if(!this.equals(object.getScene())) {
            String errorMsg = "Cannot add object with identifier"
                    + object.getIdentifier() + ", object's scene is not set to this scene.";
            Logger.error(errorMsg);
            throw new GameObjectAddToSceneException(errorMsg);
        }
        gameObjects.put(object.getIdentifier(), object);
    }

    public void removeGameObject(GameObject object) {
        if(object == null) {
            return;
        }
        if(object.isActive()) {
            for(ObjectComponent component : object.getComponents()) {
                object.removeComponent(component);
            }
        }
        gameObjects.remove(object.getIdentifier());
    }

    public Prefab getPrefab(String prefabIdentifier) {
        return this.prefabs.getOrDefault(prefabIdentifier, null);
    }

    public List<Prefab> getPrefabs() {
        return new ArrayList<>(this.prefabs.values());
    }

    @Command(value = "get", argumentNames = "id")
    public GameObject getGameObjectByName(String identifier) {
        return gameObjects.getOrDefault(identifier, null);
    }

    public List<GameObject> getGameObjects() {
        return new ArrayList<>(gameObjects.values());
    }

    public List<GameObject> getActiveGameObjects() {
        List<GameObject> objects = new ArrayList<>();
        List<GameObject> gameObjects = new ArrayList<>(getGameObjects());
        for(GameObject object : gameObjects) {
            if(object.isActive()) {
                objects.add(object);
            }
        }
        return objects;
    }

    public void removeAllObjects() {
        for(GameObject object : getGameObjects()) {
            removeGameObject(object);
        }
    }

    public void loadAfterLoad(String source, String renderEngine) {
        loadAfterLoad(source, RenderEngine.valueOf(renderEngine.toUpperCase()));
    }

    public void loadAfterLoad(String source, RenderEngine renderEngine) {
        loadAfterLoad.put(source, renderEngine);
    }

    public void triggerAfterLoad() {
        int c = loadAfterLoad.keySet().size();
        for(String path : loadAfterLoad.keySet()) {
            getWindow().getSceneLoader().loadSceneFile(path, loadAfterLoad.get(path), true);
        }
        if(c > 0) {
            getWindow().setCurrentScene(this);
        }
    }

    public HashMap<String, RenderEngine> getLoadAfterLoad() {
        return new HashMap<>(loadAfterLoad);
    }

    public PanelObject getPanel() {
        return this.panel;
    }

    public BaseWindow getWindow() {
        return this.window;
    }

    public RenderEngine getRenderEngine() {
        return this.renderEngine;
    }

    public void update() {
        for(ObjectComponent component : sceneEventHandler.getComponents("onPreUpdate")) {
            component.onPreUpdate();
        }
        for(ObjectComponent component : sceneEventHandler.getComponents("onUpdate")) {
            component.onUpdate();
        }
        for(ObjectComponent component : sceneEventHandler.getComponents("onAfterUpdate")) {
            component.onAfterUpdate();
        }
    }

    public void physicsUpdate() {
        for(ObjectComponent component : sceneEventHandler.getComponents("onPhysicsPreUpdate")) {
            component.onPhysicsPreUpdate();
        }

        PhysXManager.getInstance().simulateFrame(this, getWindow().getPhysicsLoop().getTargetFps());

        for(ObjectComponent component : sceneEventHandler.getComponents("onPhysicsUpdate")) {
            component.onPhysicsUpdate();
        }

        for(ObjectComponent component : sceneEventHandler.getComponents("onPhysicsAfterUpdate")) {
            component.onPhysicsAfterUpdate();
        }
    }

    public void netUpdate() {
        for(ObjectComponent component : sceneEventHandler.getComponents("onNetUpdate")) {
            ((NetComponent) component).onNetUpdate();
        }
    }

    public void guiUpdate() {
        for(ObjectComponent component : sceneEventHandler.getComponents("onGUIUpdate")) {
            component.onGUIUpdate();
        }
    }

    public void updateSecond() {
        for(ObjectComponent component : sceneEventHandler.getComponents("onEverySecond")) {
            component.onEverySecond();
        }
    }

    /**
     If you want to save RigidBody objects (linear + angular velocity) then you should do it in PhysicsLoop
     to ensure that the call won't be invoked during the simulation run.
     */
    public void saveState(String path, boolean build) {
        SceneStateSaver.saveState(path, this, build);
    }

}