# MechaChameleon

MechaChameleon is een Fabric 1.21.11 client+server minigame framework voor multiplayer servers. De server beheert hide-and-seek/tag gameplay met lobby, mapselectie, teams, timer, random seeker selectie en infected mode. De clientkant voegt een chameleon paint GUI toe zoals in de screenshots.

## Features

- Lobby flow met join/leave en lobby teleport.
- Map registry met map kiezen en start teleport.
- Teams: hiders, seekers, infected en spectators.
- Timer met start countdown en game duration.
- Random seeker selectie.
- Infected mode: hiders worden infected wanneer ze geraakt worden.
- Normale mode: hiders worden spectator wanneer een seeker ze raakt.
- Win conditions voor hiders en seekers/infected.
- Chameleon kleurprofielen met gekleurde particle feedback.
- Custom client GUI voor kleurkeuze en chameleon controls.
- Actionbar HUD met timer, rol en hiders remaining.
- Taunts met sound en particles.
- Spectate swap command voor spectators.
- V2 tools: fly, freeze, ghost mode en firework particles/sound.
- V3 base: sword shot raycast command met hit detection.

## Commands

Speler commands:

```mcfunction
/mechachameleon join
/mechachameleon leave
/mechachameleon status
/mechachameleon color list
/mechachameleon color <kleur>
/mechachameleon color rgb <red> <green> <blue>
/mechachameleon pose <1-7>
/mechachameleon clearpose
/mechachameleon resetskin
/mechachameleon taunt
/mechachameleon spectate
/mechachameleon swordshot
```

Operator commands:

```mcfunction
/mechachameleon lobby set
/mechachameleon map add <naam>
/mechachameleon map choose <naam>
/mechachameleon map list
/mechachameleon seeker random [aantal]
/mechachameleon infected <true|false>
/mechachameleon start [seconden]
/mechachameleon stop
```

V2/V4 utility commands:

```mcfunction
/mechachameleon fly <true|false>
/mechachameleon freeze <true|false>
/mechachameleon ghost <true|false>
/mechachameleon firework
```

## Custom GUI

Installeer de mod ook op je eigen Minecraft client en druk standaard op `K` om de Chameleon Painter te openen. De GUI bevat de opties uit de screenshot:

- Yaw slider.
- Body part toggles: Head, Body, R.Arm, L.Arm, R.Leg, L.Leg.
- Pose 1 t/m Pose 7 en Clear Pose.
- Color wheel met RGB-kleur naar de server.
- Brightness, Brush, Soft en Opacity sliders.
- Projection mode, Include backfaces en Isolate paint to face toggles.
- Reset Skin.
- Keybind-hints voor spectate, swap spectate players, brush size, hide parts, eyedropper en taunt.

De GUI stuurt servercommands, dus de server blijft bepalen wat echt gebeurt in multiplayer.

## Basic Multiplayer Flow

1. Zet de lobby met `/mechachameleon lobby set`.
2. Ga naar de spawn van een map en gebruik `/mechachameleon map add arena1`.
3. Kies de map met `/mechachameleon map choose arena1`.
4. Spelers joinen met `/mechachameleon join`.
5. Zet infected aan of uit met `/mechachameleon infected true`.
6. Kies seekers met `/mechachameleon seeker random 1`, of laat start automatisch 1 seeker kiezen.
7. Start met `/mechachameleon start 300`.

## Notes

For dedicated servers: put the jar in the server `mods` folder. For the paint GUI: every player who wants the GUI also puts the same jar in their client `mods` folder. Players without the client mod can still use the server commands if the server has the mod installed.
