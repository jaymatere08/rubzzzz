package com.rubiks.solver.cube;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Piece-level ("cubie") view of the cube: which piece sits in each slot and how it is
 * turned. This is what the two-phase solver works on.
 *
 * <p>Conventions, all derived from the 3D facelet model in {@link Cube}:
 * <ul>
 *   <li>Corners 0..7; each corner's three stickers are listed clockwise starting with
 *       its U/D sticker. {@code co[i]} = which of those three holds the piece's U/D colour.</li>
 *   <li>Edges 0..11, with the 8 U/D-layer edges first and the 4 middle-layer (E-slice)
 *       edges as 8..11. Each edge's stickers are listed U/D sticker first (F/B for slice
 *       edges). {@code eo[i]} = 0 when the piece's matching colour is on that first sticker.</li>
 * </ul>
 * With these conventions U, D, R2, L2, F2 and B2 never change any orientation and keep
 * the slice edges in the slice, which is what phase 2 relies on.
 */
public final class CubieCube {

    static final int[][] CORNER_FACELETS = Cube.CORNER_SLOTS;
    static final int[][] EDGE_FACELETS;

    static {
        List<int[]> layer = new ArrayList<>();
        List<int[]> slice = new ArrayList<>();
        for (int[] slot : Cube.EDGE_SLOTS) {
            int primary = CubeValidator.primaryEdgeSticker(slot);
            int other = slot[0] == primary ? slot[1] : slot[0];
            int[] ordered = {primary, other};
            if (Cube.POS[primary][1] == 0) slice.add(ordered);
            else layer.add(ordered);
        }
        layer.addAll(slice);
        EDGE_FACELETS = layer.toArray(new int[0][]);
    }

    final int[] cp = new int[8];
    final int[] co = new int[8];
    final int[] ep = new int[12];
    final int[] eo = new int[12];

    /** The 18 basic moves as cubie cubes, derived from the facelet model. */
    static final CubieCube[] MOVE_CUBE = new CubieCube[Move.COUNT];

    static {
        for (Move m : Move.values()) {
            MOVE_CUBE[m.ordinal()] = fromFacelets(Cube.apply(Cube.SOLVED, List.of(m)));
        }
    }

    CubieCube() {
        for (int i = 0; i < 8; i++) cp[i] = i;
        for (int i = 0; i < 12; i++) ep[i] = i;
    }

    CubieCube copy() {
        CubieCube c = new CubieCube();
        System.arraycopy(cp, 0, c.cp, 0, 8);
        System.arraycopy(co, 0, c.co, 0, 8);
        System.arraycopy(ep, 0, c.ep, 0, 12);
        System.arraycopy(eo, 0, c.eo, 0, 12);
        return c;
    }

    /**
     * Reads a 54-sticker state. Colours are matched to faces through the centres.
     * Assumes the state passed {@link CubeValidator}.
     */
    static CubieCube fromFacelets(String state) {
        Map<Character, Character> colorToFace = new HashMap<>();
        for (int f = 0; f < 6; f++) {
            colorToFace.put(state.charAt(f * 9 + 4), Cube.FACE_ORDER.charAt(f));
        }
        CubieCube c = new CubieCube();
        for (int i = 0; i < 8; i++) {
            int[] slot = CORNER_FACELETS[i];
            char[] faces = new char[3];
            for (int k = 0; k < 3; k++) faces[k] = colorToFace.get(state.charAt(slot[k]));
            int ori = 0;
            while (faces[ori] != 'U' && faces[ori] != 'D') ori++;
            c.co[i] = ori;
            c.cp[i] = findCorner(faces[ori], faces[(ori + 1) % 3]);
        }
        for (int i = 0; i < 12; i++) {
            int[] slot = EDGE_FACELETS[i];
            char a = colorToFace.get(state.charAt(slot[0]));
            char b = colorToFace.get(state.charAt(slot[1]));
            for (int j = 0; j < 12; j++) {
                char ha = Cube.faceOf(EDGE_FACELETS[j][0]);
                char hb = Cube.faceOf(EDGE_FACELETS[j][1]);
                if (a == ha && b == hb) {
                    c.ep[i] = j;
                    c.eo[i] = 0;
                } else if (a == hb && b == ha) {
                    c.ep[i] = j;
                    c.eo[i] = 1;
                }
            }
        }
        return c;
    }

    private static int findCorner(char udFace, char nextFace) {
        for (int j = 0; j < 8; j++) {
            if (Cube.faceOf(CORNER_FACELETS[j][0]) == udFace && Cube.faceOf(CORNER_FACELETS[j][1]) == nextFace) {
                return j;
            }
        }
        throw new IllegalArgumentException("Not a real corner piece");
    }

    /** this := this * b (apply b after this). */
    void multiply(CubieCube b) {
        int[] ncp = new int[8], nco = new int[8], nep = new int[12], neo = new int[12];
        for (int i = 0; i < 8; i++) {
            ncp[i] = cp[b.cp[i]];
            nco[i] = (co[b.cp[i]] + b.co[i]) % 3;
        }
        for (int i = 0; i < 12; i++) {
            nep[i] = ep[b.ep[i]];
            neo[i] = (eo[b.ep[i]] + b.eo[i]) & 1;
        }
        System.arraycopy(ncp, 0, cp, 0, 8);
        System.arraycopy(nco, 0, co, 0, 8);
        System.arraycopy(nep, 0, ep, 0, 12);
        System.arraycopy(neo, 0, eo, 0, 12);
    }

    void apply(Move m) {
        multiply(MOVE_CUBE[m.ordinal()]);
    }

    boolean isSolved() {
        for (int i = 0; i < 8; i++) if (cp[i] != i || co[i] != 0) return false;
        for (int i = 0; i < 12; i++) if (ep[i] != i || eo[i] != 0) return false;
        return true;
    }

    // ───────────────────────── coordinates ─────────────────────────

    /** Corner orientation, 0..2186 (the last corner is implied). */
    int twist() {
        int t = 0;
        for (int i = 0; i < 7; i++) t = t * 3 + co[i];
        return t;
    }

    void setTwist(int t) {
        int sum = 0;
        for (int i = 6; i >= 0; i--) {
            co[i] = t % 3;
            sum += co[i];
            t /= 3;
        }
        co[7] = (3 - sum % 3) % 3;
    }

    /** Edge orientation, 0..2047 (the last edge is implied). */
    int flip() {
        int f = 0;
        for (int i = 0; i < 11; i++) f = f * 2 + eo[i];
        return f;
    }

    void setFlip(int f) {
        int sum = 0;
        for (int i = 10; i >= 0; i--) {
            eo[i] = f & 1;
            sum += eo[i];
            f >>= 1;
        }
        eo[11] = sum & 1;
    }

    /** Which 4 slots hold the slice edges (8..11), ignoring their order: 0..494. */
    int slice() {
        int rank = 0;
        int k = 0;
        for (int pos = 0; pos < 12; pos++) {
            if (ep[pos] >= 8) {
                k++;
                rank += binomial(pos, k);
            }
        }
        return rank;
    }

    void setSlice(int rank) {
        boolean[] isSlice = new boolean[12];
        for (int k = 4; k >= 1; k--) {
            int pos = k - 1;
            while (binomial(pos + 1, k) <= rank) pos++;
            rank -= binomial(pos, k);
            isSlice[pos] = true;
        }
        int nextSlice = 8, nextOther = 0;
        for (int pos = 0; pos < 12; pos++) {
            ep[pos] = isSlice[pos] ? nextSlice++ : nextOther++;
        }
    }

    /** Corner permutation, 0..40319. */
    int cornerPerm() {
        return rank(cp, 0, 8, 0);
    }

    void setCornerPerm(int r) {
        unrank(cp, 0, 8, 0, r);
    }

    /** Permutation of the 8 U/D-layer edges (valid once they are all in the U/D layers), 0..40319. */
    int udEdgePerm() {
        return rank(ep, 0, 8, 0);
    }

    void setUdEdgePerm(int r) {
        unrank(ep, 0, 8, 0, r);
    }

    /** Permutation of the 4 slice edges inside the slice, 0..23. */
    int slicePerm() {
        return rank(ep, 8, 4, 8);
    }

    void setSlicePerm(int r) {
        unrank(ep, 8, 4, 8, r);
    }

    /** Lehmer-code rank of a[from..from+n) whose values are offset..offset+n-1. */
    private static int rank(int[] a, int from, int n, int offset) {
        int r = 0;
        for (int i = 0; i < n; i++) {
            int smaller = 0;
            for (int j = i + 1; j < n; j++) if (a[from + j] < a[from + i]) smaller++;
            r = r * (n - i) + smaller;
        }
        return r;
    }

    private static void unrank(int[] a, int from, int n, int offset, int r) {
        int[] digits = new int[n];
        for (int i = n - 1; i >= 0; i--) {
            digits[i] = r % (n - i);
            r /= (n - i);
        }
        List<Integer> remaining = new ArrayList<>();
        for (int v = 0; v < n; v++) remaining.add(v + offset);
        for (int i = 0; i < n; i++) a[from + i] = remaining.remove(digits[i]);
    }

    static int binomial(int n, int k) {
        if (k < 0 || n < k) return 0;
        long r = 1;
        for (int i = 0; i < k; i++) r = r * (n - i) / (i + 1);
        return (int) r;
    }
}
