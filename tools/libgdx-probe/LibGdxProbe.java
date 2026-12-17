import com.badlogic.gdx.ApplicationAdapter;
import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.Version;
import com.badlogic.gdx.backends.lwjgl3.Lwjgl3Application;
import com.badlogic.gdx.backends.lwjgl3.Lwjgl3ApplicationConfiguration;
import com.badlogic.gdx.graphics.Pixmap;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.graphics.g2d.TextureRegion;
import com.badlogic.gdx.utils.GdxNativesLoader;
import com.badlogic.gdx.utils.ScreenUtils;

public class LibGdxProbe extends ApplicationAdapter {
    private Texture atlas;
    private TextureRegion ground;
    private TextureRegion unit;
    private SpriteBatch batch;

    @Override public void create() {
        Pixmap pixels = new Pixmap(4, 2, Pixmap.Format.RGBA8888);
        try {
            pixels.setColor(0.13f, 0.39f, 0.32f, 1f);
            pixels.fillRectangle(0, 0, 2, 2);
            pixels.setColor(0.97f, 0.65f, 0.24f, 1f);
            pixels.fillRectangle(2, 0, 2, 2);
            atlas = new Texture(pixels);
        } finally {
            pixels.dispose();
        }
        ground = new TextureRegion(atlas, 0, 0, 2, 2);
        unit = new TextureRegion(atlas, 2, 0, 2, 2);
        batch = new SpriteBatch();
    }

    @Override public void render() {
        ScreenUtils.clear(0.055f, 0.07f, 0.095f, 1f);
        batch.begin();
        batch.draw(ground, 55, 60, 300, 180);
        batch.draw(unit, 160, 94, 40, 65);
        batch.draw(unit, 215, 124, 40, 65);
        batch.end();
        if (batch.renderCalls != 1) throw new IllegalStateException("Expected one atlas batch");
        System.out.println("OK: libGDX " + Version.VERSION + ", SpriteBatch: " + batch.renderCalls);
        Gdx.app.exit();
    }

    @Override public void dispose() {
        if (batch != null) batch.dispose();
        if (atlas != null) atlas.dispose();
    }

    public static void main(String[] args) {
        GdxNativesLoader.load();
        System.out.println("OK: libGDX " + Version.VERSION
                + ", LWJGL " + org.lwjgl.Version.getVersion() + ", gdx natives loaded");
        if (args.length > 0 && args[0].equals("--headless")) return;
        Lwjgl3ApplicationConfiguration config = new Lwjgl3ApplicationConfiguration();
        config.setTitle("Tesiliset | libGDX smoke test");
        config.setWindowedMode(420, 300);
        config.disableAudio(true);
        config.setInitialVisible(false);
        new Lwjgl3Application(new LibGdxProbe(), config);
    }
}
