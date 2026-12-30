package com.rubiks.solver.cube;

import java.util.List;

/**
 * Builds the replay JSON consumed by the solve-result page. The structure is:
 * <pre>{"steps": [{"step_number": 0, "move": null, "instruction": "Starting position",
 *               "state": {"U": [...], "F": [...], ...}}, ...]}</pre>
 */
public final class ReplayBuilder {

    private ReplayBuilder() {
    }

    public static String buildReplayJson(String startState, List<Move> moves) {
        StringBuilder json = new StringBuilder("{\"steps\": [");
        char[] state = startState.toCharArray();
        for (int i = 0; i <= moves.size(); i++) {
            if (i > 0) {
                state = Cube.apply(state, moves.get(i - 1));
                json.append(", ");
            }
            Move move = i == 0 ? null : moves.get(i - 1);
            json.append("{\"step_number\": ").append(i)
                    .append(", \"move\": ").append(move == null ? "null" : quote(move.notation()))
                    .append(", \"instruction\": ").append(quote(move == null ? "Starting position" : move.instruction()))
                    .append(", \"state\": {");
            for (int f = 0; f < 6; f++) {
                if (f > 0) json.append(", ");
                json.append('"').append(Cube.FACE_ORDER.charAt(f)).append("\": [");
                for (int k = 0; k < 9; k++) {
                    if (k > 0) json.append(", ");
                    json.append('"').append(state[f * 9 + k]).append('"');
                }
                json.append(']');
            }
            json.append("}}");
        }
        return json.append("]}").toString();
    }

    /** JSON string literal, also escaping characters that could close a script tag. */
    private static String quote(String s) {
        StringBuilder sb = new StringBuilder("\"");
        for (char c : s.toCharArray()) {
            switch (c) {
                case '"' -> sb.append("\\\"");
                case '\\' -> sb.append("\\\\");
                case '<' -> sb.append("\\u003c");
                case '>' -> sb.append("\\u003e");
                case '&' -> sb.append("\\u0026");
                default -> sb.append(c);
            }
        }
        return sb.append('"').toString();
    }
}
