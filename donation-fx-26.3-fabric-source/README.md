# Donation FX  (Minecraft 26.3 - Fabric)

A **client-side** mod that turns the chat line `Steve paid you $5M` into a proper show:
a card that bounces in with a counting-up amount, confetti, falling gold coins, fireworks,
screen flash / glow and sounds. The bigger the donation, the bigger the show.

* Only runs on **your** computer. Nothing is installed on the server, nothing is sent anywhere.
* It only *reads* chat lines the server already sends you. It does not click, type or automate anything.
* Made for Donut SMP's wording (`<name> paid you $<amount>`, amounts like `250K`, `5M`, `1.5B`).

| Tier | Default start | Show |
|------|---------------|------|
| DONATION | any | card, small confetti, 2 sounds |
| BIG DONATION | $100K | + glow ring, counting ticks |
| EPIC | $1M | + screen flash, coin rain, 1 firework |
| LEGENDARY | $100M | + card shake, edge glow, 3 fireworks, big sound sequence |
| MYTHIC | $1B | + rainbow colours, 6 fireworks, long fanfare |

You can change those dollar limits in the config file (see below).

---

## Step 1 - Get the mod file (.jar)

You have the **source code** (this folder). It must be "built" once into a `.jar`. Pick ONE option:

### Option A - build online with GitHub (nothing to install)
1. Make a free account at https://github.com and create a **new empty repository** (any name).
2. Click **"uploading an existing file"**, drag in **everything inside this folder**
   (including the hidden `.github` folder and `gradle` folder), and press **Commit**.
3. Open the **Actions** tab. A job called **build** starts by itself (about 3-5 minutes).
4. When it has a green tick, click it, scroll down to **Artifacts**, download **Artifacts.zip**.
5. Unzip it. Use **`donation_fx-1.0.0.jar`** (ignore the file ending in `-sources.jar`).

### Option B - build on your own PC
1. Install **Java 25 (JDK)** from https://adoptium.net  (choose version 25, "JDK").
   Restart your PC afterwards.
2. Unzip this folder somewhere simple (e.g. `C:\donation-fx`).
3. **Windows:** double-click `BUILD-WINDOWS.bat`.
   **Mac/Linux:** open a terminal in the folder and run `./BUILD-MAC-LINUX.sh`.
4. Wait (the first time takes a few minutes). When it says DONE, the folder `build/libs` opens.
5. Use **`donation_fx-1.0.0.jar`** (ignore the file ending in `-sources.jar`).

## Step 2 - Install Minecraft 26.3 + Fabric
1. Download the Fabric installer from https://fabricmc.net/use/installer/ , pick Minecraft **26.3**, install.
2. Download **Fabric API** for 26.3 (version `0.167.0+26.3` or newer) from
   https://modrinth.com/mod/fabric-api
3. Open your mods folder (press `Win + R`, type `%appdata%\.minecraft\mods`, Enter - create `mods` if missing).
4. Put **both** files there: `fabric-api-....jar` and `donation_fx-1.0.0.jar`.
5. Start the game with the **Fabric 26.3** profile.

## Step 3 - Try it
Join any world or server and type in chat:

```
/dfx demo            plays all 5 tiers one after another
/dfx test 5m Steve   fake $5M from "Steve"
/dfx test 2b         fake $2B
```
(`/dfx` is short for `/donationfx`. These are client commands - the server never sees them.)

## Commands
| Command | What it does |
|---------|--------------|
| `/dfx test [amount] [name]` | preview one animation |
| `/dfx demo` | preview all tiers |
| `/dfx toggle` | turn payment detection on/off |
| `/dfx sound` | sounds on/off |
| `/dfx effects` | confetti / coins / fireworks / glow on/off (card stays) |
| `/dfx min 100k` | ignore payments smaller than this |
| `/dfx scale 1.5` | card size (0.5 - 2) |
| `/dfx status` · `/dfx clear` · `/dfx reload` · `/dfx debug` | info / stop everything / re-read config / logging |

## Config file
`.minecraft/config/donation_fx.properties` - open with Notepad, then run `/dfx reload`.
You can change the tier dollar limits (`tier_rare_from`, `tier_epic_from`, ...), card size,
card height (`y_offset`) and more. Amounts can be written like `250k`, `1m`, `2.5b`.

## If nothing shows when someone really pays me
Servers sometimes change their wording. Do this:
1. In game run `/dfx debug` (turns on debug logging), then let someone pay you.
2. Open `.minecraft/logs/latest.log` and search for `not recognised as a payment`.
   That line shows exactly what the server sent.
3. Put your own pattern in the config as `custom_pattern`, a Java regex where
   **group 1 = player name, group 2 = number, group 3 = K/M/B suffix**. Example for `Steve sent you 5M`:
   `^(\w{1,24}) sent you \$?([0-9][0-9,]*(?:\.[0-9]+)?)\s*([KMBT])?`
   Then `/dfx reload`.

For safety the default pattern only accepts **system messages that start with the name**, so another
player cannot fake a donation by typing "Steve paid you $1B" in normal chat.

## Server rules
This mod only changes what *you* see and hear, but every server has its own rules about client mods.
Check Donut SMP's rules before using it. This is an unofficial fan-made mod and is not affiliated with
Donut SMP or Mojang.

---

## For the curious - where things are
| File (`src/client/java/com/donationfx/`) | What it does |
|------|------|
| `DonationFxClient.java` | starts the mod, listens to chat, registers commands |
| `PaymentParser.java` | understands "Name paid you $5M" |
| `DonationAlert.java` | the card: layout, slide-in, count-up, shimmer, sounds timeline |
| `ParticleSystem.java` | confetti, coins, fireworks, stars |
| `AnimationManager.java` | stacks cards, screen flash + edge glow |
| `Tier.java` | colours / how big each tier's show is |
| `FxConfig.java`, `FxCommands.java` | settings and `/dfx` commands |

Built with the versions from the official Fabric example mod for 26.3:
Loader 0.20.1, Loom 1.19, Fabric API 0.167.0+26.3, Java 25, Gradle 9.8.2.

## Build errors?
Copy the red error text from the build window and ask for help - it is usually one line that is
easy to fix. (Tip: `BUILD FAILED` + "Unsupported class file" / "release 25" means Java 25 is not installed.)
