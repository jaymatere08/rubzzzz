package com.rubiks.solver.web;

import com.rubiks.solver.cube.Cube;
import com.rubiks.solver.cube.Move;
import com.rubiks.solver.cube.Scrambler;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** Small JSON endpoints used by the Build page. */
@RestController
public class CubeApiController {

    /** Runs the same checks as the solve form, so the Build page can show problems right away. */
    @PostMapping("/api/validate")
    public Map<String, Object> validate(@RequestParam(name = "cube_state", required = false) String cubeState) {
        CubeInputForm form = CubeInputForm.bind(cubeState);
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("valid", form.isValid());
        body.put("message", form.isValid() ? null : form.getErrors().get(0));
        return body;
    }

    /** A random 25-move scramble and the cube state it produces. */
    @GetMapping("/api/scramble")
    public Map<String, Object> scramble() {
        List<Move> moves = Scrambler.randomMoves();
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("moves", Move.format(moves));
        body.put("state", Cube.apply(Cube.SOLVED, moves));
        return body;
    }
}
