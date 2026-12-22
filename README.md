# OEG SimpleScript Android Runtime

SimpleScript is an OEG beginner-friendly language built around readable instructions rather than JavaScript-style syntax.

## Build
GitHub Actions builds the Android APK on pushes to `main`. Open the latest successful **Build Android Runtime APK** run and download its artifact.

## Use
Install the APK, open SimpleScript Runtime, and select a `.ss` file. Android may also offer SimpleScript Runtime when you tap a `.ss` file.

## SimpleScript v0.2 syntax

```ss
player = "Alex"
score = 0

say = "Welcome!"
say = player

button "Tap me" do
    score increase 1
    say = score
end

button "Give five points" do
    score increase 5
    say = score
end
```

### Language rules
- `say = "Hello"` prints literal text.
- `say = score` prints the value stored in the variable.
- `name = value` creates or updates a variable.
- `score increase 1` and `score decrease 1` change numeric variables.
- `when score at least 10 ... end` runs a conditional block.
- `repeat 3 times ... end` repeats a block.
- `button "Label" do ... end` creates a tappable button. Its instructions run each time it is tapped.
- `#` begins a comment.

Buttons are declared while the program loads; their code runs only when tapped. Variables remain available between button taps. This is an early runtime: graphics, touch gestures beyond buttons, timers, saving, and networking are not implemented yet.
