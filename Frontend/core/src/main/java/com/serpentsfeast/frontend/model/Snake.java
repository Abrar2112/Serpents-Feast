package com.serpentsfeast.frontend.model;


import java.util.ArrayDeque;
import java.util.Deque;

public class Snake {
    private final Deque<Position> body = new ArrayDeque<>();
    private Direction direction = Direction.RIGHT;
    private boolean growNext = false;
    private Position lastRemovedTail = null;

    public Snake(Position start) {
        body.addLast(start);
        body.addLast(new Position(start.x() - 1, start.y()));
        body.addLast(new Position(start.x() - 2, start.y()));
    }

    public void setDirection(Direction d) {
        if (d != direction.opposite()) {
            direction = d;
        }
    }

    public void move() {
        body.addFirst(getHead().move(direction));
        if (growNext) {
            growNext = false;
            lastRemovedTail = null;
        } else {
            lastRemovedTail = body.removeLast();
        }
    }

    // Memantulkan kepala ular mundur 1 langkah ke posisi sebelum tabrakan
    public void bounceBack() {
        if (body.size() > 1) {
            body.removeFirst();
            if (lastRemovedTail != null) {
                body.addLast(lastRemovedTail);
                lastRemovedTail = null;
            }
        }
    }

    public Direction getDirection() {
        return direction;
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
