# OEG SimpleScript Android Runtime

Early Android runtime for OEG SimpleScript.

## Build
GitHub Actions builds a debug APK on every push to `main` and when manually started from the Actions tab.

After a successful run, open the workflow run and download the artifact named **SimpleScript-Android-Runtime-v0.1**.

## Use
Install the APK, open SimpleScript Runtime, tap **OPEN .SS FILE**, and select a program. Android file managers may also offer this app as a file opener when they recognize the `.ss` extension.

## Supported v0.1 syntax
```
say = "Hello from SimpleScript"
score = 10
score increase 5

when score greater than 10
    say = "Score is above ten"
end

repeat 3 times
    say = "Loading"
end
```

Supports quoted text, numbers, booleans, variables, say/output, increase/decrease, when comparisons, repeat blocks, comments, and line-numbered errors.

This is an early prototype runtime. It does not yet provide Android APIs, networking, graphics, input, or unrestricted device access.
