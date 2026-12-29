# Vehicle Editor Implementation Plan

**Goal:** Edit the models, collision boxes and seats of the vehicles in Blender, and save them into the mod.

**Architecture:** The pure logic is in `blocksmith.core` and has unit tests. The Blender layer only builds objects and reads them back. The scripts of the mod read a list of hand edits.

**Tech Stack:** Python 3.13, Blender 5.1, Java 25, Fabric, JUnit.

**Spec:** `docs/superpowers/specs/2026-12-29-vehicle-editor-design.md`

## Global Constraints

- No comments in code. No commits until the user asks.
- `blocksmith.core` does not import `bpy` and has no other dependencies.
- Do not change `operators.py`, `panels.py` or `test_blender_scripts.py` of the add-on. They have changes of another person.
- Tests write only to copies of the mod data.

## Review Focus

- The user turns a box in object mode, saves, and turns it again: the number of bones must not increase each time.
- The user changes a box in edit mode: it stays correct if it is still a box, and gives a clear message if it is not.
- The texture has no free place: the texture grows and the other boxes keep their paint.
- The user deletes a bone with the normal delete key of Blender: its boxes must not disappear without a message.
- `gun_places.py` fails after a model change: all files go back.

## Tasks

- [x] **1. `core/geometry/z_fighting.py`** gives `find_fights(entity) -> list[Fight]`. Tests: two boxes with a common top plane, boxes that only touch, a hidden overlap, turned bones.
- [x] **2. `core/authoring/repaint.py`** gives `repaint(entity, image, changes) -> Image`. Tests: the paint of each face stretches, other pixels stay, the texture grows.
- [x] **3. `core/formats/civ_vehicle.py`** gives `VehicleFiles`, `Vehicle`, `Box`, `Seat`, `warnings`, `save`. Tests: no change writes no file, each part writes only its files, line endings, rollback, hand edit list.
- [x] **4. `blender/vehicle_view.py`, `vehicle_read.py`, `vehicle_ui.py`**. Test: a headless script opens each vehicle and reads it back without a change, then edits a tank and a cruiser in a copy.
- [x] **5. `blocksmith/kit/hand_edits.py`** in the mod, used by `craft.py`, `seat_places.py`, `solid_places.py`. Test: `blocksmith/tests/test_hand_edits.py`. ADR 0117.
- [x] **6. `SeatPose`** in the client: `SeatTurn` (pure, with a unit test) and `SeatPoseMixin`.
- [x] **7. Checks, guide** in `docs/vehicle-editor-guide.md`, renders of a tank and a cruiser.
