# OEG SimpleScript Android Runtime

SimpleScript is an OEG beginner-friendly language built around readable instructions rather than JavaScript-style syntax. It is designed first for indie developers who want to build games and interactive projects without fighting complicated syntax.

## Build

GitHub Actions builds the Android APK on pushes to `main`. Open the latest successful **Build Android Runtime APK** run and download its artifact.

## Use

Install the APK, open SimpleScript Runtime, and select a `.ss` file. Android may also offer SimpleScript Runtime when you tap a `.ss` file.

## SimpleScript v0.3 syntax

```ss
cookies = 10
clickPower = 1
upgradeCost = 15

button "Tap Cookie" do
    cookies increase clickPower
    say = cookies
end

button "Buy Cursor" do
    when cookies at least upgradeCost
        cookies decrease upgradeCost
        clickPower increase 1
        upgradeCost = upgradeCost * 2
        say = "Cursor purchased!"
        say = cookies
    end
end

button "Show Total" do
    say = cookies
end

# Calculations support +, -, *, /, parentheses, and numeric variables.
bonus = (clickPower + 2) * 5
say = bonus
```

### Language rules

- `say = "Hello"` prints literal text.
- `say = score` prints the value stored in a variable.
- `name = value` creates or updates a variable.
- Assignments can calculate values, for example `total = price * quantity`.
- Calculations support addition, subtraction, multiplication, division, parentheses, and numeric variables.
- `score increase 1` and `score decrease 1` change numeric variables.
- `when score at least 10 ... end` runs a conditional block. Conditions can compare calculated values too.
- `repeat 3 times ... end` repeats a block.
- `button "Label" do ... end` creates a tappable button. Its instructions run each time it is tapped.
- `#` begins a comment.

Buttons are declared while the program loads; their code runs only when tapped. Variables remain available between button taps. This is still an early runtime: graphics, touch gestures beyond buttons, timers, saving, and networking are not implemented yet.
