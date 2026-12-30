package com.rubiks.solver.cube;

import java.util.ArrayList;
import java.util.List;

/**
 * Facelet-level Rubik's cube model.
 *
 * <p>The 54-character string uses the same layout as the frontend net:
 * faces in the order Top(U) Front(F) Right(R) Back(B) Left(L) Bottom(D),
 * each face 9 stickers row-major as seen when looking straight at that face,
 * with U's bottom row touching F and D's top row touching F (a standard cross net).
 *
 * <p>Instead of hand-written adjacency tables, every sticker is given a 3D position
 * and outward normal, and each face turn is computed as a real 90-degree rotation of
 * those vectors. This makes every move a physically correct permutation by construction.
 *
 * <p>Axes: x points to R, y points to U, z points to F.
 */
public final class Cube {

    public static final String FACE_ORDER = "UFRBLD";
    public static final int STICKERS_PER_FACE = 9;
    public static final int TOTAL_STICKERS = 54;
    public static final String SOLVED = "WWWWWWWWWRRRRRRRRRGGGGGGGGGOOOOOOOOOBBBBBBBBBYYYYYYYYY";

    /** Sticker centre position, each coordinate in {-1,0,1}. */
    static final int[][] POS = new int[TOTAL_STICKERS][];
    /** Outward unit normal of each sticker. */
    static final int[][] NORMAL = new int[TOTAL_STICKERS][];

    /** For each move: SRC[m][i] = index of the sticker that lands on position i. */
    private static final int[][] SRC = new int[Move.COUNT][];
    /** For each move: DEST[m][i] = index where the sticker currently at i ends up. */
    private static final int[][] DEST = new int[Move.COUNT][];

    /** 12 edge slots, each two sticker indices. */
    static final int[][] EDGE_SLOTS;
    /** 8 corner slots, each three sticker indices in clockwise order, U/D sticker first. */
    static final int[][] CORNER_SLOTS;

    static {
        for (int f = 0; f < 6; f++) {
            for (int r = 0; r < 3; r++) {
                for (int c = 0; c < 3; c++) {
                    int i = f * 9 + r * 3 + c;
                    POS[i] = stickerPosition(FACE_ORDER.charAt(f), r, c);
                    NORMAL[i] = faceNormal(FACE_ORDER.charAt(f));
                }
            }
        }

        for (Move move : Move.values()) {
            int[] perm = identity();
            int[] quarter = quarterTurnSource(move.face());
            for (int q = 0; q < move.quarterTurns(); q++) {
                perm = compose(perm, quarter);
            }
            SRC[move.ordinal()] = perm;
            int[] dest = new int[TOTAL_STICKERS];
            for (int i = 0; i < TOTAL_STICKERS; i++) {
                dest[perm[i]] = i;
            }
            DEST[move.ordinal()] = dest;
        }

        List<int[]> edges = new ArrayList<>();
        List<int[]> corners = new ArrayList<>();
        boolean[] used = new boolean[TOTAL_STICKERS];
        for (int i = 0; i < TOTAL_STICKERS; i++) {
            if (used[i]) continue;
            int nonZero = nonZeroCount(POS[i]);
            if (nonZero < 2) continue; // centre
            List<Integer> group = new ArrayList<>();
            for (int j = i; j < TOTAL_STICKERS; j++) {
                if (equal(POS[i], POS[j])) {
                    group.add(j);
                    used[j] = true;
                }
            }
            int[] slot = group.stream().mapToInt(Integer::intValue).toArray();
            if (nonZero == 2) {
                edges.add(slot);
            } else {
                corners.add(orderCornerClockwise(slot));
            }
        }
        EDGE_SLOTS = edges.toArray(new int[0][]);
        CORNER_SLOTS = corners.toArray(new int[0][]);
        if (EDGE_SLOTS.length != 12 || CORNER_SLOTS.length != 8) {
            throw new IllegalStateException("Cube geometry is inconsistent");
        }
    }

    private Cube() {
    }

    // ───────────────────────── public API ─────────────────────────

    /** Applies one move to a 54-char state and returns the new state. */
    public static char[] apply(char[] state, Move move) {
        int[] src = SRC[move.ordinal()];
        char[] out = new char[TOTAL_STICKERS];
        for (int i = 0; i < TOTAL_STICKERS; i++) {
            out[i] = state[src[i]];
        }
        return out;
    }

    public static String apply(String state, List<Move> moves) {
        char[] s = state.toCharArray();
        for (Move m : moves) {
            s = apply(s, m);
        }
        return new String(s);
    }

    /** Where the sticker currently at index {@code sticker} goes after {@code move}. */
    public static int destination(Move move, int sticker) {
        return DEST[move.ordinal()][sticker];
    }

    public static int faceIndex(char face) {
        return FACE_ORDER.indexOf(face);
    }

    public static char centerColor(String state, char face) {
        return state.charAt(faceIndex(face) * 9 + 4);
    }

    /** Returns the 9 stickers of a face, as a 9-character string. */
    public static String face(String state, char face) {
        int start = faceIndex(face) * 9;
        return state.substring(start, start + 9);
    }

    /** Face letter that a sticker belongs to. */
    public static char faceOf(int sticker) {
        return FACE_ORDER.charAt(sticker / 9);
    }

    // ───────────────────────── geometry ─────────────────────────

    static int[] faceNormal(char face) {
        return switch (face) {
            case 'U' -> new int[]{0, 1, 0};
            case 'D' -> new int[]{0, -1, 0};
            case 'F' -> new int[]{0, 0, 1};
            case 'B' -> new int[]{0, 0, -1};
            case 'R' -> new int[]{1, 0, 0};
            case 'L' -> new int[]{-1, 0, 0};
            default -> throw new IllegalArgumentException("Unknown face " + face);
        };
    }

    /** Position of sticker (row r, column c) of a face, as drawn in the cross net. */
    private static int[] stickerPosition(char face, int r, int c) {
        return switch (face) {
            case 'U' -> new int[]{c - 1, 1, r - 1};      // top row at the back
            case 'D' -> new int[]{c - 1, -1, 1 - r};     // top row at the front
            case 'F' -> new int[]{c - 1, 1 - r, 1};
            case 'B' -> new int[]{1 - c, 1 - r, -1};     // left column next to R
            case 'R' -> new int[]{1, 1 - r, 1 - c};      // left column next to F
            case 'L' -> new int[]{-1, 1 - r, c - 1};     // left column next to B
            default -> throw new IllegalArgumentException("Unknown face " + face);
        };
    }

    /**
     * Source permutation for one clockwise quarter turn of {@code face}
     * (clockwise as seen looking at that face from outside the cube).
     */
    private static int[] quarterTurnSource(char face) {
        int[] n = faceNormal(face);
        int[] src = identity();
        for (int i = 0; i < TOTAL_STICKERS; i++) {
            if (dot(POS[i], n) != 1) continue; // sticker not in the turning layer
            int[] p = rotateClockwise(POS[i], n);
            int[] q = rotateClockwise(NORMAL[i], n);
            int j = find(p, q);
            src[j] = i;
        }
        return src;
    }

    /** Rotation by -90 degrees about axis n (clockwise looking from +n towards the centre). */
    private static int[] rotateClockwise(int[] v, int[] n) {
        int[] cross = cross(n, v);
        int d = dot(n, v);
        return new int[]{-cross[0] + n[0] * d, -cross[1] + n[1] * d, -cross[2] + n[2] * d};
    }

    private static int find(int[] pos, int[] normal) {
        for (int j = 0; j < TOTAL_STICKERS; j++) {
            if (equal(POS[j], pos) && equal(NORMAL[j], normal)) return j;
        }
        throw new IllegalStateException("Rotation produced an unknown sticker");
    }

    /** Orders the three stickers of a corner clockwise (viewed from outside), U/D sticker first. */
    private static int[] orderCornerClockwise(int[] slot) {
        int first = -1;
        int[] others = new int[2];
        int k = 0;
        for (int s : slot) {
            if (NORMAL[s][1] != 0) first = s;
            else others[k++] = s;
        }
        int[] p = POS[first];
        if (isClockwise(NORMAL[first], NORMAL[others[0]], p)) {
            return new int[]{first, others[0], others[1]};
        }
        return new int[]{first, others[1], others[0]};
    }

    static boolean isClockwise(int[] n1, int[] n2, int[] cornerPos) {
        return dot(cross(n1, n2), cornerPos) < 0;
    }

    // ───────────────────────── small vector helpers ─────────────────────────

    static int dot(int[] a, int[] b) {
        return a[0] * b[0] + a[1] * b[1] + a[2] * b[2];
    }

    static int[] cross(int[] a, int[] b) {
        return new int[]{
                a[1] * b[2] - a[2] * b[1],
                a[2] * b[0] - a[0] * b[2],
                a[0] * b[1] - a[1] * b[0]
        };
    }

    static boolean equal(int[] a, int[] b) {
        return a[0] == b[0] && a[1] == b[1] && a[2] == b[2];
    }

    private static int nonZeroCount(int[] v) {
        int n = 0;
        for (int x : v) if (x != 0) n++;
        return n;
    }

    private static int[] identity() {
        int[] p = new int[TOTAL_STICKERS];
        for (int i = 0; i < TOTAL_STICKERS; i++) p[i] = i;
        return p;
    }

    /** Result of applying {@code first} then {@code second}, both as source permutations. */
    private static int[] compose(int[] first, int[] second) {
        int[] out = new int[TOTAL_STICKERS];
        for (int i = 0; i < TOTAL_STICKERS; i++) {
            out[i] = first[second[i]];
        }
        return out;
    }
}
