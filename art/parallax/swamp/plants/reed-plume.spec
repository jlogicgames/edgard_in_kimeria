# reed-plume: common reeds with ragged drooping plumes, no cattail heads.
canvas 32 64 0 0
glyph P reeds.txt plume
glyph sr reeds.txt stem-right
glyph up reeds.txt stem-up
glyph sl reeds.txt stem-left
glyph bl reeds.txt blade-left
glyph br reeds.txt blade-right
glyph fold reeds.txt blade-fold
glyph l reeds.txt blade-short-left
glyph r reeds.txt blade-short-right
glyph foot reeds.txt foot
recolour Pb P cde bcd
put Pb 5 19
put sl 8 34
put up 12 16
put P 10 2
put sr 16 27
put P 18 12
put fold 17 38
put l 5 38
put r 14 36
put bl 3 28
put foot 7 55
piece reed-plume 2 4 plain
