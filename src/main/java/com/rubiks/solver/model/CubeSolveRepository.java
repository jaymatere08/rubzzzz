package com.rubiks.solver.model;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface CubeSolveRepository extends JpaRepository<CubeSolve, Long> {

    /** Newest first. */
    List<CubeSolve> findAllByOrderByCreatedAtDescIdDesc();
}
