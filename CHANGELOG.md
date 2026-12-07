# Changelog
All notable changes to this project will be documented in this file.

The format is based on [Keep a Changelog](https://keepachangelog.com/en/1.0.0/),
and this project adheres to [Semantic Versioning](https://semver.org/spec/v2.0.0.html).

## [2101.1.41]

### Added
* Huge improvements to the GUI widget layout engine
  * Added multiple new implementations of `WidgetLayout`: horizontal, vertical, flow, grid, stack
  * New horizontal layouts are far more powerful than the legacy `HORIZONTAL` and `VERTICAL` layouts
  * Added per-widget layout hints to set things like flex resizing, widget margins, size constraints...
  * Supports both top-down and bottom-up layout sizing
  * Fully backwards compatible for existing mods (FTB Quests, FTB Chunks etc.)
  * New `/ftblibrary test_layout_screen` (only available in dev environment) demo's the new layouts

### Changed
* F3+B (toggle widget debug display) now also works with a modal panel is open
  * Widget tooltips in debug mode now show debug color, as well as parent-relative position for the widget
* Added new `ConfirmationModal`, a modal panel alternative to the vanilla `ConfirmScreen`
  * Added some new methods in `BaseScreen` to conveniently open a confirmation modal
* Some modal panels (those which require data entry) no longer dismiss when clicked outside
  * Those panels now require you to either press Escape or click their Close button to dismiss

### Fixed
* Fixed `PartIcon` (nine-sliced drawing) not displaying correctly if a tint is applied
  * Also fixed issues with sync'ing `PartIcon`'s over the network
* Fixed widget mouse-over highlights still showing for widgets not in a modal panel, when a modal panel is showing
* Fixed trying to type the same text over a `TextBox` selection not doing anything
  * E.g. if the selection contained "1", you couldn't type "10" to replace it without clearing the selection first

## [2101.1.40]

### Added
* Support for webp image format, including animated .webp files
  * Added a `WebPIcon` class for static webp image display
  * Added a `AnimatedImageWidget` class to allow animated webp files to be embedded in GUIs
* Added `Icon#isAspectRatioResolved` method to handle icons which are async-loaded (e.g. the new `WebPIcon`)
* Added "resize" and "pause" icons
* Added `BaseValue#fromFileOnly` method
  * Can be applied to config values which may not be edited via GUI on client
  * Such values can only be read from the config file
  * While client config sync'ing requires player permission lvl 4, this is an extra defensive layer

### Changed
* Reworked image discovery to be properly texture-atlas-aware
  * The benefit here is that all textures atlases are properly scanned, and useful information like image aspect ratios are available
  * This will be of particular use to FTB Quests

### Fixed
* Adjusted modal panel drawing in `BaseScreen` so it's again safe to override `drawForeground` without need to call `super()`

## [2101.1.39]

### Fixed
* Hotfix: bad version of FTB XMod Compat in neoforge.mods.toml & fabric.mod.json

## [2101.1.38]

### Added
* Added a `AbstractButtonListScreen#ExtendedSearch` interface
  * Allows implementors to add custom search behavior for widgets in the list, in addition to standard widget title search
* Added `ColorValue` class for color configs, along with `SNBTConfig#addColor` method
* Added new `Button.Builder` class to provide much more flexibility in creating button widgets
* Added modal panel versions of item and fluid selector screens
  * Intended for use with menu-based screens, where switching screens would cause the menu to be closed
* Added `TextComponentUtils#isComponentEmpty` method
* Added `TooltipList#addAll` method taking a `Component...` argument
* Added `Panel#addAll` method taking a `Widget...` argument

### Changed
* `CurrencyProvider` abstraction layer now uses longs instead of ints
  * This is an API break! FTB XMod Compat 21.1.13 or later is needed to work with this
* Extracted `AbstractThreePanelScreen.BottomPanel` to its own `LowerButtonPanel` class for reusability

### Fixed
* Fixed several `MenuScreenWrapper` rendering problems
* Fixed some modal panel drawing issues, in conjunction with menu-based screens

## [2101.1.37]

### Changed
* `SyncConfigToServerPacket` now requires player permission level of 4 instead of 2
  * Tighter restriction is appropriate since editing server configs of mods is a server admin task, not game master
* The item selector GUI in JEI mode now ignores items in the `c:hidden_from_recipe_viewers` item tag

## [2101.1.36]

### Added
* Added `CursorType.MOVE`

### Fixed
* Fixed some numeric value handling in the NBT editor (thanks @BaklajanPremium)

## [2101.1.35]

### Fixed
* Fixed keymap modifier checks on NeoForge for keybindings which have no modifier
  * They were being matched even when a modifier key was pressed (caused issues with FTB Quests Tab & Shift-Tab behavior)

## [2101.1.34]

### Added
* Backport keymapping abstraction system from 26.1
  * Support for key modifiers on both NeoForge and Fabric (Fabric support requires the Amecs mod)
* Added `ConfigValue#setCanEdit` variant which takes a `BooleanSupplier`
  * Allows more for dynamic updating of config editor screen

### Changed
* Reworked panel scrolling to properly support vanilla's multi-axis scrolling (e.g. simultaneous X/Y scrolling via trackpad)

### Fixed
* Fixed a bug in MultilineTextBox causing widget to blank under certain circumstances (used by FTB Quests quest description editor)

## [2101.1.33]

### Changed
* String edit overlay popups are now a bit wider by default

### Added
* Added 3 new icons: "undo", "redo" and "keyboard"
* Added `DocsMod` and `DocsModRegistry` abstraction layer for calling out to documentation mods
* `ImageComponent` now has a a `click_action` field
* Added `Vec2` utility class

### Fixed
* Fixed a pose stack leak under some specific circumstances in the sidebar renderer

## [2101.1.32]

### Fixed
* Permission issues with NBT editing
* Fixed command execution from sidebar buttons wrongly stripping all `/` characters from command instead just first `/` character (thanks @FalAut)

## [2101.1.31]

### Changed
* Some minor visual GUI changes in a couple of places (text drawn with shadows, better widget alignment)
* Updated pt_br translation (thanks @PrincessStelllar)

### Fixed
* EnumSelectScreen now correctly saves values when inside a list (thanks @WinterWolfSV)

## [2101.1.30]

### Added
* Added support for read-only config viewing in `EditConfigScreen`
  * Can be used to allow regular non-admin players to see server configs but not edit them
* Select screen for enum-based config values now has better width and height (based on number of entries and max entry name length)

### Fixed
* Modal Panel gui elements didn't have their tick() method called via `BaseScreen`

## [2101.1.29]

### Fixed
* TextField widget text reflow now correctly accounts for scaling

## [2101.1.28]

### Fixed
* Cleaned up widget layout for the `AbstractButtonListScreen` selector screen
  * `EnumConfig` now uses `AbstractButtonListScreen` instead of deprecated (and buggy) `ButtonListBaseScreen`

## [2101.1.27]

### Added
* Added `pt_br` translation (thanks @PrincessStelllar)

### Fixed
* Fixed NBT Editor screen (`/ftblibrary nbtedit`) sending data to the server twice when changes applied

## [2101.1.26]

### Fixed
* Fixed NBT tags with an empty key being saved to invalid SNBT strings
* Resolved a couple of minor issues with the back button behaviour in GUI's

## [2101.1.25]

### Added
* Better extensibility for the NBT editing GUI system
  * Added a handler registration system for NBT edit response packets: `NBTEditResponseHandlers`
  * Made `FTBLibraryCommands.InfoBuilder` utility class public 
  * Allows other mods (e.g. FTB Teams) to register their own NBT editor handlers for their objects

### Fixed
* Fixed config edit screens not properly honouring explicit order for entries (set via `ConfigValue#setOrder`)

## [2101.1.24]

### Changed
* You can now override the previous screen from the base-screen to allow modified behaviour of the 'back' system.

## [2101.1.23]

### Fixed
* (Fabric only) fixed an issue causing access wideners to not be processed, leading to a startup crash outside dev environments

## [2101.1.22]

### Added
* Added 9-arg variant of `NetworkHelper#composite` for stream codec purposes
* Added client sync'ing for builtin gamestage provider (`EntityTagStageProvider`)
  * Can be used to sync vanilla entity tags to players
* Minor issue causing the context menu to sometimes not show all options based on row + column calculations due to rounding errors
* Added `ftb:rainbow` as a valid color to the component's color system
  * Causes text to cycle through colors like a rainbow
  * Also added a custom event `RegisterCustomColorEvent` to allow other mods to add new colors

### Fixed
* Registry Ops not being passed to the item stack on stack parsing
* A minor rounding issue on context menu row/column calculations causing some options to not show

## [2101.1.21]

### Added
* Moved some entity face loading code from FTB Chunks into FTB Library
  * Allows it to be also used by FTB Quests
  * This release will _not_ work with FTB Quests earlier than 2101.1.16, or FTB Chunks earlier than 2101.1.11!

## [2101.1.20]

### Added
* Added abstraction layer API for currency mods
  * Does nothing on its own; intended to be set up by FTB XMod Compat

## [2101.1.19]

### Added
* Added filtering to `ResourceConfigValue`, allowing extra custom filtering in resource selection screens
  * E.g. have the itemstack selection screen only allow blocks to be selected

### Fixed
* Make the `/ftblibrary day` and `night` commands act more like their vanilla counterparts
  * Better cross-mod compat

## [2101.1.18]

### Added
* Added `TextField#reflow` method (recalculate width/height/linecount after changing the text)

### Fixed
* Fixed pressing the "E" (inventory) key in some popup textfields causing the current screen to close
* The `Theme.drawHorizontalTab()` method now works again

## [2101.1.17]

### Added
* Added `pt_br` translation (thanks @Xlr11)

### Fixed
* Fix a client crash triggered by certain empty textures

## [2101.1.16]

### Added
* Added `SidebarButtonVisibility` packet to allow dynamic server-side control of sidebar button visibility

## [2101.1.15]

### Added
* Added support for an "environment_condition" field to sidebar JSON files
  * If non-empty, allows for control of sidebar button visibility via presence or absence of an environment variable
  * Use a "!" prefix to require the environment variable to _not_ be present

## [2101.1.14]

### Added
* Better search in resource selection GUIs
  * Can now use a space-separated list of terms, all of which must match
  * e.g. `@minecraft log` matches only vanilla logs

## [2101.1.13]

### Added
* Added new `EditConfigChoicePacket` network packet to support mods offering client & server config editing buttons/commands

## [2101.1.12]

### Added
* Config screens (including FTB Quests property editing) now have cleaner tooltip handling
  * Instead of every line showing tooltip info, each line now has a "i" info button on the left to show the tooltip
  * Reduces the distracting of big tooltips popping up and down when the mouse moves over a config screen

### Changed
* Added `ja_jp` translations (thanks @twister716)
* Updated `ru_ru` translations (thanks @BazZziliuS)

## [2101.1.11]

### Added
* Added the concept of startup configs to the new `ConfigManager` system
  * Startup configs are loaded at mod construction time, not sync'd and not intended for in-game editing

### Fixed
* Load client config a little earlier to avoid possible resource reloading accessing not-yet-loaded configs

## [2101.1.10]

### Added
* Added a new config system implementation. **IMPORTANT CHANGE** for modpack developers and server admins!
  * Existing system still works but is considered deprecated. So far, only FTB Library client config uses the new system
    * Other FTB mods will be migrated to the new system soon and similar notes will be added to their changelogs
  * Default configs are no longer loaded from `defaultconfigs/` - this folder is now **ignored** by FTB Library
  * Configs should be distributed by modpacks in the `config/` folder
  * Config overrides are also checked for in `local/` (client configs) and `<world>/serverconfig/` (server configs) and loaded from there in preference; server admins can use this to have custom local configuration if desired

### Fixed
* Fixed several atlas texture sizes which weren't 16x16

## [2101.1.9]

* Added a `Icon#aspectRatio()` method, which the image width / height
  * Returns 1 for most icon types, but image and atlas sprite icons may have a different aspect ratio
  * Logical image size is used, so animated textures will return the correct ratio

## [2101.1.8]

### Added
* Added a `Icon#getPixelBufferFrameCount()` method
  * Returns the number of animation frames in an atlas sprite icon, as controlled by .mcmeta file
  * Always returns 1 for non-atlas-sprite icons (including `AnimationIcon`, which is just a list of `Icon` !)

## [2101.1.7]

## Fixed
* Fixed some icons not rendering correctly 
  * Specifically, "empty" icons were rendering as white squares instead of falling back to an appropriate default in FTB Quests

## [2101.1.6]

### Fixed
* Fixed cross-mod compat issue causing crashes under some situations when players join

## [2101.1.5]

### Changed
* Overhauled and cleaned up many icon textures

### Fixed
* Fixed a client crash with certain inputs to IntTextBox (as used in FTB Chunks waypoint editing)

## [2101.1.4]

### Added
* Added a dropdown menu widget
* Exposed some more methods in `EditStringConfigOverlay`

### Changed
* Replaced `ContextMenu.CButton` with `ContextButton`

### Fixed
* Fixed `allowEditMode` in `TextBox` not applying in all situations
* Fixed items/fluids/images in respective resource search screens being jammed together too closely

## [2101.1.3]

### Fixed
* Fixed an issue in config loading/saving of certain data types (affects FTB Chunks minimap info settings)
* Added tr_tr translations (thanks @RuyaSavascisi)

## [2101.1.2]

### Fixed
* Fixed `/ftblibrary clientconfig` command not being usable without op perms

## [2101.1.1]

### Fixed
* Fixed a couple of minor GUI drawing artifacts in some screens

## [2101.1.0]

### Changed
* Updated to MC 1.21.1

### Added
* Sidebar buttons (from FTB Library and all mods which add buttons) are now all repositionable and toggleable
  * New sidebar button to open client config for FTB Library (can be used to hide sidebar entirely)
  * Client config can also be opened via `/ftblibrary clientconfig` command
