DONUT PROFIT OF THE DAY  (Fabric, Minecraft Java 1.21.11)

BUILD THE MOD (one time, needs internet)
  1. Install Java 21 (JDK). "Temurin 21" from adoptium.net is free.
  2. Unzip this folder.
  3. Windows: double-click build.bat
     Mac/Linux: open a terminal in the folder and run:  sh gradlew build
     The first build downloads a lot and can take several minutes.
  4. Your mod is  build/libs/donutprofit-1.0.0.jar
     (not the one ending in -sources)

INSTALL
  1. Install Fabric Loader for 1.21.11 (fabricmc.net/use).
  2. Put Fabric API (for 1.21.11) and donutprofit-1.0.0.jar in your mods folder.
  3. Start the Fabric 1.21.11 profile.

USE
  Right Shift opens the edit menu (change it in Options > Controls).
  In the menu you can change the title, size, colors, number style and
  sparkles, drag the box to move it, set or reset today's profit, and add
  your API key.

EXACT NUMBERS (recommended)
  Without a key the mod reads the sidebar, which rounds your money (1.2M),
  so small changes like +$19 will not show on a big balance.
  For exact numbers: type /api on DonutSMP, copy the key, open the menu and
  click "Paste API key". The mod then checks your balance every 10 seconds.
  The key is saved as plain text in config/donutprofit.json. Do not share
  that file or show the key on stream.

HOW PROFIT IS COUNTED
  Profit = money now minus money at the first reading of the day.
  It goes down when you spend or pay someone. It resets at midnight
  (your computer's time). It only tracks while you are on DonutSMP.

RULES
  The mod only displays things. It sends no commands or chat messages and
  automates nothing. Check the DonutSMP rules about mods before using it.
