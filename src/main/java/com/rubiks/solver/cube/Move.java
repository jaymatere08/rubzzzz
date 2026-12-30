package com.rubiks.solver.cube;

import java.util.ArrayList;
import java.util.List;

/** The 18 face turns in standard Singmaster notation. */
public enum Move {
    U("U", 'U', 1), U_PRIME("U'", 'U', 3), U2("U2", 'U', 2),
    D("D", 'D', 1), D_PRIME("D'", 'D', 3), D2("D2", 'D', 2),
    F("F", 'F', 1), F_PRIME("F'", 'F', 3), F2("F2", 'F', 2),
    B("B", 'B', 1), B_PRIME("B'", 'B', 3), B2("B2", 'B', 2),
    L("L", 'L', 1), L_PRIME("L'", 'L', 3), L2("L2", 'L', 2),
    R("R", 'R', 1), R_PRIME("R'", 'R', 3), R2("R2", 'R', 2);

    public static final int COUNT = 18;

    private final String notation;
    private final char face;
    private final int quarterTurns;

    Move(String notation, char face, int quarterTurns) {
        this.notation = notation;
        this.face = face;
        this.quarterTurns = quarterTurns;
    }

    public String notation() {
        return notation;
    }

    public char face() {
        return face;
    }

    public int quarterTurns() {
        return quarterTurns;
    }

    /** Axis id: 0 = U/D, 1 = F/B, 2 = L/R. */
    public int axis() {
        return switch (face) {
            case 'U', 'D' -> 0;
            case 'F', 'B' -> 1;
            default -> 2;
        };
    }

    public String faceName() {
        return switch (face) {
            case 'U' -> "Up";
            case 'D' -> "Down";
            case 'F' -> "Front";
            case 'B' -> "Back";
            case 'L' -> "Left";
            default -> "Right";
        };
    }

    public String direction() {
        return switch (quarterTurns) {
            case 1 -> "clockwise";
            case 3 -> "counter-clockwise";
            default -> "180°";
        };
    }

    public String instruction() {
        return "Rotate the " + faceName() + " face " + direction();
    }

    public Move inverse() {
        return of(face, 4 - quarterTurns);
    }

    public static Move of(char face, int quarterTurns) {
        for (Move m : values()) {
            if (m.face == face && m.quarterTurns == quarterTurns) return m;
        }
        throw new IllegalArgumentException("No move " + face + quarterTurns);
    }

    public static Move parse(String notation) {
        for (Move m : values()) {
            if (m.notation.equals(notation)) return m;
        }
        throw new IllegalArgumentException("Unknown move: " + notation);
    }

    /** Parses a space-separated move sequence such as "R U R' U'". */
    public static List<Move> parseSequence(String text) {
        List<Move> moves = new ArrayList<>();
        if (text == null) return moves;
        for (String token : text.trim().split("\\s+")) {
            if (!token.isEmpty()) moves.add(parse(token));
        }
        return moves;
    }

    public static String format(List<Move> moves) {
        StringBuilder sb = new StringBuilder();
        for (Move m : moves) {
            if (!sb.isEmpty()) sb.append(' ');
            sb.append(m.notation);
        }
        return sb.toString();
    }
}
