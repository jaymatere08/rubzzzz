package com.rubiks.solver;

import com.rubiks.solver.cube.TwoPhaseSolver;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Component;

/** Builds the solver's move tables and pattern databases at startup, so the first solve is fast. */
@Component
public class SolverWarmUp {

    private static final Logger log = LoggerFactory.getLogger(SolverWarmUp.class);

    @EventListener(ApplicationReadyEvent.class)
    public void warmUp() {
        long start = System.nanoTime();
        TwoPhaseSolver.warmUp();
        log.info("Two-phase IDA* tables ready in {} ms", (System.nanoTime() - start) / 1_000_000);
    }
}
