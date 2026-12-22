# OEG SimpleScript Android Runtime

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
