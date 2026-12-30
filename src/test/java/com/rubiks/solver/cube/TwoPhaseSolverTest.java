package com.rubiks.solver.cube;

import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

import static org.junit.jupiter.api.Assertions.*;

class TwoPhaseSolverTest {

    @Test
    void cubieModelMatchesStickerModel() {
        Random rnd = new Random(7);
        Move[] all = Move.values();
        for (int trial = 0; trial < 300; trial++) {
            List<Move> moves = new ArrayList<>();
            for (int i = 0; i < 25; i++) moves.add(all[rnd.nextInt(all.length)]);
            CubieCube byCubies = new CubieCube();
            for (Move m : moves) byCubies.apply(m);
            CubieCube bySticker = CubieCube.fromFacelets(Cube.apply(Cube.SOLVED, moves));
            assertArrayEquals(bySticker.cp, byCubies.cp);
            assertArrayEquals(bySticker.co, byCubies.co);
            assertArrayEquals(bySticker.ep, byCubies.ep);
            assertArrayEquals(bySticker.eo, byCubies.eo);
        }
    }

    @Test
    void phase2MovesKeepTheCubeInG1() {
        for (Move m : new Move[]{Move.U, Move.D_PRIME, Move.R2, Move.L2, Move.F2, Move.B2}) {
            CubieCube c = new CubieCube();
            c.apply(m);
            assertEquals(0, c.twist(), m.notation());
            assertEquals(0, c.flip(), m.notation());
            assertEquals(new CubieCube().slice(), c.slice(), m.notation());
        }
        CubieCube f = new CubieCube();
        f.apply(Move.F);
        assertNotEquals(0, f.flip());
        CubieCube r = new CubieCube();
        r.apply(Move.R);
        assertNotEquals(0, r.twist());
    }

    @Test
    void coordinatesRoundTrip() {
        CubieCube c = new CubieCube();
        for (int i = 0; i < 2187; i++) { c.setTwist(i); assertEquals(i, c.twist()); }
        for (int i = 0; i < 2048; i++) { c.setFlip(i); assertEquals(i, c.flip()); }
        for (int i = 0; i < 495; i++) { c.setSlice(i); assertEquals(i, c.slice()); }
        for (int i = 0; i < 40320; i += 7) { c.setCornerPerm(i); assertEquals(i, c.cornerPerm()); }
        c = new CubieCube();
        for (int i = 0; i < 24; i++) { c.setSlicePerm(i); assertEquals(i, c.slicePerm()); }
    }

    @Test
    void solvedCubeNeedsNoMoves() {
        assertEquals(0, TwoPhaseSolver.solve(Cube.SOLVED).moves().size());
    }

    @Test
    void shortScramblesGetShortSolutions() {
        String s = Cube.apply(Cube.SOLVED, Move.parseSequence("R U F'"));
        assertTrue(TwoPhaseSolver.solve(s).moves().size() <= 3);
        String g1 = Cube.apply(Cube.SOLVED, Move.parseSequence("U R2 D' F2"));
        assertTrue(TwoPhaseSolver.solve(g1).moves().size() <= 4);
    }

    @Test
    void superflipIsSolved() {
        String superflip = Cube.apply(Cube.SOLVED,
                Move.parseSequence("U R2 F B R B2 R U2 L B2 R U' D' R2 F R' L B2 U2 F2"));
        TwoPhaseSolver.Result r = TwoPhaseSolver.solve(superflip);
        assertTrue(TwoPhaseSolver.isSolved(Cube.apply(superflip, r.moves())));
        System.out.println("superflip: " + r.moves().size() + " moves");
    }

    @Test
    void solvesRandomCubesCorrectly() {
        TwoPhaseSolver.warmUp();
        Random rnd = new Random(2026);
        int n = 100, total = 0, max = 0;
        long worstMs = 0, totalMs = 0;
        for (int i = 0; i < n; i++) {
            String s = CubeTest.randomScramble(rnd, 40);
            long t0 = System.nanoTime();
            TwoPhaseSolver.Result r = TwoPhaseSolver.solve(s);
            long ms = (System.nanoTime() - t0) / 1_000_000;
            assertNotNull(r);
            assertTrue(TwoPhaseSolver.isSolved(Cube.apply(s, r.moves())));
            total += r.moves().size();
            max = Math.max(max, r.moves().size());
            totalMs += ms;
            worstMs = Math.max(worstMs, ms);
        }
        System.out.printf("random cubes: avg %.2f moves, max %d, avg %d ms, worst %d ms%n",
                (double) total / n, max, totalMs / n, worstMs);
        assertTrue(max <= 24);
    }

    @Test
    void solvesCubeHeldInAnyOrientation() {
        String whiteFront = "RRRRRRRRR" + "WWWWWWWWW" + "BBBBBBBBB" + "YYYYYYYYY" + "GGGGGGGGG" + "OOOOOOOOO";
        String s = Cube.apply(whiteFront, Move.parseSequence("R U F' L D2 B R' U2 F L'"));
        TwoPhaseSolver.Result r = TwoPhaseSolver.solve(s);
        assertTrue(TwoPhaseSolver.isSolved(Cube.apply(s, r.moves())));
    }
}
