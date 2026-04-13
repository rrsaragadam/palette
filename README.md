# cs346_mywardrobe

# Description

Palette
An app to collate your personal clothing wardrobe for easy access.

Team 102-05
We are a 4 person team

    Raj Saragadam rsaragad@uwaterloo.ca
    Josh Dietrich j7dietri@uwaterloo.ca
    Gian Pineda gpineda@uwaterloo.ca
    Sam Yao s2yao@uwaterloo.ca


## Screenshot
![Home Page Logo](https://git.uwaterloo.ca/rsaragad1/cs346_mywardrobe/-/raw/main/Screenshot_20260403_122124.png)

## MermaidJS UML Diagram
```mermaid
classDiagram
direction LR

namespace Presentation {
  class MainActivity {
    +onCreate()
  }

  class MainApp {
    +sessionLoaded
    +currentUserProfileId
    +currentUserProfile
    +viewedProfile
  }

  class Wardrobe {
    +loadClothing()
    +toggleFavourite()
    +deleteClothingItem()
  }

  class Outfits {
    +loadOutfits()
    +toggleFavourite()
    +togglePublic()
    +deleteOutfit()
  }

  class OutfitCreatorRoute {
    +selectedPaletteUuid
    +slotItemIds
    +slotColors
    +saveOutfit()
  }

  class Palettes {
    +loadPalettes()
    +deletePalette()
  }

  class PaletteSelectorScreen {
    +filterColors
    +loadNextPage()
    +selectPalette()
  }

  class PaletteCreatorPage {
    +paletteName
    +colourCards
    +savePalette()
  }

  class pictureColourPickerScreen {
    +selectedColor
    +selectedCategory
    +saveClothingItem()
  }

  class ProfileScreen {
    +loadProfile()
    +updateProfile()
    +loadPublicOutfits()
  }

  class SearchProfilesScreen {
    +searchProfiles()
    +selectProfile()
  }
}

namespace Domain {
  class UserProfile {
    +id
    +name
    +pfpUrl
    +bio
    +metadata
  }

  class ClothingItem {
    +id
    +imageURL
    +primaryColor
    +metadata
    +isFavourite
  }

  class Outfit {
    +id
    +clothingItemIds
    +paletteId
    +tags
    +isPublic
    +isFavourite
    +metadata
    +profileId
  }

  class Palette {
    +uuid
    +colors
    +metadata
  }

  class PaletteColors {
    +primary
    +secondary
  }

  class ClothingItemCategory {
    +HAT
    +SHIRT
    +PANTS
    +SHOES
    +NULL
  }

  class UserRepository {
    +getRange()
    +getLoggedInUser()
    +getCurrentUserId()
    +getProfile()
    +createProfile()
    +setProfileData()
    +uploadProfilePicture()
  }

  class ClothingItemRepository {
    +getRange()
    +getRangeByColorTarget()
    +getClothingItem()
    +createClothingItem()
    +setClothingItemMeta()
    +toggleClothingItemFavourite()
    +deleteClothingItem()
  }

  class OutfitRepository {
    +getRange()
    +getOutfit()
    +getClothingItems()
    +getPalette()
    +createOutfit()
    +updateOutfit()
    +toggleOutfitFavourite()
    +toggleOutfitPublic()
    +deleteOutfit()
    +getPublicOutfitforUser()
  }

  class PaletteRepository {
    +getRange()
    +getRangeByTargetColors()
    +getPalette()
    +getColors()
    +createPalette()
    +setColors()
    +setPaletteMeta()
    +deletePalette()
  }
}

namespace Persistence {
  class SupabaseUserRepository
  class DatabaseClothingItemRepository
  class SupabaseOutfitRepository
  class SupabasePaletteRepository
  class UserRepository
  class ClothingItemRepository
  class OutfitRepository
  class PaletteRepository
}

MainActivity --> MainApp : launches

MainApp --> Wardrobe : navigates to
MainApp --> Outfits : navigates to
MainApp --> OutfitCreatorRoute : navigates to
MainApp --> Palettes : navigates to
MainApp --> PaletteSelectorScreen : navigates to
MainApp --> PaletteCreatorPage : navigates to
MainApp --> pictureColourPickerScreen : navigates to
MainApp --> ProfileScreen : navigates to
MainApp --> SearchProfilesScreen : navigates to

MainApp --> UserRepository : creates/injects
MainApp --> ClothingItemRepository : creates/injects
MainApp --> OutfitRepository : creates/injects
MainApp --> PaletteRepository : creates/injects

Wardrobe --> ClothingItemRepository : depends on
Outfits --> OutfitRepository : depends on
Outfits --> ClothingItemRepository : depends on
OutfitCreatorRoute --> ClothingItemRepository : depends on
OutfitCreatorRoute --> OutfitRepository : depends on
OutfitCreatorRoute --> PaletteRepository : depends on
Palettes --> PaletteRepository : depends on
PaletteSelectorScreen --> PaletteRepository : depends on
PaletteCreatorPage --> PaletteRepository : depends on
pictureColourPickerScreen --> ClothingItemRepository : depends on
ProfileScreen --> SupabaseUserRepository : depends on
ProfileScreen --> OutfitRepository : depends on
ProfileScreen --> ClothingItemRepository : depends on
SearchProfilesScreen --> UserRepository : depends on

UserRepository --> UserProfile : manages
ClothingItemRepository --> ClothingItem : manages
ClothingItemRepository --> ClothingItemCategory : depends
OutfitRepository --> Outfit : manages
PaletteRepository --> Palette : manages
PaletteRepository --> PaletteColors : manages

Outfit --> ClothingItem : stores item ids for
Outfit --> Palette : stores palette id for
Palette *-- PaletteColors : contains

SupabaseUserRepository ..|> UserRepository
DatabaseClothingItemRepository ..|> ClothingItemRepository
SupabaseOutfitRepository ..|> OutfitRepository
SupabasePaletteRepository ..|> PaletteRepository
```

## Video:
https://youtube.com/shorts/Ow91h5_A-Oo?feature=share

## Acknowledgements: 
- Compressor: https://github.com/zetbaitsu/compressor
- ColorPicker: https://github.com/skydoves/colorpicker-compose

## Releases: 
Version 1.0.0 Release: https://git.uwaterloo.ca/rsaragad1/cs346_mywardrobe/-/wikis/Releases/1.0.0

# Project Information

[team contract]( https://git.uwaterloo.ca/rsaragad1/cs346_mywardrobe/-/wikis/uploads/6957387753797c4b28a58c4c433b2e0b/Team_Contract__LAB102-5.pdf )

[Project Proposal](https://git.uwaterloo.ca/rsaragad1/cs346_mywardrobe/-/wikis/Project-Proposal)

[Meeting Minutes](https://git.uwaterloo.ca/rsaragad1/cs346_mywardrobe/-/wikis/Notes)

[Team Reflections](https://git.uwaterloo.ca/rsaragad1/cs346_mywardrobe/-/wikis/Team-Reflections)

# User Guide

# Design Document

![ERD Diagram](image.png)