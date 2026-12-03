# status: a native mod's fields in a LAN world's status and in the server list's comparison

**Status:** filled by this module on Horizon Nightly 2026-11-04 (3fb4c31). Built and tested: not yet (see "Its test").

## What Horizon lacks

Game version 26.3, Horizon Nightly 2026-11-04 (3fb4c31).

Horizon builds its LAN world's status (`lan::Shared::status_json`) and reads the servers' status in the server list
(`net::ping`, `multiplayer.rs`) in Rust, and a native mod has no point where it can add a field to its own status or
read one in a server's. In the game a mod changes `MinecraftServer.buildServerStatus`, the `ServerStatus` codec, the
status pinger and the server entry's drawing. Mods seen stopping here: Better Compatibility Checker (a modpack's name
and version in the status, compared in the server list).

## How the module fills it

One support module and three hooks, no change to Horizon's source:

- `gap_status.rs`, a public child module of `horizon_client_lib::multiplayer`: the fields a native mod adds to its
  status (`set_extra`), and the fields the server list compares (`set_matches`: the status key, this game's value, the
  keys compared, and the tooltip's texts for the same and a different value).
- `gap_status_extra_hook.rs`, a cancellable HEAD hook on `lan::Shared::status_json` (it calls the function once more for its own status: the mixin tool takes no RETURN hook on a function with a nested `use`): the LAN world's status carries the added
  fields.
- `gap_status_ping_hook.rs`, a cancellable HEAD hook on `net::ping` (the same way): what a server's status says about each compared field is
  kept by its address.
- `gap_status_tooltip_hook.rs`, a cancellable HEAD hook on `multiplayer::Screen::draw_tooltip`: over a server's status
  icon, the tooltip is the ping's line and then the comparison's lines.

## How to turn it on

Add the module's `horizon-mixin.toml` to a mod bundle built for 3fb4c31, and set the fields from a native mod
(`horizon_client_lib::multiplayer::gap_status::set_extra`, `set_matches`) before the title screen. With none set the
three points do what Horizon does.

## Its test

`cargo test -p horizon-client-lib gap_status` (in a build with the module): the added fields, the comparison, the
texts. In the game: two games with the same modpack name and version: the second's server list says the LAN world's
pack is the same; with another version it says it isn't.

## What is still missing

- The mod's own icon in the server entry: the comparison shows in the status icon's tooltip only.
- A dedicated `horizon-server`'s status: only the client's LAN world gets the fields.
- The LAN discovery list (worlds found on the network) shows no comparison: only saved servers are pinged.
