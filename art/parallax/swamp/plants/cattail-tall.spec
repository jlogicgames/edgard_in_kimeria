# cattail-tall: three cattails, the tallest upright, one leaning each way, long blades that arch out of one foot.
canvas 32 64 0 0
glyph B reeds.txt head-big
glyph M reeds.txt head-mid
glyph S reeds.txt head-small
glyph up reeds.txt stem-up
glyph sr reeds.txt stem-right
glyph sl reeds.txt stem-left
glyph bl reeds.txt blade-left
glyph br reeds.txt blade-right
glyph fold reeds.txt blade-fold
glyph droop reeds.txt blade-droop
glyph l reeds.txt blade-short-left
glyph r reeds.txt blade-short-right
glyph foot reeds.txt foot
recolour foldb fold bcde abbc
recolour droopb droop bcde abbc
put foldb 16 36
put droopb 2 42
put up 14 16
put B 13 0
put sr 16 26
put M 20 15
put sl 6 34
put S 5 25
put bl 4 27
put br 16 33
put l 7 44
put r 18 46
put foot 6 55
piece cattail-tall 2 4 plain
