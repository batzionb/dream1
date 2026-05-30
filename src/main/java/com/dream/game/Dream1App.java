package com.dream.game;

import com.jme3.app.SimpleApplication;
import com.jme3.font.BitmapFont;
import com.jme3.font.BitmapText;
import com.jme3.input.KeyInput;
import com.jme3.input.MouseInput;
import com.jme3.input.controls.ActionListener;
import com.jme3.input.controls.AnalogListener;
import com.jme3.input.controls.KeyTrigger;
import com.jme3.input.controls.MouseAxisTrigger;
import com.jme3.light.AmbientLight;
import com.jme3.light.DirectionalLight;
import com.jme3.math.ColorRGBA;
import com.jme3.math.Vector3f;
import com.jme3.renderer.Camera;
import com.jme3.scene.Node;
import com.jme3.system.AppSettings;
import com.jme3.texture.Texture2D;
import com.jme3.util.SkyFactory;

import java.io.IOException;
import java.util.List;

public class Dream1App extends SimpleApplication implements ActionListener, AnalogListener {
    private enum GameState { MENU, PLAYING, WON }

    private GameState state = GameState.MENU;
    private Player.CharacterId selectedCharacter = Player.CharacterId.LADYBUG;
    private List<Collider> colliders;
    private Player player;
    private SapotiManager sapotiManager;
    private FollowCamera followCamera = new FollowCamera();
    private BitmapText hudText;
    private BitmapText menuText;
    private boolean keyUp;
    private boolean keyDown;
    private boolean keyLeft;
    private boolean keyRight;
    private boolean keyJump;

    public static void main(String[] args) {
        Dream1App app = new Dream1App();
        AppSettings settings = new AppSettings(true);
        settings.setTitle("Dream — Paris Rooftops");
        settings.setWidth(1280);
        settings.setHeight(720);
        settings.setVSync(true);
        app.setSettings(settings);
        app.setShowSettings(false);
        app.start();
    }

    @Override
    public void simpleInitApp() {
        flyCam.setEnabled(false);
        viewPort.setBackgroundColor(new ColorRGBA(0.53f, 0.81f, 0.92f, 1f));

        try {
            applyParisBackground();
        } catch (IOException e) {
            throw new RuntimeException("Failed to load Paris background", e);
        }

        Node levelRoot = new Node("Level");
        rootNode.attachChild(levelRoot);
        colliders = LevelBuilder.build(levelRoot, assetManager);

        sapotiManager = new SapotiManager();
        try {
            sapotiManager.spawn(assetManager, rootNode, colliders);
        } catch (IOException e) {
            throw new RuntimeException("Failed to load Sapotis", e);
        }

        setupLighting();
        setupInput();
        setupUi();
        followCamera.applyMenuCamera(cam);
    }

    private void applyParisBackground() throws IOException {
        Texture2D tex = TextureUtil.loadSkyTexture(assetManager, "/Assets/textures/paris.jpg");
        rootNode.attachChild(SkyFactory.createSky(assetManager, tex, SkyFactory.EnvMapType.CubeMap));
    }

    private void setupLighting() {
        AmbientLight ambient = new AmbientLight();
        ambient.setColor(new ColorRGBA(0.69f, 0.78f, 0.86f, 1f));
        rootNode.addLight(ambient);

        DirectionalLight sun = new DirectionalLight();
        sun.setDirection(new Vector3f(-0.45f, -0.65f, -0.35f).normalizeLocal());
        sun.setColor(new ColorRGBA(1.1f, 1.1f, 1.1f, 1f));
        rootNode.addLight(sun);
    }

    private void setupInput() {
        inputManager.setCursorVisible(true);
        inputManager.addMapping("Up", new KeyTrigger(KeyInput.KEY_UP));
        inputManager.addMapping("Down", new KeyTrigger(KeyInput.KEY_DOWN));
        inputManager.addMapping("Left", new KeyTrigger(KeyInput.KEY_LEFT));
        inputManager.addMapping("Right", new KeyTrigger(KeyInput.KEY_RIGHT));
        inputManager.addMapping("Jump", new KeyTrigger(KeyInput.KEY_SPACE));
        inputManager.addMapping("SelectLadybug", new KeyTrigger(KeyInput.KEY_1));
        inputManager.addMapping("SelectRena", new KeyTrigger(KeyInput.KEY_2));
        inputManager.addMapping("Start", new KeyTrigger(KeyInput.KEY_RETURN));
        inputManager.addMapping("MouseX", new MouseAxisTrigger(MouseInput.AXIS_X, false));
        inputManager.addMapping("MouseY", new MouseAxisTrigger(MouseInput.AXIS_Y, false));
        inputManager.addListener(this, "Up", "Down", "Left", "Right", "Jump",
                "SelectLadybug", "SelectRena", "Start");
        inputManager.addListener(this, "MouseX", "MouseY");
    }

    private void setupUi() {
        BitmapFont font = assetManager.loadFont("Interface/Fonts/Default.fnt");
        menuText = new BitmapText(font);
        menuText.setSize(font.getCharSet().getRenderedSize() * 1.4f);
        menuText.setText(buildMenuText());
        menuText.setLocalTranslation(40, cam.getHeight() - 40, 0);
        guiNode.attachChild(menuText);

        hudText = new BitmapText(font);
        hudText.setSize(font.getCharSet().getRenderedSize());
        hudText.setLocalTranslation(20, cam.getHeight() - 20, 0);
        hudText.setText("");
        hudText.setCullHint(com.jme3.scene.Spatial.CullHint.Always);
        guiNode.attachChild(hudText);
    }

    private String buildMenuText() {
        String lady = selectedCharacter == Player.CharacterId.LADYBUG ? "[*]" : "[ ]";
        String rena = selectedCharacter == Player.CharacterId.RENAROUGE ? "[*]" : "[ ]";
        return """
                DREAM — Paris Rooftops

                Choose your hero:
                  1 — Ladybug %s
                  2 — Rena Rouge %s

                Enter — Start
                (Arrow keys move, Space jump, mouse look while playing)
                """.formatted(lady, rena);
    }

    @Override
    public void onAction(String name, boolean isPressed, float tpf) {
        switch (name) {
            case "Up" -> keyUp = isPressed;
            case "Down" -> keyDown = isPressed;
            case "Left" -> keyLeft = isPressed;
            case "Right" -> keyRight = isPressed;
            case "Jump" -> keyJump = isPressed;
            default -> { }
        }

        if (!isPressed) return;

        if (state == GameState.MENU) {
            switch (name) {
                case "SelectLadybug" -> selectedCharacter = Player.CharacterId.LADYBUG;
                case "SelectRena" -> selectedCharacter = Player.CharacterId.RENAROUGE;
                case "Start" -> startGame();
            }
            if ("SelectLadybug".equals(name) || "SelectRena".equals(name)) {
                menuText.setText(buildMenuText());
            }
            return;
        }

        if (state == GameState.WON && "Start".equals(name)) {
            startGame();
        }
    }

    private void startGame() {
        if (player != null) {
            rootNode.detachChild(player.mesh);
        }
        sapotiManager.reset();
        try {
            player = new Player(assetManager, rootNode, new Vector3f(0, 0.8f, 0), selectedCharacter);
        } catch (IOException e) {
            throw new RuntimeException("Failed to create player", e);
        }
        state = GameState.PLAYING;
        menuText.setCullHint(com.jme3.scene.Spatial.CullHint.Always);
        hudText.setCullHint(com.jme3.scene.Spatial.CullHint.Inherit);
        inputManager.setCursorVisible(false);
    }

    @Override
    public void onAnalog(String name, float value, float tpf) {
        if (state != GameState.PLAYING) return;
        if ("MouseX".equals(name)) {
            followCamera.yaw -= value * 2.2f;
        } else if ("MouseY".equals(name)) {
            followCamera.pitch -= value * 2.2f;
            followCamera.clampPitch();
        }
    }

    @Override
    public void simpleUpdate(float tpf) {
        float dt = Math.min(tpf, 0.083f);

        if (state == GameState.MENU) {
            followCamera.applyMenuCamera(cam);
            return;
        }

        if (player == null) return;

        if (state == GameState.PLAYING) {
            player.update(dt, keyUp, keyDown, keyLeft, keyRight, keyJump, colliders, followCamera.yaw, cam);
            sapotiManager.update(dt, player, cam, colliders);
            hudText.setText("Sapotis left: " + sapotiManager.livingCount());

            if (player.isOnGoal(colliders)) {
                state = GameState.WON;
                hudText.setText("You reached the goal! Press Enter to play again.");
                inputManager.setCursorVisible(true);
            }
        }

        followCamera.update(cam, player.position);
    }

    @Override
    public void reshape(int w, int h) {
        super.reshape(w, h);
        if (menuText != null) {
            menuText.setLocalTranslation(40, h - 40, 0);
        }
        if (hudText != null) {
            hudText.setLocalTranslation(20, h - 20, 0);
        }
    }
}
