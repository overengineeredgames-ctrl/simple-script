# D.3S Runtime 0.4 — Basic Physics

SimpleScript 1.12 adds an initial physics simulation to D.3S previews.

Supported object properties:

```d3s
world = create world
camera position = (0, 5, 10)
camera look at = (0, 0, 0)

floor = create plane
floor position = (0, -2, 0)
floor scale = 5
floor color = "green"

ball = create sphere
ball position = (0, 4, 0)
ball color = "orange"
ball collider = true
ball gravity = true
ball mass = 1
ball restitution = 0.75

crate = create cube
crate position = (2, 1, 0)
crate collider = true
crate velocity = (-1, 0, 0)
crate mass = 2
crate restitution = 0.3
```

- `gravity = true` enables downward acceleration (currently -9.8 world units/s²).
- `velocity = (x, y, z)` sets initial velocity in world units per second.
- `mass` affects how dynamic bodies respond to collisions; minimum is 0.01.
- `restitution` (or `bounce`) ranges from 0 to 1.
- Collider bodies use a simple sphere approximation. Plane objects can act as horizontal floors.
- This is an early, lightweight physics system, not a full rigid-body engine. Static objects are not moved by collision response.

---

# SimpleScript v1.11 — D.3S Interaction 0.3

D.3S preview now supports selecting and moving objects with touch, plus basic overlap detection for objects that enable colliders.

```d3s
world = create world
camera position = (0, 3, 9)
camera look at = (0, 0, 0)

player = create cube
player position = (0, 0, 0)
player color = "blue"
player collider = true

crate = create cube
crate position = (2, 0, 0)
crate color = "orange"
crate collider = true

marker = create sphere
marker position = (-3, 0, 0)
marker color = "yellow"
```

- Tap an object in the preview to select it.
- Drag a selected object to move it across the ground plane.
- Drag empty space to orbit the camera.
- `object collider = true` enables basic spherical overlap detection for that object. The preview displays the number of overlapping collider pairs.
- This is editor-preview manipulation and overlap reporting, not yet a physics solver or collision event system.

---

# SimpleScript v1.10 — D.3S Runtime Upgrade

D.3S now supports live animated objects, scene lighting controls, and textures sourced from images imported in the SimpleScript app.

## D.3S 0.2 example

```d3s
world = create world

world background = "#101a2b"
light ambient = 0.35
light direction = (-0.4, -1, -0.3)

camera position = (0, 3, 9)
camera look at = (0, 0, 0)

cube = create cube
cube position = (0, 0, 0)
cube color = "#3988ff"
cube spin = (0, 45, 0)

sphere = create sphere
sphere position = (3, 0, 0)
sphere color = "red"
sphere scale = 1.2

floor = create plane
floor position = (0, -2, 0)
floor color = "green"
```

### New commands

- `object spin = (x, y, z)` — continuous rotation in degrees per second.
- `light ambient = 0.0..1.0` — ambient scene brightness.
- `light direction = (x, y, z)` — directional light that affects face brightness.
- `object texture = "imageName"` — use an image imported through the app's IMAGE button as a texture. The name is the imported image name shown by the app.
- Animated scenes redraw automatically while objects are spinning.
- Drag inside the 3D preview to orbit the camera.

D.3S preview currently uses the in-app Android software renderer. This is an early runtime, not yet a GPU-accelerated WebGL renderer; advanced mesh formats, shadow maps, physically based materials, and full texture UV controls are future work.

---

# SimpleScript v1.8 — Multi-File Projects

The Android editor now supports project tabs for multiple named source files. Create as many `.ss` and `.d3s` files as needed, switch between tabs, long-press a tab to rename or close it, and export multi-file projects as ZIP packages. Importing a project ZIP restores its source files and selects the manifest's start file.

- **New file:** choose SimpleScript (.ss) or D.3S (.d3s), then name it.
- **Tabs:** switch between source files; edits are retained when switching tabs and before running/exporting.
- **Rename/close:** long-press a tab. A project always keeps at least one source file.
- **Single-file export:** one source file exports directly, preserving the existing workflow.
- **Project export:** multiple source files prompt for a package name and export as `PackageName.zip`.
- **Project import:** use OPEN → Import project ZIP. The ZIP contains the source files and a `Project.ssproject` manifest with the start-file name.
- **D.3S status:** `.d3s` files can be created, edited, renamed, imported, and packaged. D.3S execution and the 3D renderer are not implemented in v1.8 yet.

Example package layout:

```text
MyGame/
├── Main.ss
├── Player.ss
├── World.d3s
└── Project.ssproject
```

# SimpleScript v1.7 — Game Entities (historical release notes)

SimpleScript now supports named game entities in addition to physics bodies. Entities are lightweight movable objects rendered as rectangles. They can be moved directly, given velocity, pushed with forces, stopped, and removed. Entity defaults are zero gravity and non-solid, making them useful for players, enemies, projectiles, and pickups without requiring physics behavior unless you enable it.

```ss
scene "level" do
    draw background = "#dceeff"

    create entity "player" at 70, 150
        width = 32
        height = 32
        color = "blue"
    end

    create entity "pickup" at 260, 150
        width = 18
        height = 18
        color = "yellow"
    end

    button "MOVE RIGHT" do
        player move by 15, 0
    end

    button "MOVE LEFT" do
        player move by -15, 0
    end

    button "RESET PLAYER" do
        player move to 70, 150
        player stop
    end

    button "REMOVE PICKUP" do
        destroy object "pickup"
    end
end

go to scene "level"
```

Commands:
- `create entity "name" at x, y ... end` — create a named object.
- `name move to x, y` — set its position.
- `name move by x, y` — move relative to its current position.
- `name velocity = x, y` — set its movement velocity.
- `name apply force x, y` — change its velocity.
- `name stop` — stop its movement.
- `destroy object "name"` — remove it from the active scene.
- Add `gravity`, `bounce`, and `solid` properties to enable physics behavior. Entity defaults are gravity 0 and non-solid.

Entity positions use the existing 400×300 game canvas coordinate system. Entities are scene-local and are cleared when switching scenes. This is a first entity layer, not yet a full component system, animation controller, or collision-event framework.

# OEG SimpleScript Android Runtime

## Runtime v1.6 — Scenes & Game States

Create named scenes for menus, levels, pause screens, and game-over screens. A scene is a reusable section of SimpleScript that becomes the active game view when selected. Variables remain available when switching scenes, while the previous scene's graphics, buttons, tap zones, input handlers, timers, and physics bodies are cleared.

```ss
score = 0

scene "menu" do
    draw background = "#17243a"
    draw text "MY GAME" at 200, 75
        size = 30
        color = "white"
    end
    button "START GAME" do
        go to scene "level 1"
    end
end

scene "level 1" do
    draw background = "#e8f2ff"
    draw text "LEVEL 1" at 200, 45
        size = 26
        color = "blue"
    end
    draw text "Tap the screen to score" at 200, 90
        size = 16
        color = "black"
    end
    say = score
    on tap at 200, 170 within 80 do
        score increase 1
        say = score
        when score at least 10
            go to scene "game over"
        end
    end
    button "PAUSE" do
        go to scene "paused"
    end
end

scene "paused" do
    draw background = "#222222"
    draw text "PAUSED" at 200, 100
        size = 30
        color = "white"
    end
    button "RESUME" do
        go to scene "level 1"
    end
    button "MAIN MENU" do
        go to scene "menu"
    end
end

scene "game over" do
    draw background = "#351b25"
    draw text "GAME OVER" at 200, 90
        size = 28
        color = "white"
    end
    draw text "Final score:" at 200, 135
        size = 15
        color = "white"
    end
    say = score
    button "PLAY AGAIN" do
        score = 0
        go to scene "level 1"
    end
    button "MAIN MENU" do
        go to scene "menu"
    end
end

go to scene "menu"
```

Use `scene "name" do ... end` to define a scene, then `go to scene "name"` to switch to it. Scene names are case-insensitive. Variables persist between scenes, so scores and player progress can carry from one level to another. Each scene starts with a clean visual and input setup. Scene changes made by buttons, taps, keys, or timers refresh the active game UI.


## Runtime v1.5 — Physics & Collision

Create physics bodies with gravity, velocity, bounce, and solid-body collisions. Bodies move during the game update loop and are kept inside the 400 × 300 canvas.

```ss
draw background = "white"

create physics body "player" at 80, 80
    width = 28
    height = 28
    color = "blue"
    gravity = 0.5
    bounce = 0.2
end

create physics body "ball" at 180, 30
    width = 20
    height = 20
    color = "orange"
    gravity = 0.5
    bounce = 0.8
end

player velocity = 2, 0

on key "space" do
    player jump 9
end

on key "left" do
    player apply force -1, 0
end

on key "right" do
    player apply force 1, 0
end
```

- `gravity` controls downward acceleration (default 0.5).
- `bounce` controls energy retained after a collision (0–1).
- `velocity = x, y` sets movement speed.
- `apply force x, y` changes velocity.
- `jump` or `jump power` launches a body when it is on the floor.
- Solid physics bodies collide with one another and the canvas edges.

## Runtime v1.4 — Advanced Game Controls

Games can respond to keyboard and controller buttons, plus directional screen swipes.

```ss
score = 0

on key "space" do
    score increase 1
    say = score
end

on key "left" do
    say = "Moving left"
end

on key "a" do
    say = "Controller A pressed"
end

on swipe right do
    say = "Swiped right"
end
```

Supported key names: `left`, `right`, `up`, `down`, `space`, `enter`, `escape`, `a`, `b`, `x`, and `y`. Arrow/WASD keys map to directions. Android gamepad D-pad and A/B/X/Y buttons are also mapped. Swipe gestures trigger directional handlers; short taps continue to trigger existing `on tap` zones.

## Runtime v1.3 — Animated Sprites

Imported images can now be used as horizontal sprite sheets. Put animation frames side-by-side in one image, in playback order, with equal frame widths and a shared height.

```ss
draw background = "white"
draw animated image "player" at 200, 150
    width = 96
    height = 96
    frames = 6
    fps = 8
end
```

`frames` is the number of equally sized horizontal frames (1–120); `fps` is playback speed (1–60 frames per second). The image is scaled to the requested width and height. Animation runs in the editor preview and full-screen game view.

## Runtime v1.2 — Imported Images

The Android editor now includes an **IMPORT IMAGE** action. Choose an image from Android's document picker; the runtime keeps read access to the selected image and registers it by its filename (without the extension). Imported images can be drawn on the 400 × 300 game canvas.

### Draw an imported image

```ss
draw background = "white"
draw image "player" at 200, 150
    width = 96
    height = 96
end
```

Replace `player` with the imported image's name. The x/y coordinates are the image center. Width and height are measured in game-canvas units. Supported images are those Android can decode, such as PNG and JPEG.

Import images before running the program. Imported image references remain available in the runtime during the app session; keep the original selected files accessible to Android.

## Runtime v1.1 — Text & Sound

The runtime now supports centered text drawing on the 400 × 300 game canvas and six built-in sound effects.

### Draw text

```ss
draw background = "white"
draw text "COOKIE CLICKER" at 200, 35
    size = 24
    color = "brown"
end

draw text "Cookies: 250" at 200, 75
    size = 18
    color = "black"
end
```

Text coordinates identify its center. Supported properties are `size` (1–200) and `color`.

### Play sounds

```ss
play sound "click"
play sound "coin"
play sound "success"
play sound "error"
play sound "jump"
play sound "pop"
```

Sound effects are generated by the Android runtime and can be used in the main program, buttons, tap handlers, and timed blocks.

## Runtime v1.0 — Game Systems Foundation

The v1.0 runtime adds a timed game-update system, persistent variable saves, and `otherwise` branches. Existing editor, graphics, tap zones, buttons, functions, and full-screen game preview remain part of the runtime.

### Timers

```ss
cookies = 0

every 1 second do
    cookies increase 1
    say = cookies
end
```

Timers run while the full-screen game preview is open. Their code runs at the requested interval, independently of player taps.

### Conditional alternatives

```ss
when cookies at least 100
    say = "You can afford this!"
otherwise
    say = "Keep collecting!"
end
```

### Save and load

```ss
save game
load game
```

These commands save and restore program variables using the Android app's private storage. Save data is local to this app installation.

SimpleScript is an OEG beginner-friendly language built around readable instructions rather than JavaScript-style syntax. It is designed first for indie developers who want to build games and interactive projects without fighting complicated syntax.

## Runtime v0.9 — Live Game HUD

The Android runtime now includes:
- A built-in multiline SimpleScript code editor.
- Run Program, Open File, and Export .SS.
- A graphics preview with a 400 × 300 virtual canvas that scales to fit.
- Center-based circle, rectangle, square, and triangle placement.
- Line drawing using start and end coordinates.
- Drawing commands work inside program buttons, so pressing a button can add graphics.
- Circular canvas tap zones execute SimpleScript code when touched.
- Console output can be limited, cleared, deleted, and replaced by line number.
- Named functions can be defined and called with simple commands.
- Run a program in a dedicated full-screen game view inside the same app, then return to the editor without losing source code.
- A live in-game output panel that refreshes after every canvas tap or program-button press, so scores, prices, and purchase feedback stay visible while playing.

## Drawing syntax

```ss
draw background = "white"

draw circle at 200, 150
    radius = 60
    color = "brown"
end

draw circle at 180, 135
    radius = 7
    color = "black"
end

draw line from 180, 170 to 220, 170
    color = "black"
    width = 4
end
```

Shape coordinates identify the **center** of the shape. Circle uses `radius`; rectangle and triangle use `width` and `height`; square uses `width`. Lines use two endpoint coordinates.

Supported color names include black, white, red, green, blue, yellow, orange, purple, pink, gray, and brown. Hex colors such as `#884422` are also supported.

## Canvas tap example

```ss
cookies = 0

draw background = "white"

draw circle at 200, 150
    radius = 60
    color = "brown"
end

on tap at 200, 150 within 60 do
    cookies increase 1
    say = cookies
end
```

Tap inside the circular area to run the code. The tap area's center and radius use the same 400 × 300 canvas coordinates as drawing.

## Interactive example

```ss
draw background = "white"

button "Add a cookie" do
    draw circle at 200, 150
        radius = 60
        color = "brown"
    end
    draw circle at 180, 135
        radius = 7
        color = "black"
    end
    draw circle at 220, 135
        radius = 7
        color = "black"
    end
end
```

## Console commands

```ss
set console max line 30

say = "hello"
repeat 29 times
    say = "hello"
end

replace console line 28 with say = "hi"
delete console line 29
```

Console line numbers start at 1. The maximum is 30 lines in this example; older lines are trimmed when the limit is exceeded. `clear console` removes all console output. `clear canvas` removes drawn shapes and tap zones and resets the background.

## Functions

```ss
create function greet
    say = "Hello from a function!"
end

call greet
call greet
```

Functions are defined with `create function name`, contain instructions until `end`, and run whenever `call name` is used. Function names are case-insensitive.

## Existing language rules

- `say = "Hello"` prints literal text.
- `say = score` prints a variable.
- Assignments support arithmetic, parentheses, and numeric variables.
- `score increase 1` and `score decrease 1` change numeric variables.
- `when score at least 10 ... end` runs a conditional block.
- `repeat 3 times ... end` repeats a block.
- `button "Label" do ... end` creates a tappable button.
- `#` begins a comment.

## Build and install

GitHub Actions builds the Android APK on pushes to `main`. Download the artifact from the latest successful **Build Android Runtime APK** run. If Android reports a signature conflict from an older debug build, uninstall the old app before installing this one.


## Cookie Clicker-style game example

This example uses the live game output panel as a simple score display. The cookie is tappable, and the three upgrade buttons check the current balance before applying their bonuses.

```ss
cookies = 0
clickPower = 1

draw background = "white"
draw circle at 200, 125
    radius = 70
    color = "brown"
end

draw circle at 175, 105
    radius = 8
    color = "black"
end

draw circle at 220, 105
    radius = 8
    color = "black"
end

say = cookies

on tap at 200, 125 within 70 do
    cookies increase clickPower
    say = cookies
end

button "Cursor - 15 cookies (+1)" do
    when cookies at least 15
        cookies decrease 15
        clickPower increase 1
        say = "Cursor purchased!"
        say = cookies
    end
    when cookies less than 15
        say = "Need 15 cookies."
        say = cookies
    end
end

button "Grandma - 50 cookies (+5)" do
    when cookies at least 50
        cookies decrease 50
        clickPower increase 5
        say = "Grandma purchased!"
        say = cookies
    end
    when cookies less than 50
        say = "Need 50 cookies."
        say = cookies
    end
end

button "Factory - 200 cookies (+15)" do
    when cookies at least 200
        cookies decrease 200
        clickPower increase 15
        say = "Factory purchased!"
        say = cookies
    end
    when cookies less than 200
        say = "Need 200 cookies."
        say = cookies
    end
end
```

The output panel displays the latest score or purchase message. This is a starter clicker: the upgrades increase click power, and the score updates on each tap.
