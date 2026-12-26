import json
import math
import subprocess
import sys
from pathlib import Path

BLENDER = "D:/blender5.1/blender.exe"
ROOT = Path(__file__).resolve().parents[2]
ASSETS = ROOT / "src/main/resources/assets/civilizations"
OUT = ROOT / "docs/superpowers/mockups/2026-12-26-models"
TILE = (760, 420)
WOOD = (0x58 / 255, 0x3F / 255, 0x2A / 255)
CORNERS = {
    "north": ((1, 1, 0), (0, 1, 0), (0, 0, 0), (1, 0, 0)),
    "south": ((0, 1, 1), (1, 1, 1), (1, 0, 1), (0, 0, 1)),
    "east": ((1, 1, 1), (1, 1, 0), (1, 0, 0), (1, 0, 1)),
    "west": ((0, 1, 0), (0, 1, 1), (0, 0, 1), (0, 0, 0)),
    "up": ((0, 1, 0), (1, 1, 0), (1, 1, 1), (0, 1, 1)),
    "down": ((0, 0, 1), (1, 0, 1), (1, 0, 0), (0, 0, 0)),
}


def turned(point, rotation):
    if not rotation:
        return point
    first, second = {"x": (1, 2), "y": (2, 0), "z": (0, 1)}[rotation["axis"]]
    angle = math.radians(rotation["angle"])
    moved = [value - origin for value, origin in zip(point, rotation["origin"])]
    a, b = moved[first], moved[second]
    moved[first] = a * math.cos(angle) - b * math.sin(angle)
    moved[second] = a * math.sin(angle) + b * math.cos(angle)
    return [value + origin for value, origin in zip(moved, rotation["origin"])]


def render_inside(names):
    import bpy
    from mathutils import Vector

    textures = json.loads((ASSETS / "models/item/musket.json").read_text())["textures"]
    scene = bpy.context.scene

    def material(key, tinted):
        name = f"{key}_{tinted}"
        if name in bpy.data.materials:
            return bpy.data.materials[name]
        made = bpy.data.materials.new(name)
        made.use_nodes = True
        nodes, links = made.node_tree.nodes, made.node_tree.links
        shader = nodes["Principled BSDF"]
        shader.inputs["Roughness"].default_value = 0.75
        image = nodes.new("ShaderNodeTexImage")
        image.image = bpy.data.images.load(str(ASSETS / "textures" / (textures[key].split(":")[1] + ".png")))
        image.interpolation = "Closest"
        output = image.outputs["Color"]
        if tinted == 0:
            tint = nodes.new("ShaderNodeVectorMath")
            tint.operation = "MULTIPLY"
            tint.inputs[1].default_value = [channel ** 2.2 for channel in WOOD]
            links.new(output, tint.inputs[0])
            output = tint.outputs[0]
        links.new(output, shader.inputs["Base Color"])
        return made

    def build(name):
        for thing in [thing for thing in bpy.data.objects if thing.type == "MESH"]:
            bpy.data.objects.remove(thing)
        points, faces, uvs, materials, slots = [], [], [], [], []
        for element in json.loads((ASSETS / f"models/item/{name}.json").read_text())["elements"]:
            ends = (element["from"], element["to"])
            for side, face in element["faces"].items():
                start = len(points)
                for corner in CORNERS[side]:
                    x, y, z = turned([ends[corner[axis]][axis] for axis in range(3)], element.get("rotation"))
                    points.append((x, -z, y))
                faces.append(tuple(range(start + 3, start - 1, -1)))
                left, top, right, bottom = face["uv"]
                square = [(left, top), (right, top), (right, bottom), (left, bottom)]
                turn = face.get("rotation", 0) // 90
                square = square[-turn:] + square[:-turn] if turn else square
                uvs.extend((u / 16, 1 - v / 16) for u, v in reversed(square))
                kind = material(face["texture"][1:], face.get("tintindex"))
                if kind not in materials:
                    materials.append(kind)
                slots.append(materials.index(kind))
        mesh = bpy.data.meshes.new(name)
        mesh.from_pydata(points, [], faces)
        layer = mesh.uv_layers.new()
        for loop, uv in zip(layer.data, uvs):
            loop.uv = uv
        for kind in materials:
            mesh.materials.append(kind)
        for polygon, slot in zip(mesh.polygons, slots):
            polygon.material_index = slot
        scene.collection.objects.link(bpy.data.objects.new(name, mesh))
        low = Vector([min(point[axis] for point in points) for axis in range(3)])
        high = Vector([max(point[axis] for point in points) for axis in range(3)])
        return (low + high) / 2, (high - low).length

    for thing in list(bpy.data.objects):
        bpy.data.objects.remove(thing)
    world = scene.world or bpy.data.worlds.new("sky")
    scene.world = world
    world.use_nodes = True
    world.node_tree.nodes["Background"].inputs[0].default_value = (0.55, 0.65, 0.78, 1)
    sun = bpy.data.objects.new("sun", bpy.data.lights.new("sun", "SUN"))
    sun.data.energy = 3
    sun.rotation_euler = (0.7, 0.35, 0.9)
    scene.collection.objects.link(sun)
    camera = bpy.data.objects.new("camera", bpy.data.cameras.new("camera"))
    camera.data.clip_end = 1000
    camera.data.lens = 70
    scene.collection.objects.link(camera)
    scene.camera = camera
    scene.view_settings.view_transform = "Standard"
    scene.render.resolution_x, scene.render.resolution_y = TILE
    for name in names:
        centre, size = build(name)
        for index, direction in enumerate(((1, 0.35, 0.3), (-0.75, 0.8, 0.5))):
            view = Vector(direction).normalized()
            camera.location = centre + view * size * 2.05
            camera.rotation_mode = "QUATERNION"
            camera.rotation_quaternion = view.to_track_quat("Z", "Y")
            scene.render.filepath = str(OUT / f"gun_{name}_{index}.png")
            bpy.ops.render.render(write_still=True)


def compose(names, sheet):
    from PIL import Image, ImageDraw

    page = Image.new("RGB", (TILE[0] * 2, TILE[1] * len(names)))
    for row, name in enumerate(names):
        for column in range(2):
            path = OUT / f"gun_{name}_{column}.png"
            page.paste(Image.open(path).convert("RGB"), (column * TILE[0], row * TILE[1]))
            path.unlink()
        ImageDraw.Draw(page).text((10, row * TILE[1] + 8), name.replace("_", " ").upper(), fill=0)
    page.save(OUT / f"{sheet}.png")


if __name__ == "__main__":
    if "--" in sys.argv:
        render_inside(sys.argv[sys.argv.index("--") + 1:])
    else:
        target, *chosen = sys.argv[1:]
        OUT.mkdir(parents=True, exist_ok=True)
        subprocess.run([BLENDER, "-b", "--factory-startup", "-P", __file__, "--", *chosen], check=True,
                       stdout=subprocess.DEVNULL)
        compose(chosen, target)
