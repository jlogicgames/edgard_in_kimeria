# Water plants of the Swamp: how the sheet is made

`reeds.txt` and `water.txt` hold the drawings, every row typed by hand (blocks under `# name`). Each `*.spec` is a clump: a typed list of which drawing lies
where. [`stamp.py`](../../forest/near/stamp.py) only copies them together. After a change, replace that piece in [`plants.grid`](../plants.grid) with the text
printed by `python3 art/parallax/forest/near/stamp.py art/parallax/swamp/plants/<name>.spec`, then run `python3 tools/parallax_sprites.py swamp/plants`.
