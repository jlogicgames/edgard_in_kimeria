# sedge-low: a small tuft that closes a gap at the waterline.
canvas 16 16 0 0
glyph m reeds.txt blade-mid
glyph l reeds.txt blade-short-left
glyph r reeds.txt blade-short-right
glyph foot reeds.txt foot-small
recolour mb m bcd abc
put l 0 5
put mb 4 4
put m 7 1
put r 8 3
put foot 3 10
piece sedge-low 1 1 plain
