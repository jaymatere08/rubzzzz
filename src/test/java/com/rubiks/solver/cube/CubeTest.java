package com.rubiks.solver.cube;

import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

import static org.junit.jupiter.api.Assertions.*;

class CubeTest {

    private static final String SOLVED = Cube.SOLVED;

    private static String run(String state, String moves) {
        return Cube.apply(state, Move.parseSequence(moves));
    }

    private static String repeat(String alg, int times) {
        return (" " + alg).repeat(times).trim();
    }

    // ───────── move model ─────────

    @Test
    void everyMoveHasTheRightOrder() {
        for (Move m : Move.values()) {
            String once = run(SOLVED, m.notation());
            assertNotEquals(SOLVED, once, m.notation());
            int order = m.quarterTurns() == 2 ? 2 : 4;
            assertEquals(SOLVED, run(SOLVED, repeat(m.notation(), order)), m.notation());
            assertEquals(SOLVED, run(once, m.inverse().notation()), m.notation());
        }
    }

    @Test
    void movesNeverTouchCentres() {
        String s = run(SOLVED, "R U F' L2 D B' R2 U'");
        for (int f = 0; f < 6; f++) {
            assertEquals(SOLVED.charAt(f * 9 + 4), s.charAt(f * 9 + 4));
        }
    }

    @Test
    void knownGroupIdentities() {
        assertEquals(SOLVED, run(SOLVED, repeat("R U R' U'", 6)));   // sexy move has order 6
        assertEquals(SOLVED, run(SOLVED, repeat("R U", 105)));        // R U has order 105
        assertEquals(SOLVED, run(SOLVED, repeat("R2 U2", 6)));
        assertEquals(SOLVED, run(SOLVED, repeat("R U2 D' B D'", 1260))); // order 1260
        // Opposite faces commute
        String scramble = run(SOLVED, "F R' D2 L");
        assertEquals(run(scramble, "U D'"), run(scramble, "D' U"));
        assertEquals(run(scramble, "L R2"), run(scramble, "R2 L"));
    }

    @Test
    void rTurnMovesFrontRightColumnUp() {
        // Standard notation: R clockwise carries the F right column onto U.
        String s = run(SOLVED, "R");
        String up = Cube.face(s, 'U');
        assertEquals("WWRWWRWWR", up);
        assertEquals("RRYRRYRRY", Cube.face(s, 'F'));
        assertEquals("WOOWOOWOO", Cube.face(s, 'B'));
        assertEquals("YYOYYOYYO", Cube.face(s, 'D'));
    }

    @Test
    void uTurnMovesFrontTopRowToLeft() {
        String s = run(SOLVED, "U");
        assertEquals("GGGRRRRRR", Cube.face(s, 'F'));
        assertEquals("RRRBBBBBB", Cube.face(s, 'L'));
        assertEquals("BBBOOOOOO", Cube.face(s, 'B'));
        assertEquals("OOOGGGGGG", Cube.face(s, 'R'));
    }

    @Test
    void fTurnCarriesUpBottomRowToRight() {
        String s = run(SOLVED, "F");
        assertEquals("WWWWWWBBB", Cube.face(s, 'U'));
        assertEquals("WGGWGGWGG", Cube.face(s, 'R'));
        assertEquals("GGGYYYYYY", Cube.face(s, 'D'));
        assertEquals("BBYBBYBBY", Cube.face(s, 'L'));
    }

    @Test
    void superflipIsRecognisedAndPiecesStayIntact() {
        String superflip = run(SOLVED, "U R2 F B R B2 R U2 L B2 R U' D' R2 F R' L B2 U2 F2");
        assertNull(CubeValidator.findProblem(superflip));
        // In the superflip every edge is flipped in place: corners and centres solved.
        for (int[] corner : Cube.CORNER_SLOTS) {
            for (int s : corner) assertEquals(SOLVED.charAt(s), superflip.charAt(s));
        }
        for (int[] edge : Cube.EDGE_SLOTS) {
            assertEquals(SOLVED.charAt(edge[0]), superflip.charAt(edge[1]));
            assertEquals(SOLVED.charAt(edge[1]), superflip.charAt(edge[0]));
        }
    }

    // ───────── validation ─────────

    @Test
    void randomScramblesAreValid() {
        Random rnd = new Random(1);
        for (int i = 0; i < 500; i++) {
            assertNull(CubeValidator.findProblem(randomScramble(rnd, 30)));
        }
    }

    @Test
    void impossibleCubesAreRejected() {
        String scrambled = run(SOLVED, "R U F' D2 L B");

        // flip one edge
        char[] flip = scrambled.toCharArray();
        int[] e = Cube.EDGE_SLOTS[0];
        swap(flip, e[0], e[1]);
        assertTrue(CubeValidator.findProblem(new String(flip)).contains("flipped"));

        // twist one corner
        char[] twist = scrambled.toCharArray();
        int[] c = Cube.CORNER_SLOTS[0];
        char t = twist[c[0]];
        twist[c[0]] = twist[c[2]];
        twist[c[2]] = twist[c[1]];
        twist[c[1]] = t;
        assertTrue(CubeValidator.findProblem(new String(twist)).contains("twisted"));

        // swap two edges
        char[] swapEdges = scrambled.toCharArray();
        int[] e1 = Cube.EDGE_SLOTS[0], e2 = Cube.EDGE_SLOTS[5];
        swap(swapEdges, e1[0], e2[0]);
        swap(swapEdges, e1[1], e2[1]);
        String swapped = new String(swapEdges);
        String problem = CubeValidator.findProblem(swapped);
        assertNotNull(problem);

        // mirror a corner (swap two of its stickers)
        char[] mirror = scrambled.toCharArray();
        swap(mirror, c[1], c[2]);
        assertNotNull(CubeValidator.findProblem(new String(mirror)));

        // duplicate centres
        char[] centres = SOLVED.toCharArray();
        swap(centres, 0, 13); // F centre becomes W: two white centres
        assertTrue(CubeValidator.findProblem(new String(centres)).contains("centre"));
    }

    @Test
    void replayJsonHasEveryStep() {
        String s = run(SOLVED, "R U");
        String json = ReplayBuilder.buildReplayJson(s, Move.parseSequence("U' R'"));
        assertTrue(json.startsWith("{\"steps\": [{\"step_number\": 0, \"move\": null, \"instruction\": \"Starting position\""));
        assertTrue(json.contains("\"move\": \"U'\", \"instruction\": \"Rotate the Up face counter-clockwise\""));
        assertTrue(json.contains("\"step_number\": 2"));
        assertTrue(json.endsWith("\"D\": [\"Y\", \"Y\", \"Y\", \"Y\", \"Y\", \"Y\", \"Y\", \"Y\", \"Y\"]}}]}"));
    }

    // ───────── helpers ─────────

    static String randomScramble(Random rnd, int length) {
        Move[] all = Move.values();
        List<Move> moves = new ArrayList<>();
        for (int i = 0; i < length; i++) moves.add(all[rnd.nextInt(all.length)]);
        return Cube.apply(SOLVED, moves);
    }

    private static void swap(char[] a, int i, int j) {
        char t = a[i];
        a[i] = a[j];
        a[j] = t;
    }

}
