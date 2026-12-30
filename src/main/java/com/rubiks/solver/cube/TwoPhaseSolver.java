package com.rubiks.solver.cube;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

/**
 * Full-cube solver: Kociemba's two-phase algorithm, with an IDA* search in each phase.
 *
 * <p><b>Phase 1</b> (all 18 moves) brings the cube into the subgroup
 * G1 = &lt;U, D, R2, L2, F2, B2&gt;: every corner and edge correctly oriented, and the
 * four middle-layer edges back in the middle layer.
 * <b>Phase 2</b> (only U, D, R2, L2, F2, B2 turns) then solves the cube while staying in G1.
 *
 * <p>Each phase is an IDA* search. Its heuristic is the larger of two pattern
 * databases, each holding the exact number of moves to solve part of the problem,
 * so it never overestimates.
 *
 * <p>After the first solution is found, the search keeps going, trying longer phase-1
 * solutions with shorter phase-2 searches, and keeps the shortest overall solution.
 * It stops when phase 1 alone would already be as long as the best solution (so nothing
 * shorter can come out of this method), or when the time budget runs out. Short scrambles
 * therefore get their shortest solution; full scrambles get about 19-21 moves. It is not
 * guaranteed to be the shortest possible for full scrambles, because a guaranteed-optimal
 * full-cube search can take minutes or hours.
 *
 * <p>Every solution is replayed on the 54-sticker model and checked before it is returned.
 */
public final class TwoPhaseSolver {

    /** Keep improving the solution for at most this long (ms) once one is found. */
    public static final long TIME_BUDGET_MS = 500;

    private static final Move[] MOVES = Move.values();
    private static final int N_MOVES = Move.COUNT;
    /** The 10 moves allowed in phase 2, as Move ordinals. */
    private static final int[] PHASE2_MOVES;
    private static final boolean[] IS_PHASE2_MOVE = new boolean[N_MOVES];

    private static final int N_TWIST = 2187, N_FLIP = 2048, N_SLICE = 495;
    private static final int N_PERM8 = 40320, N_PERM4 = 24;
    private static final int SOLVED_SLICE;

    // Move tables: coordinate after applying a move.
    private static final short[][] TWIST_MOVE = new short[N_TWIST][N_MOVES];
    private static final short[][] FLIP_MOVE = new short[N_FLIP][N_MOVES];
    private static final short[][] SLICE_MOVE = new short[N_SLICE][N_MOVES];
    private static final char[][] CPERM_MOVE = new char[N_PERM8][N_MOVES];
    private static final char[][] UDPERM_MOVE = new char[N_PERM8][N_MOVES];
    private static final byte[][] SPERM_MOVE = new byte[N_PERM4][N_MOVES];

    // Pattern databases: exact distance to the phase goal for two coordinates together.
    private static final byte[] SLICE_TWIST_PRUNE;
    private static final byte[] SLICE_FLIP_PRUNE;
    private static final byte[] SPERM_CPERM_PRUNE;
    private static final byte[] SPERM_UDPERM_PRUNE;

    static {
        List<Integer> p2 = new ArrayList<>();
        for (Move m : MOVES) {
            boolean allowed = m.face() == 'U' || m.face() == 'D' || m.quarterTurns() == 2;
            IS_PHASE2_MOVE[m.ordinal()] = allowed;
            if (allowed) p2.add(m.ordinal());
        }
        PHASE2_MOVES = p2.stream().mapToInt(Integer::intValue).toArray();

        CubieCube solved = new CubieCube();
        SOLVED_SLICE = solved.slice();

        CubieCube c = new CubieCube();
        for (int i = 0; i < N_TWIST; i++) {
            for (int m = 0; m < N_MOVES; m++) {
                c = new CubieCube();
                c.setTwist(i);
                c.multiply(CubieCube.MOVE_CUBE[m]);
                TWIST_MOVE[i][m] = (short) c.twist();
            }
        }
        for (int i = 0; i < N_FLIP; i++) {
            for (int m = 0; m < N_MOVES; m++) {
                c = new CubieCube();
                c.setFlip(i);
                c.multiply(CubieCube.MOVE_CUBE[m]);
                FLIP_MOVE[i][m] = (short) c.flip();
            }
        }
        for (int i = 0; i < N_SLICE; i++) {
            for (int m = 0; m < N_MOVES; m++) {
                c = new CubieCube();
                c.setSlice(i);
                c.multiply(CubieCube.MOVE_CUBE[m]);
                SLICE_MOVE[i][m] = (short) c.slice();
            }
        }
        for (int i = 0; i < N_PERM8; i++) {
            for (int m : PHASE2_MOVES) {
                c = new CubieCube();
                c.setCornerPerm(i);
                c.multiply(CubieCube.MOVE_CUBE[m]);
                CPERM_MOVE[i][m] = (char) c.cornerPerm();
                c = new CubieCube();
                c.setUdEdgePerm(i);
                c.multiply(CubieCube.MOVE_CUBE[m]);
                UDPERM_MOVE[i][m] = (char) c.udEdgePerm();
            }
        }
        for (int i = 0; i < N_PERM4; i++) {
            for (int m : PHASE2_MOVES) {
                c = new CubieCube();
                c.setSlicePerm(i);
                c.multiply(CubieCube.MOVE_CUBE[m]);
                SPERM_MOVE[i][m] = (byte) c.slicePerm();
            }
        }

        int[] allMoves = new int[N_MOVES];
        for (int m = 0; m < N_MOVES; m++) allMoves[m] = m;
        SLICE_TWIST_PRUNE = buildPrune(N_SLICE, N_TWIST, SOLVED_SLICE, 0, SLICE_MOVE, TWIST_MOVE, allMoves);
        SLICE_FLIP_PRUNE = buildPrune(N_SLICE, N_FLIP, SOLVED_SLICE, 0, SLICE_MOVE, FLIP_MOVE, allMoves);
        SPERM_CPERM_PRUNE = buildPrune(N_PERM4, N_PERM8, 0, 0, SPERM_MOVE, CPERM_MOVE, PHASE2_MOVES);
        SPERM_UDPERM_PRUNE = buildPrune(N_PERM4, N_PERM8, 0, 0, SPERM_MOVE, UDPERM_MOVE, PHASE2_MOVES);
    }

    /** Distance table over (a, b) pairs, filled by breadth-first layers from the goal. */
    private static byte[] buildPrune(int nA, int nB, int goalA, int goalB,
                                     Object tableA, Object tableB, int[] moves) {
        byte[] dist = new byte[nA * nB];
        Arrays.fill(dist, (byte) -1);
        dist[goalA * nB + goalB] = 0;
        int filled = 1;
        for (byte depth = 0; filled < dist.length; depth++) {
            int before = filled;
            for (int idx = 0; idx < dist.length; idx++) {
                if (dist[idx] != depth) continue;
                int a = idx / nB, b = idx % nB;
                for (int m : moves) {
                    int next = lookup(tableA, a, m) * nB + lookup(tableB, b, m);
                    if (dist[next] < 0) {
                        dist[next] = (byte) (depth + 1);
                        filled++;
                    }
                }
            }
            if (filled == before) break;
        }
        return dist;
    }

    private static int lookup(Object table, int i, int m) {
        if (table instanceof short[][] s) return s[i][m];
        if (table instanceof char[][] c) return c[i][m];
        return ((byte[][]) table)[i][m];
    }

    /** Forces the tables to be built (takes about a second, done once at startup). */
    public static void warmUp() {
        // Class initialisation does the work.
    }

    /** Result of a solve. */
    public record Result(List<Move> moves, long nodesExpanded) {
    }

    private TwoPhaseSolver() {
    }

    /**
     * Solves the whole cube. The state must have passed {@link CubeValidator}.
     * Returns null only if no solution was found (which does not happen for a valid cube).
     */
    public static Result solve(String state) {
        CubieCube start = CubieCube.fromFacelets(state);
        Search search = new Search(start);
        List<Move> moves = search.run();
        if (moves == null) return null;
        if (!isSolved(Cube.apply(state, moves))) {
            throw new IllegalStateException("Two-phase search returned a sequence that does not solve the cube");
        }
        return new Result(moves, search.nodes);
    }

    /** True if every face shows a single colour. */
    public static boolean isSolved(String state) {
        for (int f = 0; f < 6; f++) {
            char c = state.charAt(f * 9 + 4);
            for (int k = 0; k < 9; k++) if (state.charAt(f * 9 + k) != c) return false;
        }
        return true;
    }

    // ───────────────────────── search ─────────────────────────

    private static final class Search {
        private final CubieCube start;
        private final int[] path1 = new int[31];
        private final int[] path2 = new int[31];
        private int[] best;
        private int bestLength = 31;
        private long nodes;
        private long deadline = Long.MAX_VALUE;
        private boolean stop;

        Search(CubieCube start) {
            this.start = start;
        }

        List<Move> run() {
            if (start.isSolved()) return new ArrayList<>();
            int twist = start.twist(), flip = start.flip(), slice = start.slice();
            int h = phase1Heuristic(twist, flip, slice);
            for (int depth = h; depth < bestLength && !stop; depth++) {
                phase1(twist, flip, slice, 0, depth, -1);
            }
            if (best == null) return null;
            List<Move> out = new ArrayList<>(best.length);
            for (int m : best) out.add(MOVES[m]);
            return out;
        }

        private static int phase1Heuristic(int twist, int flip, int slice) {
            return Math.max(SLICE_TWIST_PRUNE[slice * N_TWIST + twist], SLICE_FLIP_PRUNE[slice * N_FLIP + flip]);
        }

        private static int phase2Heuristic(int cperm, int udperm, int sperm) {
            return Math.max(SPERM_CPERM_PRUNE[sperm * N_PERM8 + cperm], SPERM_UDPERM_PRUNE[sperm * N_PERM8 + udperm]);
        }

        /** IDA* depth-first step for phase 1; {@code togo} moves remain in this iteration. */
        private void phase1(int twist, int flip, int slice, int depth, int togo, int last) {
            if (stop) return;
            if (togo == 0) {
                // Reached G1. If the last move was itself a G1 move, the same solution was
                // already found with a shorter phase 1, so skip it.
                if (depth == 0 || !IS_PHASE2_MOVE[last]) {
                    startPhase2(depth);
                }
                return;
            }
            nodes++;
            if ((nodes & 4095) == 0 && System.currentTimeMillis() > deadline) {
                stop = true;
                return;
            }
            for (int m = 0; m < N_MOVES; m++) {
                if (!allowedAfter(last, m)) continue;
                int t = TWIST_MOVE[twist][m], f = FLIP_MOVE[flip][m], s = SLICE_MOVE[slice][m];
                if (phase1Heuristic(t, f, s) >= togo) continue; // f = g + h would exceed the bound
                path1[depth] = m;
                phase1(t, f, s, depth + 1, togo - 1, m);
                if (stop) return;
            }
        }

        private void startPhase2(int depth1) {
            CubieCube c = start.copy();
            for (int i = 0; i < depth1; i++) c.multiply(CubieCube.MOVE_CUBE[path1[i]]);
            int cperm = c.cornerPerm(), udperm = c.udEdgePerm(), sperm = c.slicePerm();
            int h = phase2Heuristic(cperm, udperm, sperm);
            int maxDepth2 = Math.min(bestLength - 1 - depth1, 18);
            int last = depth1 == 0 ? -1 : path1[depth1 - 1];
            for (int depth2 = h; depth2 <= maxDepth2; depth2++) {
                if (phase2(cperm, udperm, sperm, 0, depth2, last)) {
                    bestLength = depth1 + depth2;
                    best = new int[bestLength];
                    System.arraycopy(path1, 0, best, 0, depth1);
                    System.arraycopy(path2, 0, best, depth1, depth2);
                    if (deadline == Long.MAX_VALUE) {
                        deadline = System.currentTimeMillis() + TIME_BUDGET_MS;
                    }
                    if (bestLength <= depth1) stop = true; // nothing shorter is possible from here
                    return;
                }
            }
        }

        /** IDA* depth-first step for phase 2; returns true when the cube is solved. */
        private boolean phase2(int cperm, int udperm, int sperm, int depth, int togo, int last) {
            if (togo == 0) return cperm == 0 && udperm == 0 && sperm == 0;
            nodes++;
            for (int m : PHASE2_MOVES) {
                if (!allowedAfter(last, m)) continue;
                int c = CPERM_MOVE[cperm][m], u = UDPERM_MOVE[udperm][m], s = SPERM_MOVE[sperm][m];
                if (phase2Heuristic(c, u, s) >= togo) continue;
                path2[depth] = m;
                if (phase2(c, u, s, depth + 1, togo - 1, m)) return true;
            }
            return false;
        }

        /**
         * Never turn the same face twice in a row, and turn opposite faces in one fixed
         * order (U then D, never D then U). Neither rule removes a shortest sequence.
         */
        private static boolean allowedAfter(int last, int m) {
            if (last < 0) return true;
            Move a = MOVES[last], b = MOVES[m];
            if (a.face() == b.face()) return false;
            return !(a.axis() == b.axis() && m < last);
        }
    }
}
