# Rubik's Cube Solver — Spring Boot

A web app that solves any Rubik's cube and replays the solution move by move on an
interactive 3D cube. Built with Java, Spring Boot and Thymeleaf.

## Run

```powershell
.\mvnw.cmd spring-boot:run
```

Then open http://localhost:8080/. Solve history is stored in `data/rubiks.mv.db` (H2).

Tests (move model, cube validation, solver correctness and speed):

```powershell
.\mvnw.cmd test
```

## How it solves

- **Cube model** (`cube/Cube.java`): every sticker has a 3D position and normal; each face
  turn is computed as a real 90° rotation, so all 18 moves are physically correct.
- **Validation** (`cube/CubeValidator.java`): rejects cubes that can't exist — wrong pieces,
  mirror-image corners, a flipped edge, a twisted corner, or two swapped pieces.
- **Solver** (`cube/TwoPhaseSolver.java`, `cube/CubieCube.java`): solves the whole cube
  with Kociemba's two-phase method. Phase 1 uses IDA* to reach the subgroup
  ⟨U, D, R2, L2, F2, B2⟩; phase 2 uses IDA* to finish inside it. Both use exact
  pattern databases as their heuristics. The search keeps improving for up to 500 ms
  after the first solution: about 20 moves on average for a random cube, and the shortest
  solution for short scrambles. Every answer is replayed on the sticker model and
  checked before it is saved.
