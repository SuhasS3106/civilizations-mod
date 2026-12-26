import math
import subprocess
import sys
from pathlib import Path
from types import SimpleNamespace

TOOL = Path("E:/mc-blocksmith/src")
BLENDER = "D:/blender5.1/blender.exe"
PROJECT = Path(__file__).resolve().parent
OUT = PROJECT.parent / "docs/superpowers/mockups/2026-12-26-models"
TILE = (620, 430)
VIEWS = (("FRONT", (-0.75, 0.42, 1.0)), ("SIDE", (-1.0, 0.12, 0.0)), ("BACK", (-0.8, 0.5, -1.0)))


def render_inside(sheet, names):
    sys.path.insert(0, str(TOOL))
    import bpy
    from blocksmith.blender import block_sheet, entity_sheet, entity_view, lighting, render
    from blocksmith.blender.runner import clear_scene, ensure_registered
    from blocksmith.core.authoring.project import Project
    from blocksmith.core.authoring.sheet import Tile, compose_sheet
    from blocksmith.core.geometry.entity_model import entity_bounds
    from blocksmith.core.vanilla.png import decode_png, encode_png
    from mathutils import Vector

    clear_scene()
    ensure_registered()
    scene = bpy.context.scene
    project = Project.load(PROJECT)
    tiles, notes = [], []
    OUT.mkdir(parents=True, exist_ok=True)
    for name in names:
        subject = entity_sheet.project_subject(project, f"civilizations:{name}")
        entity_view.clear_entities()
        entity_view.build_entity(subject.entity, subject.texture)
        low, high = entity_bounds(subject.entity)
        size = [high[axis] - low[axis] for axis in range(3)]
        block_sheet.add_standin((high[0] + 0.7, (low[1] + high[1]) / 2))
        centre = Vector([(low[axis] + high[axis]) / 2 for axis in range(3)])
        for caption, (x, up, z) in VIEWS:
            lighting.apply_preset(scene, "day")
            render.configure_output(scene)
            scene.render.resolution_x, scene.render.resolution_y = TILE
            camera = render.camera_object(scene)
            scene.camera = camera
            data = camera.data
            data.type, data.lens, data.sensor_width = "PERSP", 60, 36
            data.clip_start, data.clip_end = 0.1, 5000
            direction = Vector((x, -z, up)).normalized()
            camera.rotation_mode = "QUATERNION"
            camera.rotation_quaternion = direction.to_track_quat("Z", "Y")
            distance = fitted(direction, size, TILE[0] / TILE[1])
            camera.location = centre + direction * distance
            path = OUT / f"tile_{name}_{caption}.png"
            scene.render.filepath = str(path)
            bpy.ops.render.render(write_still=True)
            tiles.append(Tile(f"{name} {caption}".upper().replace("_", " "), decode_png(path.read_bytes())))
            path.unlink()
        block_sheet.clear_standin()
        wide, long, tall = (round(value, 1) for value in size)
        notes.append(f"{name.upper()}: CUBES {entity_sheet.cube_count(subject.entity)}, {wide} X {long} X {tall} BLOCKS")
    image = compose_sheet(sheet, tiles, [], columns=3, notes=notes)
    (OUT / f"{sheet}.png").write_bytes(encode_png(image))


def fitted(direction, size, aspect):
    right = direction.cross((0, 0, 1)).normalized()
    above = right.cross(direction)
    half = [value / 2 for value in size]
    wide, tall, deep = (sum(abs(axis[i]) * half[i] for i in range(3)) for axis in (right, above, direction))
    slope = 36 / 2 / 60
    return max(wide / slope, tall / slope * aspect) * 1.02 + deep * 0.8


def main():
    if "--" in sys.argv:
        sheet, *names = sys.argv[sys.argv.index("--") + 1 :]
        render_inside(sheet, names)
        return 0
    command = [BLENDER, "-b", "--factory-startup", "--python-exit-code", "1", "-P", __file__, "--", *sys.argv[1:]]
    return subprocess.run(command, check=False, stdout=subprocess.DEVNULL).returncode


if __name__ == "__main__":
    raise SystemExit(main())
