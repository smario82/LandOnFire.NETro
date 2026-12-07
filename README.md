# LandOnFire.NETro
a Minecraft mod inspired by jazziiRedMC to facilitate movement via minecarts throughout the entire server

The idea comes from this video: https://www.youtube.com/watch?v=nSqEuU0z6X0

The mod adds 4 types of powered rails to increase minecart speed, as well as 4 self-powered versions of these same rails to help you save some redstone ;)

It also includes the "Station" block, which allows for the selection and transmission of items to direct the cart to the correct station (providing 5 levels of routing).

Since I don't like the look of a boat with a chest placed on top of a minecart, I’ve also included a minecart with 5 item slots to hold the address.

Finally, to keep everything tidy, I created a trash bin so that items used for the minecart track can be disposed of properly.

The entire mod was created using AI.

It is possible to change minecart speeds either in-game or via the configuration file. Additionally, each player can choose whether or not to enable the speedometer while in a minecart.

below are the crafting recipes

<img src="crafting_img/Copper_power_rails.png" width="700" />

<img src="crafting_img/Emerald_power_rails.png" width="700" />

<img src="crafting_img/Diamond_power_rails.png" width="700" />

<img src="crafting_img/Netherite_power_rails.png" width="700" />

<img src="crafting_img/Copper_self_power_rails.png" width="700" />

<img src="crafting_img/Emerald_self_power_rails.png" width="700" />

<img src="crafting_img/Diamond_self_power_rails.png" width="700" />

<img src="crafting_img/Netherite_self_power_rails.png" width="700" />

<img src="crafting_img/NETrocart.png" width="700" />

<img src="crafting_img/station.png" width="700" />

<img src="crafting_img/waste_bin.png" width="700" />

## Station: registered stations

The **Station** block now works with a shared, server-wide station database (`netro_stations.json`, stored in the world folder):

- **On placement** the Station asks for the address it represents (the 5 coloured items) and a public name, visible to every player.
- **Next interactions** open a GUI with three tabs: *Stations* (pick from the list of registered stations; each player can set a personal nickname), *Manual* (build an address by hand, as before) and *This station* (rename it and change its own address, owner/operators only).
- The block remembers the **last choice** of each player and pre-selects it when the GUI opens.
- Breaking a Station removes it from the database. Stations placed before this update ask to be registered the first time they are used.
