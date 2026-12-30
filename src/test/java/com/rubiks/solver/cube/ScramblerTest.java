package com.rubiks.solver.cube;

import com.rubiks.solver.web.CubeInputForm;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Random;

import static org.junit.jupiter.api.Assertions.*;

class ScramblerTest {

    @Test
    void scramblesHaveNoWastedMovesAndAlwaysPassValidation() {
        Random rnd = new Random(3);
        for (int i = 0; i < 300; i++) {
            List<Move> moves = Scrambler.randomMoves(Scrambler.DEFAULT_LENGTH, rnd);
            assertEquals(25, moves.size());
            for (int k = 1; k < moves.size(); k++) {
                assertNotEquals(moves.get(k - 1).face(), moves.get(k).face());
                if (k >= 2) {
                    assertFalse(moves.get(k).axis() == moves.get(k - 1).axis()
                            && moves.get(k).axis() == moves.get(k - 2).axis());
                }
            }
            String state = Cube.apply(Cube.SOLVED, moves);
            assertTrue(CubeInputForm.bind(state).isValid(), state);
        }
    }

    @Test
    void oneColourEverywhereIsRejected() {
        CubeInputForm form = CubeInputForm.bind("W".repeat(54));
        assertFalse(form.isValid());
        assertTrue(form.getErrors().get(0).startsWith("Each color must appear exactly 9 times"));
    }
}
