# OEG SimpleScript Android Runtime

SimpleScript is an OEG beginner-friendly language built around readable instructions rather than JavaScript-style syntax. It is designed first for indie developers who want to build games and interactive projects without fighting complicated syntax.

## Runtime v0.4

The Android runtime now includes:
- A built-in multiline SimpleScript code editor.
- Run Program to execute the code currently in the editor.
- Open File to load an existing program.
- Export .SS to save the editor contents as a `.ss` file using Android's file picker.
- Runtime-created program buttons that remain tappable after a program runs.

## Build and install

GitHub Actions builds the Android APK on pushes to `main`. Open the latest successful **Build Android Runtime APK** run and download its artifact. Runtime v0.4 increments the Android version code so it can update a previously installed build when its signing key matches. If Android reports a signature conflict from an older debug build, uninstall the old app before installing this one.

## Example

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
        say = "Upgrade purchased!"
        say = cookies
    end
end

bonus = (clickPower + 2) * 5
say = bonus
```

## Language rules

- `say = "Hello"` prints literal text.
- `say = score` prints the value stored in a variable.
- `name = value` creates or updates a variable.
- Assignments can calculate values, for example `total = price * quantity`.
- Calculations support addition, subtraction, multiplication, division, parentheses, and numeric variables.
- `score increase 1` and `score decrease 1` change numeric variables.
- `when score at least 10 ... end` runs a conditional block.
- `repeat 3 times ... end` repeats a block.
- `button "Label" do ... end` creates a tappable button.
- `#` begins a comment.

Graphics, touch gestures beyond buttons, timers, saving game state, and networking are not implemented yet.
