# Circuit Training (Round-based) Logic for Workout Plans

Implement "Circuit Training" logic where all exercises in a plan are completed one after another in a round, and then the entire round is repeated, instead of completing all sets of one exercise before moving to the next.

## Proposed Changes

### [Workout UI Component]

#### [MODIFY] [WorkoutViewModel.kt](file:///C:/Users/miamo/AndroidStudioProjects/Core5/app/src/main/java/com/miamo/core5/ui/WorkoutViewModel.kt)

- Change `totalRounds` from `val` to `var` and update it when a plan is started based on the maximum number of sets in the plan.
- Update `handlePlanNextStep` to implement circuit-based progression:
    - Move to the next exercise in the plan that has sets remaining for the current round.
    - If no more exercises in the current round, increment `currentRound` and return to the first exercise.
- Update `setupExerciseFromPlan` to set `currentSet` to the current `currentRound`.
- Add a helper `calculatePlanProgress` to provide accurate progress across all sets in a circuit-style workout.

## Verification Plan

### Automated Tests
- Build the project to ensure no regression in `WorkoutViewModel`.

### Manual Verification
- Start a workout plan with multiple exercises and multiple sets (e.g., Ex A: 2 sets, Ex B: 2 sets).
- Verify that after finishing a set of Ex A, the app moves to Ex B (Round 1).
- Verify that after finishing a set of Ex B, the app returns to Ex A (Round 2).
- Verify that the progress bar correctly reflects the overall progress through all sets.
- Verify that "Round X" and "Set X" are correctly displayed in the UI.
