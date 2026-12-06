package com.serpentsfeast.frontend.ui;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.Input;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.Cursor;
import com.badlogic.gdx.graphics.GL20;
import com.badlogic.gdx.graphics.OrthographicCamera;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.graphics.g2d.BitmapFont;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.graphics.glutils.ShapeRenderer;
import com.badlogic.gdx.math.Rectangle;
import com.badlogic.gdx.math.Vector2;
import com.badlogic.gdx.utils.viewport.Viewport;
import com.serpentsfeast.frontend.systems.AssetManager;

public class CoverScreen {
    private static final float VIRTUAL_WIDTH = 640f;
    private static final float VIRTUAL_HEIGHT = 512f;

    private final Viewport viewport;
    private final Runnable onContinue;
    private final ShapeRenderer shape = new ShapeRenderer();
    private final Vector2 mousePos = new Vector2();
    private final Rectangle continueBtn = new Rectangle((VIRTUAL_WIDTH - 260f) * 0.5f, 22f, 260f, 42f);

    private float animTime = 0f;
    private boolean lastHandCursor = false;

    public CoverScreen(Viewport viewport, Runnable onContinue) {
        this.viewport = viewport;
        this.onContinue = onContinue;
    }

    public void render(float delta, OrthographicCamera camera, SpriteBatch batch, BitmapFont font) {
        animTime += delta;

        mousePos.set(Gdx.input.getX(), Gdx.input.getY());
        viewport.unproject(mousePos);
        boolean hoverContinue = continueBtn.contains(mousePos.x, mousePos.y);
        setHandCursor(hoverContinue);

        if ((Gdx.input.justTouched() && hoverContinue)
            || Gdx.input.isKeyJustPressed(Input.Keys.ENTER)
            || Gdx.input.isKeyJustPressed(Input.Keys.SPACE)) {
            setHandCursor(false);
            onContinue.run();
            return;
        }

        // Warna hijau tua khas tema layar agar ruang luar (letterbox) di kiri-kanan berwarna hijau
        Gdx.gl.glClearColor(0.05f, 0.16f, 0.11f, 1f);
        Gdx.gl.glClear(GL20.GL_COLOR_BUFFER_BIT);

        // 1. Gambar latar ambient hijau di dasar layar
        Gdx.gl.glEnable(GL20.GL_BLEND);
        Gdx.gl.glBlendFunc(GL20.GL_SRC_ALPHA, GL20.GL_ONE_MINUS_SRC_ALPHA);
        shape.setProjectionMatrix(camera.combined);
        shape.begin(ShapeRenderer.ShapeType.Filled);
        UiStyle.drawAmbientBackdrop(shape, VIRTUAL_WIDTH, VIRTUAL_HEIGHT, animTime);
        shape.end();
        Gdx.gl.glDisable(GL20.GL_BLEND);

        // 2. Gambar texture cover penuh memenuhi area layar virtual (0, 0 sampai 640 x 512) tanpa bingkai
        batch.setProjectionMatrix(camera.combined);
        batch.begin();
        Texture coverTexture = AssetManager.getInstance().getTexture("cover");
        if (coverTexture != null) {
            batch.setColor(Color.WHITE);
            batch.draw(coverTexture, 0f, 0f, VIRTUAL_WIDTH, VIRTUAL_HEIGHT);
        } else {
            UiStyle.drawTitle(batch, font, "SERPENT'S FEAST", 0f, VIRTUAL_HEIGHT * 0.5f, VIRTUAL_WIDTH, 0.48f, UiStyle.TEXT_GOLD);
        }
        batch.end();

        //Gambar tombol MULAI di atas cover bagian bawah
        Gdx.gl.glEnable(GL20.GL_BLEND);
        Gdx.gl.glBlendFunc(GL20.GL_SRC_ALPHA, GL20.GL_ONE_MINUS_SRC_ALPHA);
        shape.begin(ShapeRenderer.ShapeType.Filled);
        UiStyle.drawButton(shape, continueBtn, 0.78f, 0.24f, 0.16f, hoverContinue, true);
        shape.end();
        Gdx.gl.glDisable(GL20.GL_BLEND);

        //Gambar teks label tombol MULAI
        batch.begin();
        UiStyle.drawButtonLabel(batch, font, "MULAI", continueBtn, 0.25f, hoverContinue, true);
        font.getData().setScale(UiStyle.DEFAULT_FONT_SCALE);
        font.setColor(Color.WHITE);
        batch.end();
    }

    private void setHandCursor(boolean hand) {
        if (hand == lastHandCursor) return;
        lastHandCursor = hand;
        try {
            Gdx.graphics.setSystemCursor(hand ? Cursor.SystemCursor.Hand : Cursor.SystemCursor.Arrow);
        } catch (Exception ignored) {}
    }

    public void dispose() {
        shape.dispose();
    }
}
