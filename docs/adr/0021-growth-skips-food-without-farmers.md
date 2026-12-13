# 0021 Growth skips the food need without farmers

## Context

Growth builds a field when the village has a food need. If no citizen can be a farmer, a new field gives no food. The need then stays, and the village orders one field after the other until the treasury is at the reserve.

## Decision

The FOOD need exists only when at least one citizen is a living adult and is not a trader. A trader keeps the trader job, so it cannot farm. The BEDS and STORAGE needs are not changed.

## Consequences

- A village with only children, dead citizens or traders builds no field by growth.
- When an adult citizen is born or arrives, the FOOD need can return at the next daily step.
- A player can still order a field by hand.
