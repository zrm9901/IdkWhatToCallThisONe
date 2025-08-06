package com.mygame;

import java.sql.ShardingKey;

import com.badlogic.gdx.ApplicationAdapter;
import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.GL20;
import com.badlogic.gdx.graphics.OrthographicCamera;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.graphics.glutils.ShapeRenderer;
import com.badlogic.gdx.graphics.glutils.ShapeRenderer.ShapeType;
import com.badlogic.gdx.utils.ScreenUtils;
import com.badlogic.gdx.utils.viewport.ExtendViewport;

/** {@link com.badlogic.gdx.ApplicationListener} implementation shared by all platforms. */
public class Main extends ApplicationAdapter {
    ExtendViewport view;
    OrthographicCamera camera;
    Units logic;
    ShapeRenderer rend;
    boolean running = true;
    double timer = 0;
    @Override
    public void create() {
        int width = Gdx.graphics.getWidth(), height = Gdx.graphics.getHeight();
        this.camera = new OrthographicCamera();
        this.view = new ExtendViewport(width, height,this.camera);
        this.rend = new ShapeRenderer();
        this.view.update(Gdx.graphics.getWidth(), Gdx.graphics.getHeight(), true);

        logic = new Units(width, height, 2, 5.0, 15, 2.5, 4.0, 3, 50, 1.0, 30.0, new Color[] {Color.BROWN, Color.YELLOW, Color.CYAN, Color.OLIVE});
    }

    @Override
    public void render() {
        camera.update();
        rend.setProjectionMatrix(camera.combined); 
        Color c = Color.WHITE;
        Gdx.gl.glClearColor(c.r, c.g, c.b, c.a);
        Gdx.gl.glClear(GL20.GL_COLOR_BUFFER_BIT);
        double dt = Gdx.graphics.getDeltaTime();
        if (running) {
            boolean test =logic.Move(dt);
            if (!test) running = false;
            logic.Refresh();
        }
        rend.begin(ShapeType.Filled);
        logic.Draw(rend);
        rend.end();
        // logic.master.Draw(rend);
    }

    @Override
    public void dispose() {
    }

    @Override
    public void resize(int width, int height) {
        this.view.update(width, height, true);
        camera.update();
    }
}
