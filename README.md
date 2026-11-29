# Base Sensor (Fabric, Minecraft 1.21.1)

Build:  gradle build   (or add the wrapper first with `gradle wrapper`, then ./gradlew build)
Output: build/libs/basesensor-1.0.0.jar -> drop into your mods folder (requires Fabric API).

Craft (shaped):   . G .
                  C N C      G = glowstone dust, C = copper ingot,
                  . R .      N = note block,     R = redstone

Use:    Hold it for automatic alerts (action bar + ping). Right-click for a full readout.
Tweak:  radius and thresholds are constants at the top of BaseScannerItem.java.
