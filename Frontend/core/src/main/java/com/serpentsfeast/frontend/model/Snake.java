package com.serpentsfeast.frontend.model;


import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.List;

public class Snake {
    private final Deque<Position> body = new ArrayDeque<>();
    private final Deque<Direction> directionQueue = new ArrayDeque<>();
    private Direction direction = Direction.RIGHT;
    private boolean growNext = false;

    public Snake(Position start) {
        body.addLast(start);
        body.addLast(new Position(start.x() - 1, start.y()));
        body.addLast(new Position(start.x() - 2, start.y()));
    }

    public void setDirection(Direction d) {
        if (d == null) return;
        Direction reference = directionQueue.isEmpty() ? direction : directionQueue.peekLast();
        if (d != reference && d != reference.opposite() && directionQueue.size() < 2) {
            directionQueue.addLast(d);
        }
    }

    public Direction getDirection() {
        return direction;
    }

    public Direction getNextDirection() {
        return directionQueue.isEmpty() ? direction : directionQueue.peekFirst();
    }

    public void move() {
        if (!directionQueue.isEmpty()) {
            direction = directionQueue.pollFirst();
        }
        body.addFirst(getHead().move(direction));
        if (growNext) {
            growNext = false;
        } else {
            body.removeLast();
        }
    }

    // Fitur Power-Up Shrink diaktifkan
    public void shrink(int amount) {
        for (int i = 0; i < amount; i++) {
            if (body.size() > 2) { // Sisakan minimal kepala + 1 segmen tubuh
                body.removeLast();
            }
        }
    }

    public void grow() {
        growNext = true;
    }

    public Position getHead() {
        return body.peekFirst();
    }

    public Iterable<Position> getBody() {
        return body;
    }

    public List<Position> getBodyList() {
        return new ArrayList<>(body);
    }

    public boolean occupies(Position p) {
        return body.contains(p);
    }

    public boolean hitsItself() {
        Position head = getHead();
        int count = 0;
        for (Position p : body) {
            if (p.equals(head)) count++;
        }
        return count > 1;
    }
}
