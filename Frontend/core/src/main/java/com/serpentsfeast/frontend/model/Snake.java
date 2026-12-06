package com.serpentsfeast.frontend.model;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.List;

public class Snake {
    public enum TurnResult {
        IGNORED,
        REDIRECTED,
        QUEUED
    }

    private static final int MAX_TAIL_HISTORY = 4;

    private final Deque<Position> body = new ArrayDeque<>();
    private final Deque<Position> tailHistory = new ArrayDeque<>();
    private final Deque<Direction> directionQueue = new ArrayDeque<>();
    // lastMovedDirection: arah langkah terakhir yang sudah selesai (penentu leher agar tidak balik 180 derajat)
    private Direction lastMovedDirection = Direction.RIGHT;
    // activeDirection: arah luncuran aktif dari posisi kepala saat ini menuju petak berikutnya
    private Direction activeDirection = Direction.RIGHT;
    private boolean growNext = false;
    private boolean grewOnLastMove = false;

    public Snake(Position start) {
        body.addLast(start);
        body.addLast(new Position(start.x() - 1, start.y()));
        body.addLast(new Position(start.x() - 2, start.y()));
    }

    public boolean setDirection(Direction d) {
        return requestDirection(d, false) != TurnResult.IGNORED;
    }

    /**
     * Memproses input arah pemain secara responsif:
     * - Jika canRedirectCurrentStep=true (awal petak) & arah valid terhadap leher,
     *   langsung mengubah activeDirection secara instan (0 ms delay) tanpa menunggu 1 petak berikutnya.
     * - Jika sudah melewati batas belok awal atau pemain melakukan kombo 2 tombol cepat,
     *   memasukkan/mengoreksi arah pada directionQueue.
     */
    public TurnResult requestDirection(Direction d, boolean canRedirectCurrentStep) {
        if (d == null) return TurnResult.IGNORED;

        // 1. Belok instan di petak saat ini (sebelum ular benar-benar meninggalkan petak asal)
        if (canRedirectCurrentStep && directionQueue.isEmpty()) {
            if (d != activeDirection && d != lastMovedDirection.opposite()) {
                activeDirection = d;
                return TurnResult.REDIRECTED;
            }
            if (d == activeDirection) {
                return TurnResult.IGNORED;
            }
            // Jika d == lastMovedDirection.opposite(), mungkin pemain sedang kombo U-turn setelah
            // activeDirection baru saja berbelok (misal KANAN -> ATAS -> KIRI), jadi lanjut ke antrean!
        }

        // 2. Antrean belokan untuk petak berikutnya (maksimal 2 langkah, mendukung koreksi cepat)
        if (directionQueue.isEmpty()) {
            if (d != activeDirection && d != activeDirection.opposite()) {
                directionQueue.addLast(d);
                return TurnResult.QUEUED;
            }
            return TurnResult.IGNORED;
        }

        if (directionQueue.size() == 1) {
            Direction first = directionQueue.peekFirst();
            if (d == first) {
                return TurnResult.IGNORED;
            }
            // Koreksi cepat sebelum belokan antrean ke-1 dieksekusi
            if (d == first.opposite() && d != activeDirection && d != activeDirection.opposite()) {
                directionQueue.pollFirst();
                directionQueue.addLast(d);
                return TurnResult.QUEUED;
            }
            // Buffer kombo 2 langkah
            if (d != first.opposite()) {
                directionQueue.addLast(d);
                return TurnResult.QUEUED;
            }
            return TurnResult.IGNORED;
        }

        // Antrean penuh (2 langkah): izinkan koreksi arah langkah ke-2
        Direction first = directionQueue.peekFirst();
        Direction second = directionQueue.peekLast();
        if (d != second && d != first && d != first.opposite()) {
            directionQueue.pollLast();
            directionQueue.addLast(d);
            return TurnResult.QUEUED;
        }
        return TurnResult.IGNORED;
    }

    public boolean hasQueuedDirection() {
        return !directionQueue.isEmpty();
    }

    public boolean willGrowNext() {
        return growNext;
    }

    public Direction getDirection() {
        return activeDirection;
    }

    public Direction getActiveDirection() {
        return activeDirection;
    }

    public Direction getLastMovedDirection() {
        return lastMovedDirection;
    }

    public Direction getNextDirection() {
        return directionQueue.isEmpty() ? activeDirection : directionQueue.peekFirst();
    }

    public void move() {
        body.addFirst(getHead().move(activeDirection));
        lastMovedDirection = activeDirection;
        if (!directionQueue.isEmpty()) {
            activeDirection = directionQueue.pollFirst();
        }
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
        if (body.size() >= 2) {
            List<Position> segs = getBodyList();
            Position h = segs.get(0);
            Position neck = segs.get(1);
            int dx = h.x() - neck.x();
            int dy = h.y() - neck.y();
            if (dx > 0) lastMovedDirection = Direction.RIGHT;
            else if (dx < 0) lastMovedDirection = Direction.LEFT;
            else if (dy > 0) lastMovedDirection = Direction.UP;
            else if (dy < 0) lastMovedDirection = Direction.DOWN;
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
