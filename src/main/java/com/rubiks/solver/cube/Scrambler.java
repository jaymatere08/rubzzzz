package com.rubiks.solver.cube;

import java.security.SecureRandom;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;

/** Random scrambles made of real face turns, so the result is always a solvable cube. */
public final class Scrambler {

    public static final int DEFAULT_LENGTH = 25;
    private static final Random RANDOM = new SecureRandom();

    private Scrambler() {
    }

    /**
     * A random move sequence with no wasted moves: never the same face twice in a row,
     * and never three turns on one axis in a row (like U D U).
     */
    public static List<Move> randomMoves(int length, Random random) {
        Move[] all = Move.values();
        List<Move> moves = new ArrayList<>(length);
        while (moves.size() < length) {
            Move m = all[random.nextInt(all.length)];
            int n = moves.size();
            if (n >= 1 && moves.get(n - 1).face() == m.face()) continue;
            if (n >= 2 && moves.get(n - 1).axis() == m.axis() && moves.get(n - 2).axis() == m.axis()) continue;
            moves.add(m);
        }
        return moves;
    }

    public static List<Move> randomMoves() {
        return randomMoves(DEFAULT_LENGTH, RANDOM);
    }
}
