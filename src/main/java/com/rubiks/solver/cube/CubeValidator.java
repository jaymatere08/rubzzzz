package com.rubiks.solver.cube;

import java.util.HashMap;
import java.util.Map;

/**
 * Checks that a 54-sticker state describes a cube that can physically exist,
 * i.e. one that is reachable from the solved state by face turns.
 *
 * <p>Colours are mapped to faces through the centre stickers, so any colour
 * scheme works as long as the six centres are distinct. The checks are the
 * complete set of conditions for a reachable 3x3 state:
 * <ul>
 *   <li>every edge and corner is a real piece (right colour combination and handedness), each appearing once;</li>
 *   <li>total edge flip is even;</li>
 *   <li>total corner twist is a multiple of 3;</li>
 *   <li>corner permutation parity equals edge permutation parity.</li>
 * </ul>
 */
public final class CubeValidator {

    private CubeValidator() {
    }

    /** Returns null if the state is a reachable cube, otherwise a human-readable reason. */
    public static String findProblem(String state) {
        Map<Character, Integer> colorToFace = new HashMap<>();
        for (int f = 0; f < 6; f++) {
            char center = state.charAt(f * 9 + 4);
            if (colorToFace.put(center, f) != null) {
                return "The six centre stickers must all be different colors (centre "
                        + center + " appears more than once).";
            }
        }

        // ── edges ──
        int[] edgePerm = new int[12];
        boolean[] edgeSeen = new boolean[12];
        int flipSum = 0;
        for (int s = 0; s < 12; s++) {
            int[] slot = Cube.EDGE_SLOTS[s];
            char c0 = state.charAt(slot[0]);
            char c1 = state.charAt(slot[1]);
            int f0 = colorToFace.get(c0);
            int f1 = colorToFace.get(c1);
            int[] n0 = Cube.faceNormal(Cube.FACE_ORDER.charAt(f0));
            int[] n1 = Cube.faceNormal(Cube.FACE_ORDER.charAt(f1));
            if (Cube.dot(n0, n1) != 0) {
                return "An edge shows " + c0 + " and " + c1
                        + ", which is not a real edge piece. Check the stickers you entered.";
            }
            int home = edgeSlotForFaces(n0, n1);
            if (edgeSeen[home]) {
                return "The " + c0 + "-" + c1 + " edge appears more than once. Check the stickers you entered.";
            }
            edgeSeen[home] = true;
            edgePerm[s] = home;

            // Orientation: is the piece's primary colour on this slot's primary sticker?
            int[] homeSlot = Cube.EDGE_SLOTS[home];
            int homePrimaryFace = Cube.faceIndex(Cube.faceOf(primaryEdgeSticker(homeSlot)));
            int slotPrimary = primaryEdgeSticker(slot);
            char primaryColorHere = state.charAt(slotPrimary);
            flipSum += colorToFace.get(primaryColorHere) == homePrimaryFace ? 0 : 1;
        }
        if (flipSum % 2 != 0) {
            return "This cube can't exist: one edge is flipped. Check the stickers you entered.";
        }

        // ── corners ──
        int[] cornerPerm = new int[8];
        boolean[] cornerSeen = new boolean[8];
        int twistSum = 0;
        for (int s = 0; s < 8; s++) {
            int[] slot = Cube.CORNER_SLOTS[s];
            int[][] n = new int[3][];
            char[] c = new char[3];
            for (int k = 0; k < 3; k++) {
                c[k] = state.charAt(slot[k]);
                n[k] = Cube.faceNormal(Cube.FACE_ORDER.charAt(colorToFace.get(c[k])));
            }
            String colors = "" + c[0] + c[1] + c[2];
            if (Cube.dot(n[0], n[1]) != 0 || Cube.dot(n[1], n[2]) != 0 || Cube.dot(n[0], n[2]) != 0) {
                return "A corner shows " + colors + ", which is not a real corner piece. Check the stickers you entered.";
            }
            int[] homePos = {n[0][0] + n[1][0] + n[2][0], n[0][1] + n[1][1] + n[2][1], n[0][2] + n[1][2] + n[2][2]};
            // Colours read clockwise on the cube must also be clockwise around the piece's home corner.
            if (!Cube.isClockwise(n[0], n[1], homePos)) {
                return "A corner shows " + colors
                        + " in mirror-image order, which can't happen on a real cube. Check the stickers you entered.";
            }
            int home = cornerSlotAt(homePos);
            if (cornerSeen[home]) {
                return "The " + colors + " corner appears more than once. Check the stickers you entered.";
            }
            cornerSeen[home] = true;
            cornerPerm[s] = home;

            // Twist: which position (0,1,2) holds the piece's U/D colour.
            for (int k = 0; k < 3; k++) {
                if (n[k][1] != 0) twistSum += k;
            }
        }
        if (twistSum % 3 != 0) {
            return "This cube can't exist: a corner is twisted. Check the stickers you entered.";
        }

        if (parity(cornerPerm) != parity(edgePerm)) {
            return "This cube can't exist: two pieces are swapped. Check the stickers you entered.";
        }
        return null;
    }

    /** U/D sticker of the edge if it has one, otherwise its F/B sticker. */
    static int primaryEdgeSticker(int[] slot) {
        for (int s : slot) if (Cube.NORMAL[s][1] != 0) return s;
        for (int s : slot) if (Cube.NORMAL[s][2] != 0) return s;
        throw new IllegalStateException("Edge without U/D or F/B sticker");
    }

    private static int edgeSlotForFaces(int[] n0, int[] n1) {
        int[] pos = {n0[0] + n1[0], n0[1] + n1[1], n0[2] + n1[2]};
        for (int s = 0; s < 12; s++) {
            if (Cube.equal(Cube.POS[Cube.EDGE_SLOTS[s][0]], pos)) return s;
        }
        throw new IllegalStateException("No edge slot at position");
    }

    private static int cornerSlotAt(int[] pos) {
        for (int s = 0; s < 8; s++) {
            if (Cube.equal(Cube.POS[Cube.CORNER_SLOTS[s][0]], pos)) return s;
        }
        throw new IllegalStateException("No corner slot at position");
    }

    private static int parity(int[] perm) {
        boolean[] visited = new boolean[perm.length];
        int parity = 0;
        for (int i = 0; i < perm.length; i++) {
            if (visited[i]) continue;
            int len = 0;
            for (int j = i; !visited[j]; j = perm[j]) {
                visited[j] = true;
                len++;
            }
            parity ^= (len - 1) & 1;
        }
        return parity;
    }
}
