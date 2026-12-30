package com.rubiks.solver.web;

import com.rubiks.solver.cube.Cube;
import com.rubiks.solver.cube.Move;
import com.rubiks.solver.cube.ReplayBuilder;
import com.rubiks.solver.cube.TwoPhaseSolver;
import com.rubiks.solver.model.CubeSolve;
import com.rubiks.solver.model.CubeSolveRepository;
import jakarta.servlet.http.HttpServletResponse;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/** Cube input, solving, history and builder pages. */
@Controller
public class SolverController {

    private static final Logger log = LoggerFactory.getLogger(SolverController.class);

    private static final Map<String, Character> FACE_NAMES_FULL = new LinkedHashMap<>();

    static {
        FACE_NAMES_FULL.put("Top", 'U');
        FACE_NAMES_FULL.put("Front", 'F');
        FACE_NAMES_FULL.put("Right", 'R');
        FACE_NAMES_FULL.put("Back", 'B');
        FACE_NAMES_FULL.put("Left", 'L');
        FACE_NAMES_FULL.put("Bottom", 'D');
    }

    private final CubeSolveRepository repository;

    public SolverController(CubeSolveRepository repository) {
        this.repository = repository;
    }

    @GetMapping({"/solve", "/solve/"})
    public String inputCube(Model model) {
        model.addAttribute("form", CubeInputForm.empty());
        return "solver/input_cube";
    }

    @PostMapping({"/solve", "/solve/"})
    public String submitCube(@RequestParam(name = "cube_state", required = false) String cubeState,
                             @RequestParam(name = "source", required = false) String source,
                             Model model) {
        CubeInputForm form = CubeInputForm.bind(cubeState);
        if (!form.isValid()) {
            if ("build".equals(source)) {
                // Send the user back to the builder with their stickers still painted.
                model.addAttribute("buildState", form.getValue());
                model.addAttribute("buildError", form.getErrors().get(0));
                return "solver/build_cube";
            }
            model.addAttribute("form", form);
            return "solver/input_cube";
        }
        CubeSolve solve = repository.save(new CubeSolve(form.getCleanedValue()));
        return "redirect:/solve/result/" + solve.getId() + "/";
    }

    @GetMapping({"/history", "/history/"})
    public String history(Model model) {
        List<CubeSolve> solves = repository.findAllByOrderByCreatedAtDescIdDesc();
        model.addAttribute("solves", solves);
        model.addAttribute("totalCount", solves.size());
        return "solver/history";
    }

    @GetMapping({"/solve/result/{pk}", "/solve/result/{pk}/"})
    public String solveResult(@PathVariable String pk, Model model, HttpServletResponse response) {
        Optional<CubeSolve> found = parseId(pk).flatMap(repository::findById);
        if (found.isEmpty()) {
            response.setStatus(HttpServletResponse.SC_NOT_FOUND);
            return "solver/not_found";
        }
        CubeSolve cubeSolve = found.get();

        if (CubeSolve.STATUS_PENDING.equals(cubeSolve.getStatus())) {
            long start = System.nanoTime();
            TwoPhaseSolver.Result result = TwoPhaseSolver.solve(cubeSolve.getCubeState());
            double elapsedMs = (System.nanoTime() - start) / 1_000_000.0;

            if (result != null) {
                cubeSolve.setStatus(CubeSolve.STATUS_SOLVED);
                cubeSolve.setSolutionMoves(Move.format(result.moves()));
                cubeSolve.setMovesCount(result.moves().size());
                log.info("Solve #{}: full cube in {} moves, {} IDA* nodes, {} ms",
                        cubeSolve.getId(), result.moves().size(), result.nodesExpanded(), String.format("%.2f", elapsedMs));
            } else {
                cubeSolve.setStatus(CubeSolve.STATUS_FAILED);
            }
            cubeSolve.setSolveTimeMs((int) Math.round(elapsedMs));
            repository.save(cubeSolve);
        }

        Map<String, String> faceBreakdown = new LinkedHashMap<>();
        FACE_NAMES_FULL.forEach((name, face) -> faceBreakdown.put(name, Cube.face(cubeSolve.getCubeState(), face)));

        String replayJson = null;
        if (CubeSolve.STATUS_SOLVED.equals(cubeSolve.getStatus())) {
            replayJson = ReplayBuilder.buildReplayJson(cubeSolve.getCubeState(),
                    Move.parseSequence(cubeSolve.getSolutionMoves()));
        }

        model.addAttribute("cubeSolve", cubeSolve);
        model.addAttribute("faceBreakdown", faceBreakdown);
        model.addAttribute("replayJson", replayJson);
        return "solver/solve_result";
    }

    @GetMapping({"/build", "/build/"})
    public String buildCube() {
        return "solver/build_cube";
    }

    private static Optional<Long> parseId(String pk) {
        try {
            return Optional.of(Long.parseLong(pk));
        } catch (NumberFormatException e) {
            return Optional.empty();
        }
    }
}
