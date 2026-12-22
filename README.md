# OEG SimpleScript Android Runtime

SimpleScript is an OEG beginner-friendly language built around readable instructions rather than JavaScript-style syntax. It is designed first for indie developers who want to build games and interactive projects without fighting complicated syntax.

## Runtime v0.8 — Game Preview Mode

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
