# 0015 Theme tokens and the royal key

## Context

Screens must not hard-code colours. The look must change with the era. The player needs one key to open the royal screen.

## Decision

- A theme is a JSON file, `assets/civilizations/themes/<era>.json`, with a `colours` object. Colours are `#RRGGBB` or `#AARRGGBB`.
- Required tokens: `ink`, `ink_muted`, `positive`, `negative`, `accent`, `surface`. The medieval theme also has `frame`, `frame_light`, `panel` and `banner_text`.
- `Theme.forEra` loads the file from the resource manager. An unknown era uses `medieval`.
- Screens read colours only through `Theme.colour(token)`. `ThemeLintTest` fails on a literal colour in the screen sources and on a token that no theme defines.
- The screens use owo components in Java. Texture and font tokens wait for the final art.
- The royal key is rebindable, default `J`. Vanilla does not bind `J`.

## Consequences

- A new era needs one JSON file with the same tokens.
- A theme change takes effect after a restart, because `Theme` caches per era.
