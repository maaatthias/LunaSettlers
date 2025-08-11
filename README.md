**Luna Settlers**
by LunaLindWorms
=========================

**Version:** 4.1.0

**Overview**

The Luna Settlers game project is a Java-based online multiplayer game that allows players to create
accounts, choose avatars, and join or create games with friends. This release focuses on the core
features of the game, including login and account creation, avatar selection, and lobby
functionality.

# **Features**


## **Release 1**

### Login and Account Creation

* Create a new account with a unique username and password
* Login to an existing account using username and password

### Avatar Selection

* Choose from a variety of avatars to represent yourself in the game

### Main Lobby

* View a list of online players and games
* Join a game using a password or create a new game

### Burger Menu

* View a list of friends and send private messages
* Switch between offline and online modes

### Game Lobby

* Participate in a group chat with other players in the game
* Indicate readiness to start the game as a player
* Kick players and start the game as the owner
* color picking for the buildings in the game

## **Release 2**

### Ingame

* Provides a screen for the game
* Includes the components: HUD bar, map, event log, chat, player list

### Map

* The game board
* Hexagon grid with tiles and number tokens
* Buildings can be placed

### HUD-bar

* Bar at the top of the ingame screen
* Displays the player's resources
* Shows the remaining number of buildings
* Buttons to mute, open chat and burger menu

### Eventlog

* Displays events that occur during the game
* Archives game history

### Ingame chat

* Participate in a group chat with other players in the game

### Playerlist

* Displays the names and avatars of other players
* Shows the amount of resources other players have

### Gamelogic

* Makes the game playable
* Provides a founding phase
* Provides a turn loop
* Allows placement of buildings

## **Release 3**

### Trading System
* Player can trade resources with each other
* Players can trade with the bank
* Trading is handled in its own window

### Harbors
* Harbors are now rendered on the map 
* Players can build Outposts and Starbases near harbors
* Harbors can be used to trade resources 2:1 with the bank

### Thief
* Rolling a 7 players with more than 7 resources must discard half of their resources
* The player who rolled the 7 can move the thief to a tile of their choice
* The player who moved the thief can steal a resource from a player with a building on the tile where the thief was placed

### Longest Road 
* The game now tracks the longest road
* The player with the longest road receives a bonus of 2 victory points
* The longest road is displayed in the player list

### Victory Points
* Players can now earn victory points by building settlements, cities, and roads
* The game tracks the number of victory points each player has
* The game ends when a player reaches a set amount of victory points

### Settings
* The host can now edit the game settings before starting the game
* Settings include the number of needed victory points and the map size

### Statistics
* The game now tracks some statistics during the game
* Statistics include ressource earned/spent, robber placement or dice rolls
* Statistics are displayed in a window at the end of the game

### Actionsound
* The game now plays a sound when an action is performed
* Sounds include placing a building, rolling the dice, or moving the thief
* Sounds can be muted with the gloabal mute button in the HUD bar

## **Release 4**

### Development Cards
* Players can now purchase developmentcards with one Helium, one Food and one Biofiber
* Playing out the development cards will result in these events: 
  * Year of the Plenty: Pick two resources of your choice
  * Monopoly: Choose a resource that is stolen from all players
  * Hyperlane Building: Build two free maps
  * Alien: Can place the robber and take one resource from a player
  * Victory Points: adds a Victory Point to the player immediately

### Alien Invasion
* If a player played out three alien-cards and played out the most alien-cards, they gain the largest alien-invasion
* This automatically credits them 2 Victory Points
* The alien invasion can be overtaken at any time

### Map Editor
* Players can create predefined maps now via a predefined grid with a map radius of 4
* Numbers, tiles and harbours can be set to the players liking

### Main Menu
* The main features of the game can be accessed via the main menu, like the settings, the map editor, and the main lobby

### Settings
* The user can change the music, sound and fullscreen settings to their liking

### Background Music
* To create an immersive feeling, the application is now accompanied by background music

### Winning Sound
* When a game is finished the gameover-screen is shown with a winning sound

**Future Releases**

While this release focuses on the trading-system, robber, habors, action sounds, game settings, game statistics the future release will feature a map editior and event - cards.
Stay tuned for updates on new features and improvements!

**Technical Details**

* Project built using Java 21

**Updates**

**Getting Started**

To get started with the game, simply download the current release via GitHub releases.

**Contributing**

We welcome contributions to the project! If you'd like to contribute code, please submit a pull
request with a clear description of the changes you've made. If you have any questions or
suggestions, feel free to open an issue on the project's GitHub page.

**License**

The Settlers game project is licensed under the MIT License. See the `LICENSE` file for details.

**Credits**
@MoritzD04
@CuzImAram
@Ruben-M-K
@sixteenlines
@EmilAltmann
@SimonBecker612
@AndreaGering

