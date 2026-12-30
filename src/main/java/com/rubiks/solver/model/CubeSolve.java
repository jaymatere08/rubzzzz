package com.rubiks.solver.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.PrePersist;
import jakarta.persistence.Table;

import java.time.Instant;
import java.time.ZoneOffset;
import java.time.ZonedDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Locale;

/** One solve attempt and its result. */
@Entity
@Table(name = "cube_solve")
public class CubeSolve {

    public static final String STATUS_PENDING = "pending";
    public static final String STATUS_SOLVED = "solved";
    public static final String STATUS_FAILED = "failed";

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    /** 54-character string representing cube state. */
    @Column(name = "cube_state", length = 54, nullable = false)
    private String cubeState;

    @Column(length = 10, nullable = false)
    private String status = STATUS_PENDING;

    /** Space-separated move sequence e.g. R U R' U'. */
    @Column(name = "solution_moves", columnDefinition = "TEXT", nullable = false)
    private String solutionMoves = "";

    @Column(name = "moves_count", nullable = false)
    private int movesCount;

    @Column(name = "solve_time_ms", nullable = false)
    private int solveTimeMs;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    /** Optional notes about this solve attempt. */
    @Column(columnDefinition = "TEXT", nullable = false)
    private String notes = "";

    protected CubeSolve() {
    }

    public CubeSolve(String cubeState) {
        this.cubeState = cubeState;
    }

    @PrePersist
    void onCreate() {
        if (createdAt == null) createdAt = Instant.now();
    }

    public Long getId() {
        return id;
    }

    public String getCubeState() {
        return cubeState;
    }

    public String getStatus() {
        return status;
    }

    public void setStatus(String status) {
        this.status = status;
    }

    public String getSolutionMoves() {
        return solutionMoves;
    }

    public void setSolutionMoves(String solutionMoves) {
        this.solutionMoves = solutionMoves;
    }

    public int getMovesCount() {
        return movesCount;
    }

    public void setMovesCount(int movesCount) {
        this.movesCount = movesCount;
    }

    public int getSolveTimeMs() {
        return solveTimeMs;
    }

    public void setSolveTimeMs(int solveTimeMs) {
        this.solveTimeMs = solveTimeMs;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    /** Creation time in UTC. */
    public ZonedDateTime getCreatedAtUtc() {
        return createdAt.atZone(ZoneOffset.UTC);
    }

    /** e.g. "Jun 17, 2026". */
    public String getCreatedDateShort() {
        return SHORT_DATE.format(getCreatedAtUtc());
    }

    /** e.g. "June 17, 2026 at 10:29". */
    public String getCreatedDateLong() {
        return LONG_DATE.format(getCreatedAtUtc());
    }

    private static final DateTimeFormatter SHORT_DATE = DateTimeFormatter.ofPattern("MMM d, yyyy", Locale.US);
    private static final DateTimeFormatter LONG_DATE = DateTimeFormatter.ofPattern("MMMM d, yyyy 'at' HH:mm", Locale.US);

    public String getNotes() {
        return notes;
    }

    public void setNotes(String notes) {
        this.notes = notes;
    }

    public String[] getSolutionMoveList() {
        String trimmed = solutionMoves.trim();
        return trimmed.isEmpty() ? new String[0] : trimmed.split("\\s+");
    }

    /** Status with a capital first letter, e.g. "Solved". */
    public String getStatusTitle() {
        return status.isEmpty() ? status : Character.toUpperCase(status.charAt(0)) + status.substring(1);
    }
}
