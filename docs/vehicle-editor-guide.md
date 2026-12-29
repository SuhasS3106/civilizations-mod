# Vehicle editor: short guide

You change vehicles in Blender. The tool is the tab **Vehicle** of the add-on mc-blocksmith.

## Open a vehicle

1. Start Blender again if it was open. It loads the add-on only at the start.
2. Put the mouse on the 3D view and press `N`. Click the tab **Vehicle** at the right side.
3. Click **Load List**. Select a vehicle. Click **Open**.

The front of the vehicle points along **-Y** (the front view, numpad `1`). One Blender metre is one block.

| Colour | What it is |
|---|---|
| Texture | The model |
| Orange | The main collision box |
| Red | The extra collision boxes |
| Blue figure | A seat. The nose shows the front. |

The buttons **Model**, **Collision** and **Seats** show and hide each group. Hide **Collision** when you select small parts of the model.

## Usual Blender keys

`G` moves, `S` changes the size, `R` turns. Then press `X`, `Y` or `Z` for one direction. `Ctrl+Z` is undo.

## Change the model

- Click a box to select it. Move it, turn it or change its size.
- The small crosses are the bones. A bone moves all its boxes.
- Use **Add Box**, **Add Bone**, **Duplicate** and **Delete** in the tab. Do not use `Shift+A` to add a cube.
- Each part must stay a box. Minecraft cannot show other shapes.
- Do not rename or delete a moving bone, for example `turret`, `barrel` or a wheel. The tab shows a warning if you do.

The paint stretches when you make a box larger. You cannot paint in this tool.

## Change the collision

- Select the orange box and use `S`, or type the size in the tab.
- **Add Extra Box** makes a red box. Players can stand on it.
- A collision box cannot turn. It also does not turn with the turret in the game.
- The game makes the ends of a ship narrow. Thus the orange shape of a ship is narrow at the ends.
- The length of the main box is always a whole number of blocks.
- For ships and aircraft the tab has one more number, the full height or the full width. The game uses it to aim.

## Change a seat

1. Select a blue figure.
2. Move it with `G`. Turn it with `R`, then `Z`.
3. Select **Sits**, **Stands** or **Lies**.
4. **Hidden inside** hides the person from other players.

You cannot add or delete a seat here. The unit file has the list of the crew.

## Find z-fighting

1. Click **Check**. The list shows each place where two visible faces are in the same plane.
2. Select a place and click **Go To**. The tool selects the two boxes and shows the place in pink.
3. Move one box a small distance, for example `0.01`. Click **Check** again.

## Save

Click **Save to Mod**. The tab shows the list of the files that it wrote. If there is an error, it writes nothing.

A saved vehicle is protected: the scripts of the mod do not write over your changes. **Give Back to Scripts** removes the protection. The next run of a script then replaces your changes.

`Ctrl+S` in Blender does not save into the mod. Build and start the game again to see the changes.
