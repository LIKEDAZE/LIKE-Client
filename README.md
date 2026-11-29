# LIKE Client (Fabric 1.21.11)

A Lunar-style HUD client with extra utilities for singleplayer and servers you own.

## HUD (works on any server)
FPS, CPS, ping, coordinates, direction, keystrokes, armor and potion timers.
Press **H** in game (or click **LIKE HUD Editor** on the title screen) to drag pieces around and turn them on or off.

## Keys
| Key | What it does |
|---|---|
| H | HUD editor (drag and toggle HUD pieces) |
| Right Shift | Menu: toggle utilities, choose blocks |
| F | Fly |
| B | Fullbright |
| X | Block finder on/off (nearest of each chosen block, with distance and coords) |
| N | Look at a block and press N to add it to the block finder (press again to remove it) |
| (menu) | Auto tool: switches to your fastest hotbar tool when you mine |
| (menu) | Tracers: lines from your crosshair to every block the finder spots (needs Block Finder on, first person) |

Change keys in Options > Controls > Key Binds.

## Choosing blocks
Three ways, use whichever is easiest:
1. Look at a block and press **N**.
2. Open the menu (Right Shift) > **Choose blocks...**, type a name like `diamond_ore` or `chest`, and click **Add**. Click the red ✕ to remove one.
3. Edit `blocks=` in `.minecraft/config/likeclient.properties`.

## Where it works
Always in singleplayer. In multiplayer, only on servers listed in `allowed_servers=` in the config file (starts with just localhost). Everywhere else it switches itself off.

## Getting the .jar without installing anything (GitHub builds it)
1. Make a free account at github.com.
2. Click **+** (top right) > **New repository**, name it `like-client`, and click **Create repository**.
3. On the next page, click **uploading an existing file**. Unzip `like-client.zip`, open the `likeclient` folder, select **everything inside it** (including the `.github` folder; on Mac press Cmd+Shift+. to show hidden folders), drag it onto the page, and click **Commit changes**.
   - If the `.github` folder doesn't upload, click **Add file > Create new file**, type `.github/workflows/build.yml` as the name, paste in the contents of that file, and commit.
4. Click the **Actions** tab. A build starts by itself and takes about 3–5 minutes. When it shows a green check, click it, scroll to **Artifacts**, and download **like-client**.
5. Unzip that download to get `like-client-1.0.0.jar`.

## Installing
1. Install Fabric Loader for 1.21.11 from fabricmc.net/use/installer.
2. Download Fabric API for 1.21.11 from Modrinth.
3. Put both `like-client-1.0.0.jar` and the Fabric API jar into `.minecraft/mods`.
4. Launch the "fabric-loader-1.21.11" profile.

## Building on your own computer (optional)
With JDK 21 and Gradle 9.2+ installed: `gradle build`. The jar ends up in `build/libs/`.
