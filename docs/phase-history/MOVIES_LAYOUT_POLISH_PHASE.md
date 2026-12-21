# Movies Library Layout Polish

## Design direction
The Movies library now follows the clean browsing structure used by RVH Music:
- Compact app header with sort/filter and display controls.
- A simple Movies / Series switch instead of a crowded row of multiple filter chips.
- Search remains directly below the section selector and can be cleared in-place.
- Sort, library filters, Garage Intelligence, and Focus Mode are grouped under one overflow-style control to keep the browsing surface calm.
- Movie grid uses a consistent two-column layout, matching Music's thumbnail density.
- Movie artwork cards use landscape 16:9 thumbnails, title, then quiet duration/folder metadata; resume progress remains a subtle overlay.
- Unmatched movie cards shown while browsing Series use the same grid card when Grid mode is selected, rather than unexpectedly switching to a horizontal list card.

## Preserved behavior
- Existing Movie / Series data derivation and playback callbacks remain unchanged.
- Sorting, All / In progress / Favorites / Watch later filters remain available in the consolidated menu.
- Grid / List display selection remains available.
- Long-press card actions, favorites, watch-later, recategorization, collection and details actions remain available.
- Garage Intelligence and Focus Mode remain accessible from the consolidated menu.

## Verification
- Source-level checks passed for the new default Movies landing tab, compact selector, consolidated sorting/filtering, two-column grid, clear-search action and consistent unmatched-movie card rendering.
- Android Gradle compilation was not run: this archive does not contain `gradle-wrapper.jar`, and no system Gradle executable is available in the environment.
