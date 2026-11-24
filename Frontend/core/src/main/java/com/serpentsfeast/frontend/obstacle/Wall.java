package com.serpentsfeast.frontend.obstacle;

import com.serpentsfeast.frontend.model.Position;

// Rintangan batu/dinding statis permanen di arena yang memicu tabrakan fatal.
public class Wall extends Obstacle {

    public Wall(Position position) {
        super(position, true);
    }

    public Wall(int x, int y) {
        super(new Position(x, y), true);
    }

    @Override
    public void update(float deltaTime) {
        // Rintangan statis tidak berpindah posisi tiap frame
    }
}
