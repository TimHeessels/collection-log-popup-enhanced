# Valuable drops: in-game checklist

Setup: Loot Tracker on, "Valuable drop popups" on. Set "Minimum value" to Low so ordinary drops trigger it.

## Basics
- [x] A drop above the minimum that is *not* a new slot shows a popup captioned "Valuable Drop".
- [x] With "Show rarity in caption" on, it reads e.g. "Rare Valuable Drop".
- [x] A stack reads "300 x Dragon bones", and the price is the whole stack's value.
- [ ] A long stacked name ("10,000 x Dragon dart tip") fits cleanly in both extended and compact layouts.
- [x] No progress fill on a valuable drop. The empty track still shows in extended layout.
- [x] Below-minimum loot and coins show no popup.
- [ ] Noted drops show once, merged with any unnoted stack from the same kill.
- [ ] Kill count and drop rate in the corners match the boss you killed, or are blank, never wrong.
- [ ] The tier colour follows value. Changing "Minimum value" takes effect on the next drop.

## Collection log always wins (the main risk)
- [x] A new clog slot from an NPC drop shows exactly one popup, the clog one, never a second "Valuable Drop".
- [ ] A later drop of that same item (slot already filled) shows a "Valuable Drop" popup.
- [ ] Barrows: a new slot shows only once.
- [ ] Clue casket: a new slot shows only once.
- [ ] ToB / ToA chest: a new slot shows only once.
- [ ] Other reward chests (Moons, Wintertodt, etc.): a new slot shows only once.
  - If any chest shows a second "Valuable Drop" popup, the 2-tick hold is too short. Grab the client log.
- [ ] A new-slot CoX purple with the censor on: nothing at raid end, one clog popup at the chest, no second popup.
- [ ] Eye of Ayak (or any "(uncharged)" slot) as a new slot shows one popup only.
- [ ] A clog slot and valuable loot from one kill: the clog popup shows first, and the valuable one queues after it.

## Toggles and edge cases
- [ ] With the option off there are no valuable popups at all, and clog popups are unchanged.
- [ ] Turning the option on with Loot Tracker off gives a chat warning.
- [ ] The same warning shows on login while Loot Tracker is off.
- [ ] After hopping worlds mid-session it still works.
- [ ] After logging out and in it still works, with no stale suppression.
- [ ] After disabling and re-enabling the plugin there are no leftover popups, and it still works.
- [ ] Sounds play per tier for valuable drops, and the clog sounds are unchanged.

## May need a decision
- [ ] Screenshots: expect none for valuable drops (the screenshot plugin keys off the game's clog popup). Is that fine?
- [ ] Popup spam: with a low minimum during fast kills, does the queue back up annoyingly?
- [ ] Regression: clog popups and screenshots behave exactly as before.

# Sound choice (PR 31) and config layout: in-game checklist

Setup: open the Audio section. Use "Preview popup" to trigger each tier.

## Sound dropdown
- [ ] "Unique per tier" (default): each tier plays its own sound, as before.
- [ ] "Common only": every tier plays the common sound.
- [ ] Each tier still plays at its own volume slider, not the chosen sound's tier's volume.
- [ ] Picking an option in the dropdown plays that sound straight away. "Unique per tier" plays nothing.
- [ ] A tier with "Play audio" unticked stays silent, whatever the dropdown says.
- [ ] A tier at volume 0 stays silent.
- [ ] Custom .wav override: with "Rare only" and a custom `rare.wav`, every tier plays the custom file.
- [ ] Bulk unlock SFX on: a multi-unlock plays one sound, the chosen one.
- [ ] Valuable drops play the chosen sound too.

## Config layout
- [ ] Audio and Text colours start collapsed, and expand normally.
- [ ] Chambers of Xeric censor is the last section, below Valuable drops.
- [ ] Existing saved settings (volumes, toggles, colours) are unchanged after updating.
- [ ] Turning "Valuable drop popups" on with Loot Tracker off still warns (that code was in the PR 31 merge conflict).
