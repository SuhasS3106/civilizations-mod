import json
import math
import subprocess
import sys
import tempfile
from pathlib import Path

BLENDER = "D:/blender5.1/blender.exe"
ROOT = Path(__file__).resolve().parents[2]
ASSETS = ROOT / "src/main/resources/assets/civilizations"
OUT = ROOT / "docs/superpowers/mockups/2026-12-27-guns"
OLD = ("musket", "blunderbuss", "pistol", "rifle", "revolver")
NEW = ("sniper_rifle", "submachine_gun", "machine_gun", "assault_rifle", "rocket_launcher")
SIDE = {"right": (1, 0.12, 0.12), "corner": (-0.62, 0.95, 0.42), "back": (0.8, -0.85, 0.5)}
VIEW_SIZE = {"right": (1100, 420), "corner": (760, 420), "back": (760, 420), "hip": (854, 480), "aimed": (854, 480),
             "icon": (300, 300), "body": (420, 420), "field": (1280, 720), "scope": (1280, 720)}
SCOPE = 0.2
ARM = (0.56, -0.52, -0.72)
WOOD = (0x58 / 255, 0x3F / 255, 0x2A / 255)
FIELD_OF_VIEW = 70
CORNERS = {
    "north": ((1, 1, 0), (0, 1, 0), (0, 0, 0), (1, 0, 0)),
    "south": ((0, 1, 1), (1, 1, 1), (1, 0, 1), (0, 0, 1)),
    "east": ((1, 1, 1), (1, 1, 0), (1, 0, 0), (1, 0, 1)),
    "west": ((0, 1, 0), (0, 1, 1), (0, 0, 1), (0, 0, 0)),
    "up": ((0, 1, 0), (1, 1, 0), (1, 1, 1), (0, 1, 1)),
    "down": ((0, 0, 1), (1, 0, 1), (1, 0, 0), (0, 0, 0)),
}


def turned(point, axis, angle, origin=(0, 0, 0)):
    first, second = {"x": (1, 2), "y": (2, 0), "z": (0, 1)}[axis]
    angle = math.radians(angle)
    moved = [value - start for value, start in zip(point, origin)]
    a, b = moved[first], moved[second]
    moved[first] = a * math.cos(angle) - b * math.sin(angle)
    moved[second] = a * math.sin(angle) + b * math.cos(angle)
    return [value + start for value, start in zip(moved, origin)]


def load(reference):
    path = ASSETS / f"models/{reference.split(':')[1]}.json"
    model = json.loads(path.read_text(encoding="utf-8"))
    parent = load(model["parent"]) if "parent" in model else {}
    return parent | model


def cases(name, wanted):
    path = ASSETS / f"items/{name}.json"
    if not wanted or not path.exists():
        return
    for model in json.loads(path.read_text(encoding="utf-8"))["model"]["models"]:
        if model.get("index") == 3:
            continue
        for case in model.get("cases", []):
            if case["when"].split(":")[1] in wanted:
                yield load(case["model"]["model"]), [value * 16 for value in model["transformation"]["translation"]]


def shown(point, view):
    move, turn, scale = view["translation"], view["rotation"], view["scale"]
    point = [(value - 8) * size for value, size in zip(point, scale)]
    for axis, angle in zip("zyx", reversed(turn)):
        point = turned(point, axis, angle)
    return [(value + step) / 16 for value, step in zip(point, move)]


def aimed_arm(name, wanted):
    view = json.loads((ASSETS / "gun_views.json").read_text(encoding="utf-8"))[name]
    sight = view["ring" if "ring_sight" in wanted else "iron"]
    return [ARM[0] - view["muzzle"][0], ARM[1] - sight, ARM[2] + view["pull"]]


def render_inside(folder, views, names):
    import bpy
    from mathutils import Matrix, Vector

    scene = bpy.context.scene

    def material(texture, tinted):
        name = f"{texture}_{tinted}"
        if name in bpy.data.materials:
            return bpy.data.materials[name]
        made = bpy.data.materials.new(name)
        made.use_nodes = True
        nodes, links = made.node_tree.nodes, made.node_tree.links
        shader = nodes["Principled BSDF"]
        shader.inputs["Roughness"].default_value = 0.9
        shader.inputs["Specular IOR Level"].default_value = 0.1
        image = nodes.new("ShaderNodeTexImage")
        image.image = bpy.data.images.load(str(ASSETS / f"textures/{texture.split(':')[1]}.png"))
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

    def plain(name, colour):
        made = bpy.data.materials.new(name)
        made.use_nodes = True
        made.node_tree.nodes["Principled BSDF"].inputs["Base Color"].default_value = (*colour, 1)
        made.node_tree.nodes["Principled BSDF"].inputs["Roughness"].default_value = 1
        return made

    def clear():
        for thing in [thing for thing in bpy.data.objects if thing.type == "MESH"]:
            bpy.data.objects.remove(thing)

    def build(models, place):
        points, faces, uvs, materials, slots = [], [], [], [], []
        for model, move in models:
            for part in model["elements"]:
                ends = (part["from"], part["to"])
                for side, face in part["faces"].items():
                    start = len(points)
                    for corner in CORNERS[side]:
                        point = [ends[corner[axis]][axis] for axis in range(3)]
                        if "rotation" in part:
                            turn = part["rotation"]
                            point = turned(point, turn["axis"], turn["angle"], turn["origin"])
                        x, y, z = place([value + step for value, step in zip(point, move)])
                        points.append((x, -z, y))
                    faces.append(tuple(range(start + 3, start - 1, -1)))
                    left, top, right, bottom = face["uv"]
                    square = [(left, top), (right, top), (right, bottom), (left, bottom)]
                    uvs.extend((u / 16, 1 - v / 16) for u, v in reversed(square))
                    kind = material(model["textures"][face["texture"][1:]], face.get("tintindex"))
                    if kind not in materials:
                        materials.append(kind)
                    slots.append(materials.index(kind))
        mesh = bpy.data.meshes.new("gun")
        mesh.from_pydata(points, [], faces)
        layer = mesh.uv_layers.new()
        for loop, uv in zip(layer.data, uvs):
            loop.uv = uv
        for kind in materials:
            mesh.materials.append(kind)
        for polygon, slot in zip(mesh.polygons, slots):
            polygon.material_index = slot
        scene.collection.objects.link(bpy.data.objects.new("gun", mesh))
        low = Vector([min(point[axis] for point in points) for axis in range(3)])
        high = Vector([max(point[axis] for point in points) for axis in range(3)])
        return (low + high) / 2, high - low

    def cuboid(low, high, look):
        points = [[(low, high)[index >> axis & 1][axis] for axis in range(3)] for index in range(8)]
        faces = ((0, 1, 3, 2), (4, 6, 7, 5), (0, 4, 5, 1), (2, 3, 7, 6), (0, 2, 6, 4), (1, 5, 7, 3))
        mesh = bpy.data.meshes.new("cuboid")
        mesh.from_pydata([(x, -z, y) for x, y, z in points], [], faces)
        mesh.materials.append(look)
        mesh.update()
        scene.collection.objects.link(bpy.data.objects.new("cuboid", mesh))

    for thing in list(bpy.data.objects):
        bpy.data.objects.remove(thing)
    world = scene.world or bpy.data.worlds.new("sky")
    scene.world = world
    world.use_nodes = True
    sky = world.node_tree.nodes["Background"].inputs[0]
    for energy, turn in ((1.9, (0.75, 0.3, 0.7)), (0.9, (0.8, -0.2, 3.7))):
        sun = bpy.data.objects.new("sun", bpy.data.lights.new("sun", "SUN"))
        sun.data.energy = energy
        sun.data.angle = 0.1
        sun.rotation_euler = turn
        scene.collection.objects.link(sun)
    camera = bpy.data.objects.new("camera", bpy.data.cameras.new("camera"))
    camera.data.clip_start, camera.data.clip_end = 0.05, 1000
    camera.rotation_mode = "QUATERNION"
    scene.collection.objects.link(camera)
    scene.camera = camera
    scene.view_settings.view_transform = "Standard"
    grass, skin, cloth = plain("grass", (0.12, 0.25, 0.06)), plain("skin", (0.45, 0.24, 0.16)), plain("cloth", (0.1, 0.16, 0.3))

    def look_from(direction, centre, distance):
        view = Vector(direction).normalized()
        camera.location = centre + view * distance
        camera.rotation_quaternion = view.to_track_quat("Z", "Y")

    looks = {name: plain(name, colour) for name, colour in {
        "leaf": (0.05, 0.14, 0.03), "bark": (0.09, 0.05, 0.02), "stone": (0.2, 0.2, 0.2), "plank": (0.32, 0.2, 0.09),
        "roof": (0.2, 0.06, 0.04), "coat": (0.3, 0.04, 0.04), "dirt": (0.16, 0.1, 0.05)}.items()}

    def soldier(x, z, floor):
        cuboid((x - 0.24, floor, z - 0.12), (x + 0.24, floor + 0.72, z + 0.12), cloth)
        cuboid((x - 0.48, floor + 0.72, z - 0.12), (x + 0.48, floor + 1.44, z + 0.12), looks["coat"])
        cuboid((x - 0.24, floor + 1.44, z - 0.24), (x + 0.24, floor + 1.92, z + 0.24), skin)

    def battlefield():
        floor = -1.62
        cuboid((-200, floor - 1, -300), (200, floor, 5), grass)
        for x, z, height in ((-16, -70, 5), (-9, -82, 6), (13, -64, 5), (19, -78, 7), (-28, -60, 6), (30, -66, 5), (4, -96, 6)):
            cuboid((x, floor, z), (x + 1, floor + height, z + 1), looks["bark"])
            cuboid((x - 2, floor + height - 2, z - 2), (x + 3, floor + height, z + 3), looks["leaf"])
            cuboid((x - 1, floor + height, z - 1), (x + 2, floor + height + 1, z + 2), looks["leaf"])
        cuboid((-7, floor, -66), (-1, floor + 4, -60), looks["plank"])
        cuboid((-8, floor + 4, -67), (0, floor + 5, -59), looks["roof"])
        cuboid((-6, floor + 5, -65), (-2, floor + 6, -61), looks["roof"])
        cuboid((-5, floor, -59.98), (-4, floor + 2, -59.9), looks["bark"])
        for step in range(6):
            cuboid((1 + step, floor, -56), (2 + step, floor + 1 - step % 2 * 0.4, -55), looks["stone"])
        cuboid((0.6, floor, -53), (8, floor + 0.06, -48), looks["dirt"])
        soldier(0, -50, floor)
        soldier(2.6, -52, floor)
        soldier(5.1, -57.5, floor)

    for label in names:
        name, *wanted = label.split("+")
        gun = load(f"civilizations:item/{name}")
        models = [(gun, (0, 0, 0)), *cases(name, wanted)]
        for view in views:
            clear()
            scene.render.resolution_x, scene.render.resolution_y = VIEW_SIZE[view]
            camera.data.type = "PERSP"
            sky.default_value = (0.62, 0.66, 0.72, 1)
            if view in SIDE:
                centre, size = build(models, lambda point: point)
                camera.data.type = "ORTHO"
                aspect = VIEW_SIZE[view][0] / VIEW_SIZE[view][1]
                direction = Vector(SIDE[view]).normalized()
                turn = direction.to_track_quat("Z", "Y").to_matrix()
                box = [Vector([size[axis] * (index >> axis & 1) - size[axis] / 2 for axis in range(3)]) for index in range(8)]
                wide = 2 * max(abs(corner.dot(turn.col[0])) for corner in box)
                tall = 2 * max(abs(corner.dot(turn.col[1])) for corner in box)
                camera.data.ortho_scale = max(wide, tall * aspect) * 1.06
                look_from(SIDE[view], centre, 100)
            elif view == "icon":
                build(models, lambda point: shown(point, gun["display"]["gui"]))
                sky.default_value = (0.26, 0.26, 0.26, 1)
                camera.data.type = "ORTHO"
                camera.data.ortho_scale = 1.1
                look_from((0, -1, 0), Vector((0, 0, 0)), 10)
            elif view == "body":
                hold = gun["display"]["thirdperson_righthand"]
                build(models, lambda point: [value + step for value, step in
                                             zip(shown(point, hold), (0.36, 1.32, -0.62))])
                cuboid((0.24, 1.2, -0.75), (0.48, 1.44, 0), skin)
                cuboid((-0.24, 0.72, -0.12), (0.24, 1.44, 0.12), cloth)
                cuboid((-0.24, 1.44, -0.24), (0.24, 1.92, 0.24), skin)
                cuboid((-0.24, 0, -0.12), (0.24, 0.72, 0.12), cloth)
                camera.data.type = "ORTHO"
                camera.data.ortho_scale = 2.6
                look_from((1, 0.75, 0.3), Vector((0.1, 0.5, 1.05)), 20)
            else:
                hold = gun["display"]["firstperson_righthand"]
                arm = aimed_arm(name, wanted) if view == "aimed" else ARM
                if view != "scope":
                    build(models, lambda point: [value + step for value, step in zip(shown(point, hold), arm)])
                if view in ("field", "scope"):
                    battlefield()
                else:
                    cuboid((-60, -1.75, -120), (60, -1.62, 5), grass)
                sky.default_value = (0.42, 0.6, 0.95, 1)
                camera.data.sensor_fit = "VERTICAL"
                camera.data.angle = math.radians(FIELD_OF_VIEW * (SCOPE if view == "scope" else 1))
                camera.location = (0, 0, 0)
                camera.rotation_quaternion = Matrix.Rotation(math.radians(90), 3, "X").to_quaternion()
            scene.render.filepath = str(Path(folder) / f"{label}_{view}.png")
            bpy.ops.render.render(write_still=True)


def label_of(label):
    return label.replace("_", " ").replace("+", " + ").upper()


def compose(folder, sheet, names, views, columns):
    from PIL import Image, ImageDraw, ImageFont

    font = ImageFont.truetype("arialbd.ttf", 22)
    small = ImageFont.truetype("arial.ttf", 16)
    wide = sum(VIEW_SIZE[view][0] for view in views)
    tall = max(VIEW_SIZE[view][1] for view in views)
    page = Image.new("RGB", (wide * columns, tall * math.ceil(len(names) / columns)), (66, 66, 66))
    draw = ImageDraw.Draw(page)
    for place, label in enumerate(names):
        row = place // columns
        start = left = place % columns * wide
        for view in views:
            image = Image.open(Path(folder) / f"{label}_{view}.png").convert("RGB")
            if view == "scope":
                glass = Image.open(ASSETS / "textures/gui/gun_scope.png").convert("RGBA").resize((image.height, image.height))
                dark = Image.new("RGB", image.size, (0, 0, 0))
                edge = (image.width - image.height) // 2
                dark.paste(image.crop((edge, 0, edge + image.height, image.height)), (edge, 0))
                dark.paste(glass, (edge, 0), glass)
                image = dark
            if view in ("hip", "aimed", "field"):
                middle = (image.width // 2, image.height // 2)
                cross = ImageDraw.Draw(image)
                cross.line((middle[0] - 7, middle[1], middle[0] + 7, middle[1]), fill=(255, 255, 255))
                cross.line((middle[0], middle[1] - 7, middle[0], middle[1] + 7), fill=(255, 255, 255))
            page.paste(image, (left, row * tall))
            left += image.width
        count = len(load(f"civilizations:item/{label.split('+')[0]}")["elements"])
        draw.text((start + 14, row * tall + 10), label_of(label), fill=(20, 20, 20), font=font)
        draw.text((start + 14, row * tall + 38), f"{count} elements", fill=(40, 40, 40), font=small)
    OUT.mkdir(parents=True, exist_ok=True)
    page.save(OUT / f"{sheet}.png")


if __name__ == "__main__":
    if "--" in sys.argv:
        temporary, chosen_views, *guns = sys.argv[sys.argv.index("--") + 1:]
        render_inside(temporary, chosen_views.split(","), guns)
    else:
        target, chosen_views, *guns = sys.argv[1:]
        guns = list({"old": OLD, "new": NEW, "all": OLD + NEW}.get(guns[0], guns))
        with tempfile.TemporaryDirectory() as temporary:
            subprocess.run([BLENDER, "-b", "--factory-startup", "--python-exit-code", "1", "-P", __file__, "--",
                            temporary, chosen_views, *guns], check=True, stdout=subprocess.DEVNULL)
            compose(temporary, target, guns, chosen_views.split(","), 1 if "corner" in chosen_views else min(2, len(guns)))
