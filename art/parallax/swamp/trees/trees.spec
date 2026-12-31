# What each picture in masters/ becomes (import_trees.py). OKLab ranges: docs/ART_DIRECTION.md, "The look of the Swamp".
note hills Swamp, the wooded hills behind every trunk (#781). Made by trees/import_trees.py from trees/masters: edit trees/trees.spec, not this file.
note hills Every hill stands on its piece's bottom row and thins out to nothing at both ends: two layers of them, half a turn apart, close the sky down to the water.
ramp hills hills 0.262 0.262 0.036 157 1
tree hills twin hills.png 1 104 hills
tree hills high hills.png 2 118 hills
tree hills low hills.png 3 80 hills

note haze Swamp, the farthest trunks in the mist (#781). Made by trees/import_trees.py from trees/masters: edit trees/trees.spec, not this file.
note haze Every tree stands on its piece's bottom row; one 272 px high is cut by the top of the picture and must reach above the view.
ramp haze haze 0.232 0.258 0.032 158 4
tree haze pole-tall-a haze.png 1 272 haze
tree haze stump haze.png 2 70 haze
tree haze pole-a haze.png 3 214 haze
tree haze pole-b haze.png 4 147 haze flip
tree haze pole-tall-b haze.png 5 272 haze flip
tree haze pole-c haze.png 6 175 haze

note thicket Swamp, dense stands of thin dead trees between the hills and the far wood (#781). Made by trees/import_trees.py from trees/masters: edit trees/trees.spec, not this file.
note thicket Every stand grows from one strip of mud on its piece's bottom row.
ramp thicket thicket 0.196 0.232 0.028 160 4
tree thicket stand-a thicket-1.png 1 112 thicket
tree thicket stand-b thicket-1.png 2 158 thicket
tree thicket stand-c thicket-1.png 3 96 thicket
tree thicket stand-d thicket-1.png 4 130 thicket
tree thicket birches-a thicket-2.png 1 152 thicket
tree thicket birches-b thicket-2.png 2 160 thicket
tree thicket birches-c thicket-2.png 3 140 thicket

note far Swamp, the dead trunks behind the middle wood (#781). Made by trees/import_trees.py from trees/masters: edit trees/trees.spec, not this file.
note far Every tree stands on its piece's bottom row; one 272 px high is cut by the top of the picture and must reach above the view.
ramp far far 0.180 0.214 0.025 162 5
tree far tall-a far-1.png 1 272 far
tree far snapped-a far-1.png 2 146 far flip
tree far twigs-a far-1.png 3 256 far
tree far stump-a far-1.png 4 90 far
tree far tall-b far-1.png 5 272 far flip
tree far fork far-2.png 1 208 far
tree far tall-c far-2.png 2 272 far
tree far stump-b far-2.png 3 85 far
tree far bent far-2.png 4 262 far flip
tree far snapped-b far-2.png 5 151 far
tree far limbs-a far-3.png 1 262 far
tree far limbs-tall far-3.png 2 272 far
tree far limbs-fork far-3.png 3 141 far
tree far limbs-b far-3.png 4 210 far

note mid Swamp, the middle wood (#781). Made by trees/import_trees.py from trees/masters: edit trees/trees.spec, not this file.
note mid Every tree stands on its piece's bottom row; one 288 px high is cut by the top of the picture and must reach above the view.
ramp mid mid 0.155 0.265 0.032 165 8
ramp mid fallen 0.200 0.345 0.032 165 8
rim mid mid 0.390 0.300 0.034 158
rim mid fallen 0.430 0.340 0.034 158
tree mid giant giant.png 1 288 mid
tree mid giant-stub giant-stub.png 1 288 mid
tree mid leaning leaning.png 1 288 mid
tree mid crooked crooked.png 1 246 mid
tree mid broken broken.png 1 160 mid
tree mid fallen fallen.png 1 44 fallen cut=10
tree mid crooked-r crooked.png 1 246 mid flip
tree mid broken-r broken.png 1 160 mid flip
tree mid fallen-r fallen.png 1 44 fallen cut=10 flip

note boughs Swamp, the mossy boughs in front of the play (#781). Made by trees/import_trees.py from trees/masters: edit trees/trees.spec, not this file.
note boughs Every bough is cut by its piece's top row, which must lie at or above the top of the view: wood never starts inside the picture.
ramp boughs boughs 0.080 0.380 0.056 128 7
rim boughs boughs 0.530 0.400 0.034 150
tree boughs bough-long bough-long.png 1 124 boughs
tree boughs bough-long-left bough-long.png 1 124 boughs flip
tree boughs bough-fork bough-fork.png 1 176 boughs
tree boughs bough-droop bough-droop.png 1 204 boughs
tree boughs bough-droop-left bough-droop.png 1 204 boughs flip
tree boughs moss-long moss-long.png 1 100 boughs
tree boughs moss-long-left moss-long.png 1 100 boughs flip
tree boughs moss-bough moss-bough.png 1 118 boughs
tree boughs moss-bough-left moss-bough.png 1 118 boughs flip
tree boughs moss-beard moss-beard.png 1 152 boughs
tree boughs moss-tuft moss-beard.png 1 116 boughs flip

note mirror Swamp, the middle wood upside down in the water (#781). Made by trees/import_trees.py from trees/masters: edit trees/trees.spec, not this file.
note mirror Every reflection hangs from its piece's top row, which lies on the row under its tree's foot.
ramp mirror drowned 0.100 0.150 0.030 170 4
tree mirror giant giant.png 1 288 drowned water=64
tree mirror giant-stub giant-stub.png 1 288 drowned water=64
tree mirror leaning leaning.png 1 288 drowned water=64
tree mirror crooked crooked.png 1 246 drowned water=64
tree mirror crooked-r crooked.png 1 246 drowned flip water=64
tree mirror broken broken.png 1 160 drowned water=64
tree mirror broken-r broken.png 1 160 drowned flip water=64
