package com.serpentsfeast.frontend.model;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.List;

public class Snake {
    private static final int MAX_TAIL_HISTORY = 4;

    private final Deque<Position> body = new ArrayDeque<>();
    private final Deque<Position> tailHistory = new ArrayDeque<>();
    private final Deque<Direction> directionQueue = new ArrayDeque<>();
    private Direction direction = Direction.RIGHT;
    private boolean growNext = false;
    private boolean grewOnLastMove = false;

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
            grewOnLastMove = true;
        } else {
            grewOnLastMove = false;
            Position removedTail = body.removeLast();
            tailHistory.addFirst(removedTail);
            if (tailHistory.size() > MAX_TAIL_HISTORY) {
                tailHistory.removeLast();
            }
        }
    }

    // Membatalkan langkah terakhir yang menembus obstacle/dinding
    public void undoLastMove() {
        if (body.size() <= 1) return;

        body.removeFirst();
        if (grewOnLastMove) {
            grewOnLastMove = false;
            growNext = true;
        } else if (!tailHistory.isEmpty()) {
            body.addLast(tailHistory.removeFirst());
        }
    }

    // Memundurkan seluruh tubuh ular 1 kotak mengikuti jalur geraknya
    public void stepBack(int minX, int maxX, int minY, int maxY) {
        if (body.size() <= 1) return;

        Position nextTail = null;
        if (!tailHistory.isEmpty()) {
            Position candidate = tailHistory.peekFirst();
            if (isWithinBounds(candidate, minX, maxX, minY, maxY) && !body.contains(candidate)) {
                nextTail = tailHistory.removeFirst();
            }
        }

        // Fallback jika riwayat ekor kosong (misal baru mulai atau baru tumbuh)
        if (nextTail == null) {
            Position candidate = extrapolateTail();
            if (candidate != null && isWithinBounds(candidate, minX, maxX, minY, maxY) && !body.contains(candidate)) {
                nextTail = candidate;
            }
        }

        if (nextTail != null) {
            body.removeFirst();
            body.addLast(nextTail);
        }
    }

    private Position extrapolateTail() {
        if (body.size() < 2) return null;

        List<Position> segments = getBodyList();
        Position tail = segments.get(segments.size() - 1);
        Position beforeTail = segments.get(segments.size() - 2);
        int dx = tail.x() - beforeTail.x();
        int dy = tail.y() - beforeTail.y();
        return new Position(tail.x() + dx, tail.y() + dy);
    }

    private boolean isWithinBounds(Position p, int minX, int maxX, int minY, int maxY) {
        return p.x() >= minX && p.x() <= maxX && p.y() >= minY && p.y() <= maxY;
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
