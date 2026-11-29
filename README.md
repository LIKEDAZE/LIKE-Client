# Base Sensor (Fabric, Minecraft 1.21.1)

A handheld scanner that detects nearby bases using light and sound signatures.

## Build with GitHub (no local setup)
1. Create a new GitHub repo and upload/push all files in this folder (keep the `.github` folder).
2. Open the **Actions** tab. The "Build mod" workflow runs on every push (or click **Run workflow**).
3. When it finishes, open the run and download the **basesensor-jar** artifact.
   Use `basesensor-1.0.0.jar`, not the `-sources` one.
4. Drop the jar into your `mods` folder with Fabric API installed.

### Publish a release
    git tag v1.0.0
    git push origin v1.0.0
The jar is attached to a GitHub Release automatically.

## Build locally
Needs Java 21 and Gradle 8.10+:  `gradle build`  -> `build/libs/`

## Use in game
Craft (shaped):   . G .
                  C N C      G = glowstone dust, C = copper ingot,
                  . R .      N = note block,     R = redstone

Hold it for automatic alerts (action bar + ping). Right-click for a full readout.
Radius and thresholds are constants at the top of BaseScannerItem.java.
