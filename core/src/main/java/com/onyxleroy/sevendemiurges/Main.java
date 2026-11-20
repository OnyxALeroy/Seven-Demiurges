package com.onyxleroy.sevendemiurges;

import com.badlogic.gdx.Game;
import com.onyxleroy.sevendemiurges.screen.FirstScreen;

/** {@link com.badlogic.gdx.ApplicationListener} implementation shared by all platforms. */
public class Main extends Game {
    @Override
    public void create() {
        setScreen(new FirstScreen());
    }
}
