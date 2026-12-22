package com.dotstudio.frontgrid;

import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Path;

import java.util.ArrayList;
import java.util.Arrays;

/** Original, opaque game illustrations. Coordinates are arbitrary pixels of a drawing plane, not hardware. */
final class RosterArt {
    // Each line is a hand-drawn outline. A slash separates solid islands; gaps are deliberate.
    // These are external game silhouettes only, with no dimensions, mechanisms or cutaways.
    private static final String[] IDS={
        "quartz7","vortex-m","contour4","thunder2","binom","loom","prism","chime",
        "m24","scout","m16a1-sniper","svd","awp","m249","rpk","pecheneg",
        "m16","ak47","m4a4","hk416","g36c","aug","famas","ak74m","val","ak12","m4a1-m203","ak74-gp30",
        "double-barrel","winchester","spas12","m4super90","tmp","mp5","mp7a1","p90","ump45","bizon","duo-mac10",
        "pm","p228","glock","p99","deserteagle","usp","anaconda","duo-infinity","duo-deserteagle"
    };
    private static final String[] OUTER={
        // Eight originals: slide, open fang, floating foreline, squared hammer, split arcs, loop, fan, chime.
        "0,-19 20,-32 91,-32 100,-38 196,-37 205,-29 257,-27 270,-12 270,8 252,16 148,15 139,40 110,47 86,42 68,81 29,78 34,62 41,11 6,4",
        "0,-16 33,-26 74,-24 94,-42 157,-42 165,-51 204,-47 217,-29 279,-27 296,-16 336,-14 336,5 309,15 271,14 260,48 228,65 203,69 194,48 146,49 114,40 95,73 62,69 57,27 44,23 6,38",
        "0,-13 39,-29 89,-28 134,-46 206,-49 223,-37 308,-33 341,-21 426,-21 443,-28 452,-18 450,-7 430,-5 340,-7 307,18 237,18 227,69 200,83 176,70 193,19 165,17 152,37 127,40 110,28 85,66 52,66 52,55 64,18 4,42",
        "0,-7 18,-25 99,-15 125,-37 251,-39 276,-53 303,-46 315,-27 389,-26 416,-20 416,7 389,14 311,12 293,31 195,29 166,48 139,50 116,39 93,65 55,61 62,34 16,56 0,48",
        "0,-5 31,-32 86,-40 108,-29 180,-35 214,-64 270,-57 255,-34 322,-41 348,-25 330,-13 253,-20 276,4 335,9 347,23 320,34 274,30 231,11 197,31 166,41 146,64 111,68 100,56 113,17 80,17 64,43 22,48 4,28",
        "0,-12 44,-31 83,-30 107,-46 161,-42 180,-65 212,-83 249,-79 273,-61 282,-30 269,-15 324,-18 358,-10 358,9 328,13 275,7 239,32 197,31 186,61 154,72 149,44 125,36 97,62 63,66 58,14 9,37",
        "0,-2 23,-24 66,-28 91,-41 123,-37 157,-20 212,-23 276,-49 316,-56 342,-49 316,-31 289,-27 340,-31 378,-18 362,-2 324,0 288,-12 312,15 368,28 337,45 287,35 262,18 203,27 175,47 148,52 114,68 79,63 80,42 96,19 10,39",
        "0,-8 27,-25 83,-22 116,-39 159,-38 194,-72 217,-83 237,-71 267,-38 304,-35 342,-18 395,-17 403,-7 397,4 345,5 317,26 251,22 221,39 184,43 160,33 136,63 106,61 110,37 115,16 83,7 13,40 0,33",

        // Precision: individual back profiles and five differently sized glass bridges.
        "0,-11 20,-29 72,-23 130,-15 159,-27 181,-27 183,-53 170,-60 171,-70 192,-73 207,-63 220,-59 294,-59 318,-67 338,-63 340,-49 322,-42 303,-47 290,-44 273,-43 274,-24 324,-22 347,-14 474,-13 492,-19 501,-10 500,-2 484,2 343,2 321,16 168,16 145,31 117,33 105,25 73,47 27,55 5,46",
        "0,-9 16,-29 49,-25 67,-14 110,-8 128,-18 153,-28 171,-30 184,-38 188,-60 207,-63 218,-54 254,-57 262,-64 281,-57 284,-44 268,-39 248,-45 226,-42 225,-26 278,-24 307,-16 425,-14 438,-17 447,-12 448,-5 439,0 306,2 285,13 174,16 148,32 119,31 105,23 91,28 77,51 54,51 50,35 22,24 5,28 0,25",
        "0,-16 51,-34 115,-21 148,-21 164,-33 225,-33 229,-51 217,-56 216,-69 240,-75 257,-68 319,-68 336,-79 350,-72 351,-54 324,-48 304,-48 306,-32 357,-27 374,-14 486,-13 490,-17 506,-16 510,-10 508,-2 493,0 379,3 351,21 249,20 228,42 205,42 197,34 175,76 139,73 146,44 161,14 118,7 70,51 9,48",
        "0,-6 26,-25 82,-43 142,-36 156,-22 185,-24 194,-53 224,-56 246,-50 291,-49 309,-59 325,-58 333,-50 331,-39 305,-35 276,-35 269,-23 334,-23 355,-17 418,-18 439,-16 506,-17 518,-10 515,-4 498,-4 437,0 399,6 348,10 311,20 263,21 247,62 220,58 218,46 225,20 199,18 176,57 149,65 137,52 153,21 127,19 103,37 75,41 14,49 0,34",
        "0,-13 61,-22 118,-10 128,-32 156,-46 183,-46 187,-66 177,-78 177,-91 208,-93 221,-83 266,-82 291,-94 324,-95 343,-84 343,-67 328,-55 298,-56 282,-64 280,-42 349,-39 372,-22 473,-21 482,-30 510,-31 527,-22 527,5 500,14 477,8 375,7 356,28 278,22 263,59 228,59 220,43 231,22 200,21 174,72 141,70 134,55 155,20 117,27 81,54 11,57 0,34",

        "0,-8 49,-29 110,-30 139,-50 179,-47 197,-34 266,-37 286,-28 353,-25 363,-20 416,-20 429,-34 446,-35 450,-19 503,-18 510,-8 503,0 449,2 429,12 353,12 331,45 306,93 255,99 220,83 222,51 233,27 208,23 189,44 161,45 159,67 122,68 130,27 100,14 61,54 11,65 0,45",
        "0,-7 49,-22 83,-42 111,-43 126,-28 166,-28 180,-46 191,-43 201,-27 290,-28 316,-22 385,-21 406,-34 424,-36 431,-21 489,-21 506,-23 513,-14 506,-5 437,-4 421,3 361,6 334,16 288,16 292,46 284,84 259,101 222,106 207,92 235,81 248,54 248,17 215,9 198,45 161,48 148,39 127,77 90,73 102,28 85,19 53,37 5,38",
        "0,-14 30,-34 87,-29 110,-17 137,-46 172,-51 187,-42 189,-63 211,-70 251,-72 278,-53 324,-36 338,-30 381,-29 390,-21 443,-21 454,-31 467,-29 470,-21 523,-21 529,-11 521,1 464,1 437,12 386,14 372,64 328,64 313,85 280,91 238,89 213,74 213,30 179,26 161,45 128,47 109,69 74,69 88,32 65,12 21,55 0,52",

        // Rifles: full extents, raised bridges, distinct rear cutouts, compact bull shells, and fictional wave cheeks.
        "0,-18 100,-22 123,-17 144,-28 166,-27 177,-48 238,-51 268,-31 316,-34 350,-26 377,-25 390,-40 401,-43 408,-25 479,-25 486,-18 483,-10 409,-7 378,2 331,5 312,20 265,21 261,77 232,76 221,66 226,19 194,13 184,45 154,45 145,38 120,71 92,69 107,27 78,8 5,39 0,25",
        "0,-9 41,-33 96,-32 115,-20 144,-21 151,-33 167,-34 177,-42 197,-40 206,-33 277,-29 300,-26 329,-21 360,-21 371,-42 382,-42 387,-22 430,-22 441,-19 442,-9 432,-7 388,-7 364,4 317,12 282,16 286,42 278,70 256,91 218,99 210,85 234,74 249,47 246,15 216,11 200,42 172,42 164,34 141,70 107,68 113,30 111,9 79,10 43,34 5,37",
        "0,-10 22,-28 83,-29 95,-19 128,-19 142,-29 163,-29 172,-48 207,-48 219,-31 264,-31 281,-40 334,-38 350,-28 404,-25 414,-36 429,-34 431,-23 474,-22 486,-15 482,-6 432,-4 405,4 350,7 325,17 273,18 268,60 242,77 214,74 215,61 230,51 231,20 201,16 191,43 162,42 154,33 132,67 102,65 116,18 93,11 59,47 18,49 2,35",
        "0,-4 18,-26 83,-24 96,-11 135,-14 151,-39 176,-40 176,-50 241,-52 246,-43 284,-44 299,-51 349,-50 365,-41 382,-28 444,-28 451,-19 446,-10 387,-9 368,9 326,19 268,19 265,51 250,69 209,75 207,64 223,52 228,18 195,15 181,48 150,47 144,36 117,66 88,63 96,45 102,24 55,40 12,39",
        "0,-4 33,-37 78,-40 151,-22 173,-34 188,-33 202,-58 224,-63 302,-55 319,-45 343,-30 365,-26 380,-28 391,-23 392,-9 385,1 363,3 319,7 289,27 258,28 268,55 245,78 215,81 208,67 226,54 219,28 184,24 174,49 145,52 127,36 109,68 71,66 71,54 90,18 72,9 16,32 0,30",
        "0,-7 12,-23 48,-30 100,-25 130,-29 180,-27 197,-45 212,-51 275,-49 288,-42 283,-34 267,-34 268,-23 313,-24 334,-17 364,-18 369,-30 380,-30 384,-17 436,-18 449,-12 449,-5 438,1 386,0 363,8 315,10 293,23 252,22 229,52 203,54 193,45 164,70 123,73 109,65 120,48 132,26 103,21 80,55 54,56 49,49 61,24 12,36 0,24",
        "0,-9 12,-28 89,-28 147,-18 171,-41 187,-60 218,-63 300,-63 322,-56 344,-30 408,-28 424,-16 472,-16 483,-7 478,1 424,2 399,13 347,17 307,18 287,48 255,49 242,35 228,21 211,23 183,60 149,61 146,51 167,32 146,24 109,17 70,52 16,54 0,43",
        "0,-15 22,-30 108,-31 132,-21 150,-25 175,-25 191,-37 221,-36 229,-28 272,-31 294,-27 335,-26 355,-19 387,-20 399,-41 412,-42 417,-21 465,-21 480,-19 484,-10 479,-3 416,-4 398,5 358,8 335,20 278,20 285,53 271,69 247,82 218,77 212,66 244,52 249,34 239,19 198,14 184,43 154,43 144,35 121,75 85,73 88,55 102,20 82,12 52,42 6,42",
        "0,-9 18,-29 76,-35 113,-23 136,-22 147,-31 203,-32 217,-29 245,-29 251,-39 281,-37 293,-29 440,-28 456,-23 458,2 439,13 294,12 259,18 219,20 205,49 169,51 152,37 132,67 98,68 104,46 125,12 96,9 61,29 27,47 0,41",
        "0,-12 29,-29 85,-29 112,-14 148,-14 158,-39 185,-39 199,-52 254,-50 264,-39 312,-41 337,-34 350,-25 426,-25 439,-35 453,-32 455,-24 499,-24 510,-13 503,-4 456,-3 436,6 379,6 354,20 296,21 304,52 290,78 261,90 224,85 221,73 239,69 252,56 255,21 221,18 206,45 175,50 165,39 140,77 102,77 105,66 119,29 94,23 61,39 20,42 0,30",
        "0,-7 27,-27 70,-28 98,-14 131,-17 140,-30 206,-33 209,-50 245,-47 263,-33 332,-34 353,-25 402,-24 422,-35 438,-34 440,-22 479,-22 489,-11 481,-5 440,-4 420,5 387,7 391,29 371,43 330,43 307,33 305,18 259,19 250,72 214,76 209,64 220,19 188,16 171,46 139,47 132,35 108,70 73,70 81,51 94,20 67,11 18,40 0,38",
        "0,-15 25,-31 98,-29 117,-18 156,-17 170,-34 197,-40 224,-31 277,-30 294,-25 340,-26 358,-15 391,-20 407,-41 421,-40 422,-19 469,-21 483,-16 484,-8 473,-2 423,-1 403,9 380,12 369,43 339,54 310,39 313,21 278,20 284,49 270,77 237,91 205,84 202,72 228,62 240,45 239,20 199,13 183,42 157,46 143,35 119,70 83,70 88,49 104,16 71,13 43,37 4,42",

        // Shotguns: twin short prongs, an open curled loop, a raised hook, and a long stepped front.
        "0,-4 19,-17 64,-9 94,-14 117,-25 146,-35 181,-35 215,-26 260,-26 266,-32 397,-34 413,-29 415,-20 401,-15 270,-16 267,-8 400,-10 414,-6 416,5 402,10 271,10 242,21 171,21 141,46 123,48 106,36 83,45 61,66 37,68 28,58 35,48 50,35 53,24 33,20 7,32 0,24",
        "0,-12 21,-26 66,-22 116,-5 152,-10 166,-28 194,-28 212,-22 309,-21 326,-28 453,-28 467,-32 484,-30 486,-20 476,-16 332,-14 309,6 258,16 243,31 217,54 187,61 150,54 128,37 131,23 141,17 125,17 99,44 59,67 18,74 0,51",
        "0,-8 23,-31 104,-20 144,-22 148,-39 130,-58 110,-56 112,-72 136,-78 162,-64 181,-39 207,-36 238,-45 277,-46 313,-33 328,-24 415,-22 433,-31 448,-26 451,-18 443,-5 332,-4 317,19 232,27 185,23 168,48 152,49 138,43 119,81 84,77 88,54 102,25 66,19 42,46 4,48",
        "0,-6 31,-24 86,-22 126,-14 144,-27 161,-29 177,-43 191,-43 205,-49 245,-45 257,-33 337,-31 352,-39 445,-39 467,-28 477,-17 476,-8 455,4 394,4 365,24 311,30 204,24 187,50 155,52 141,38 118,81 82,78 88,54 101,16 77,12 44,30 13,47 0,40",

        "0,-22 16,-32 51,-32 66,-41 170,-41 184,-28 222,-26 228,-15 223,1 199,13 161,13 161,45 146,78 120,80 111,68 118,45 90,47 79,34 75,13 59,12 38,77 9,75 14,49 24,13 0,8",
        "0,-7 37,-26 77,-25 99,-15 133,-25 145,-39 204,-38 216,-32 232,-46 260,-45 271,-28 304,-26 317,-42 331,-41 335,-26 366,-26 372,-17 368,-8 334,-6 303,8 262,18 272,41 263,67 243,81 218,78 219,61 232,52 233,30 227,16 193,15 176,43 149,44 139,36 118,76 83,73 88,56 103,18 82,13 48,34 7,38",
        "0,-11 14,-25 56,-27 79,-31 92,-43 123,-43 130,-53 188,-54 197,-47 239,-48 253,-40 263,-28 301,-28 310,-18 307,-8 291,-3 264,0 262,53 250,70 224,72 222,63 234,52 235,20 220,12 185,17 183,57 171,81 145,84 137,73 149,42 148,18 119,15 110,35 81,37 76,25 56,18 8,30",
        "0,-17 16,-34 44,-43 121,-44 136,-54 230,-54 251,-45 285,-41 311,-28 328,-23 365,-21 379,-14 378,-4 364,4 329,6 317,32 294,56 251,68 177,72 94,70 43,62 16,47 2,26",
        "0,-11 13,-24 94,-28 112,-17 134,-16 154,-32 192,-33 200,-44 229,-42 242,-31 286,-31 301,-34 336,-31 347,-23 382,-23 393,-17 391,-6 379,-3 345,-3 328,11 278,13 276,70 264,84 229,81 226,68 228,15 197,15 184,43 153,44 139,33 116,75 81,74 84,55 94,18 78,8 18,42 0,37",
        "0,-11 27,-31 94,-30 106,-21 134,-22 156,-38 185,-37 203,-27 236,-28 253,-29 270,-25 296,-26 302,-41 321,-41 327,-24 372,-25 386,-18 387,-7 374,1 335,1 330,24 309,41 264,49 224,49 201,30 180,23 161,52 128,52 115,43 96,73 59,71 62,54 76,17 60,12 8,40 0,33",
        "0,-24 14,-40 153,-41 163,-50 198,-47 209,-29 238,-28 243,-18 237,-1 210,12 174,16 160,33 159,72 143,83 118,82 115,70 119,41 94,43 83,27 82,12 68,11 59,47 41,73 13,71 16,49 26,11 5,4",

        // Sidearms: individual grips and caps, plus two independent paired profiles.
        "0,-12 9,-23 31,-31 66,-28 82,-24 177,-24 195,-19 201,-8 199,3 187,10 127,9 118,26 104,37 78,36 66,33 63,70 28,70 23,62 24,15 7,10",
        "0,-9 18,-26 79,-30 94,-37 158,-39 197,-36 219,-29 235,-19 241,-9 237,1 222,11 156,12 147,34 132,43 106,43 87,35 73,42 48,85 16,83 18,67 38,24 29,11 10,10",
        "0,-22 11,-36 125,-36 133,-35 245,-35 253,-30 254,3 243,9 176,10 169,28 143,38 111,42 89,34 83,41 79,89 36,87 35,76 39,18 8,14 0,5",
        "0,-4 20,-25 32,-27 46,-45 69,-45 82,-30 98,-33 109,-50 134,-48 153,-33 194,-30 217,-26 239,-22 255,-12 257,2 243,13 216,10 189,11 174,21 163,37 150,52 125,60 103,55 85,44 79,49 86,60 74,65 81,75 69,88 33,85 30,74 42,62 38,55 45,39 54,16 32,19 11,15",
        "0,-8 13,-31 92,-33 109,-47 235,-48 259,-39 283,-27 287,-9 284,9 254,15 156,14 146,47 118,53 94,46 82,52 68,93 27,91 20,76 33,24 19,15 4,12",
        "0,-17 23,-30 58,-32 64,-44 85,-44 94,-31 218,-32 227,-48 243,-48 253,-33 273,-27 292,-23 295,-7 281,2 270,3 260,16 158,19 149,45 122,52 98,48 81,40 66,81 30,80 25,65 39,17 11,12",
        "0,-4 19,-21 50,-19 65,-32 81,-40 95,-56 133,-56 149,-44 159,-29 185,-29 192,-39 211,-41 222,-29 278,-28 295,-22 296,-7 283,5 161,8 149,33 133,44 113,50 95,47 79,38 75,62 55,90 20,90 5,76 9,62 29,40 39,15 17,15 3,9",
        "0,-18 20,-31 59,-30 80,-38 100,-38 121,-26 187,-26 197,-30 214,-24 234,-15 231,-1 216,11 140,11 139,33 123,47 106,48 89,39 81,47 59,92 29,89 19,73 33,35 40,15 13,12",
        "0,-9 17,-34 86,-35 107,-50 238,-52 260,-44 277,-30 288,-26 294,-12 292,7 279,17 169,14 159,45 129,53 108,46 84,51 69,94 26,94 22,82 33,48 37,15 9,12"
    };
    private static final String[] HOLES={
        "85,17 131,17 124,31 111,35 89,30",
        "94,4 127,1 152,4 155,21 139,32 116,29 100,20/206,14 234,10 248,19 236,33 212,39 200,31",
        "13,2 68,-6 88,-4 74,8 28,24/126,14 151,17 145,28 133,29/161,-36 200,-37 214,-31 158,-31",
        "132,16 170,17 157,31 143,34",
        "125,11 167,8 170,22 151,32 131,27",
        "183,-37 196,-57 217,-68 241,-61 259,-45 254,-29 238,-19 211,-18 193,-23/124,13 154,12 149,31 131,34",
        "124,21 164,19 174,30 153,42 129,36",
        "198,-47 217,-66 245,-45 235,-44/152,16 193,16 181,31 160,31",
        "119,4 150,2 142,19 123,22/193,-50 202,-50 219,-49 244,-49 253,-46 253,-29 194,-30",
        "117,0 151,1 146,13 125,23/199,-43 211,-45 217,-39 217,-29 190,-29/14,-9 56,-8 81,2 77,12 57,21 31,15",
        "180,10 221,9 212,31 189,30/239,-56 268,-56 291,-59 291,-37 243,-37",
        "24,3 81,-22 124,-20 118,-4 69,24 37,29/173,16 198,15 188,33 179,39/217,-41 249,-40 260,-39 256,-24 208,-25",
        "104,5 142,-2 136,14 110,23/193,13 220,11 214,27 198,34/202,-65 228,-71 264,-71 269,-47 200,-47",
        "122,10 153,8 146,27 128,26/25,6 79,-15 103,-8 88,8 35,35",
        "150,15 191,14 183,29 166,34 151,27",
        "157,13 201,12 192,35 168,34/185,-48 203,-57 237,-57 254,-49 230,-47 202,-44",
        "159,12 185,9 179,31 161,34/183,-39 231,-41 249,-33 179,-34",
        "158,11 192,11 187,29 171,30",
        "24,4 62,-16 82,-15 74,-2 40,22/161,13 185,12 185,28 175,32 163,28",
        "17,8 59,-16 82,-15 77,-4 35,27/153,17 178,14 174,29 158,34",
        "17,2 47,-24 78,-25 100,-16 81,-7 33,18/158,19 174,15 171,30 159,36/206,-49 220,-52 295,-44 306,-38 211,-40",
        "147,14 194,11 207,24 195,40 170,44 151,36/215,-38 261,-39 259,-29 214,-28",
        "191,-44 218,-50 299,-50 314,-42 326,-33 197,-33/246,17 293,17 281,34 255,35",
        "138,9 170,10 167,26 154,31/24,-15 73,-16 90,-12 78,-3 23,21",
        "14,5 55,-18 84,-16 78,-4 33,29/153,10 191,9 187,30 170,35 154,29",
        "30,0 69,-15 83,-9 72,7 30,27/175,14 202,14 193,31 179,38 170,29",
        "32,1 61,-15 75,-12 67,9 32,26/145,14 168,13 163,34 150,34",
        "158,15 184,15 173,29 160,32",
        "109,19 137,17 131,30 120,34 110,30",
        "144,26 174,23 222,21 220,31 204,42 186,48 162,43 150,37",
        "132,15 162,15 159,37 142,35",
        "141,18 175,17 174,34 160,39 143,31",
        "79,14 111,14 108,30 95,38 81,28",
        "150,15 173,14 168,29 154,33",
        "75,9 106,10 103,24 87,26/190,16 223,15 217,32 201,34",
        "90,14 110,5 155,4 177,13 183,29 169,48 139,53 108,46 93,35/211,22 228,13 259,14 272,28 267,41 245,47 223,43 211,36",
        "24,4 65,-16 96,-16 96,-6 71,8 28,22/153,12 187,12 179,28 167,32 153,26",
        "114,14 153,15 152,34 139,41 121,35",
        "85,12 111,12 106,28 92,31",
        "73,13 111,12 107,23 94,28 77,25",
        "99,16 142,16 132,30 117,33 101,28",
        "107,14 151,14 143,25 133,31 110,29",
        "106,20 153,18 151,33 139,44 119,44 104,34",
        "108,16 141,17 134,33 120,37 105,32",
        "104,18 144,19 137,36 125,39 107,33",
        "80,15 137,13 139,23 124,35 106,40 88,35 79,27",
        "92,14 130,12 126,30 117,36 101,33",
        "113,15 150,16 141,33 125,38 111,32"
    };

    // Surface accent anchors are purely graphic: x, y, per-entry contrast grammar.
    private static final int[][] BADGES={
      {164,-9,4},{185,-11,2},{240,-13,1},{225,-12,4},{210,-10,8},{215,1,6},{221,-1,7},{247,-8,6},
      {254,-9,3},{238,-6,9},{284,-9,1},{293,-8,2},{282,-15,3},
      {279,-11,9},{246,-10,7},{285,-10,8},
      {256,-9,1},{251,-9,2},{278,-9,4},{273,-9,5},{252,-8,6},{222,-3,8},{292,-8,9},{259,-9,2},
      {241,-10,3},{281,-11,5},{273,-9,7},{295,-8,8},
      {247,-10,4},{272,-5,2},{274,1,5},{273,-9,7},
      {149,-11,4},{201,-9,2},{174,-10,5},{217,-6,9},{238,-9,4},{213,-9,3},{156,-11,8},
      {150,-8,3},{174,-11,2},{180,-9,1},{179,-8,7},{198,-15,4},{189,-10,5},{136,-11,6},{174,-11,8},{191,-15,4}
    };

    private static final int INK=0xff121b22, DARK=0xff202c35, STEEL=0xff5d707b, PALE=0xffe6f4f3;
    private static final class Edge {
        final float ax,ay,bx,by,length,outX,outY;
        final boolean hole;
        Edge(float ax,float ay,float bx,float by,float winding,boolean hole){
            this.ax=ax;this.ay=ay;this.bx=bx;this.by=by;
            length=(float)Math.hypot(bx-ax,by-ay);
            outX=winding*(by-ay)/Math.max(.001f,length);outY=winding*(ax-bx)/Math.max(.001f,length);
            this.hole=hole;
        }
    }
    static final class Figure {
        final String id;
        final float[][] outs, holes;
        final int detail,slot;
        final float bx, by, lo, hi, top, bottom, tipY, twinX, twinY;
        final float gripX,gripY,supportX,supportY;
        final boolean twin, compact;
        final Edge[] edges;
        Figure(int i){
            slot=i;id=IDS[i];outs=split(OUTER[i]);holes=split(HOLES[i]);
            bx=BADGES[i][0];by=BADGES[i][1];detail=BADGES[i][2];
            compact=i==0||i==38||i>=39;
            twin=i==38||i==46||i==47;
            twinX=i==38?15:i==46?38:i==47?28:0;
            twinY=i==38?28:i==46?16:i==47?37:0;
            float left=10000,right=-10000,a=10000,b=-10000;
            final ArrayList<Edge> list=new ArrayList<>(40);
            for(float[] shell:outs){
                for(int j=0;j<shell.length;j+=2){
                    left=Math.min(left,shell[j]);right=Math.max(right,shell[j]);
                    a=Math.min(a,shell[j+1]);b=Math.max(b,shell[j+1]);
                }
                outline(list,shell,false);
            }
            for(float[] cut:holes)outline(list,cut,true);
            edges=list.toArray(new Edge[0]);
            Arrays.sort(edges,(p,q)->Float.compare(q.ax+q.bx,p.ax+p.bx));
            lo=left;hi=right;top=a;bottom=b;
            float z1=10000,z2=-10000;
            for(float[] poly:outs){
                for(int j=0;j<poly.length;j+=2){
                    if(poly[j]>=hi-8){
                        z1=Math.min(z1,poly[j+1]);z2=Math.max(z2,poly[j+1]);
                    }
                }
            }
            tipY=(z1+z2)*.5f;
            StudioPropProfiles.Shape studio=StudioPropProfiles.of(i,this);
            gripX=lo+(hi-lo)*studio.grip;
            gripY=contact(gripX,tipY+(bottom-tipY)*(compact?.35f:.23f));
            supportX=lo+(hi-lo)*studio.hand;
            supportY=contact(supportX,tipY+(bottom-tipY)*.02f);
        }
        private void outline(ArrayList<Edge> list,float[] p,boolean hole){
            float area=0;
            for(int j=0;j<p.length;j+=2){
                int k=(j+2)%p.length;area+=p[j]*p[k+1]-p[k]*p[j+1];
            }
            float sign=(area<0?-1f:1f)*(hole?-1:1);
            for(int j=0;j<p.length;j+=2){
                int k=(j+2)%p.length;list.add(new Edge(p[j],p[j+1],p[k],p[k+1],sign,hole));
            }
        }
        /** Find an actual colored interval at the artist's horizontal hand contact. */
        private float contact(float x,float wanted){
            float[] intersections=new float[edges.length];int n=0;
            for(Edge e:edges)if((e.ax<=x&&x<e.bx)||(e.bx<=x&&x<e.ax))
                intersections[n++]=e.ay+(x-e.ax)*(e.by-e.ay)/(e.bx-e.ax);
            Arrays.sort(intersections,0,n);
            float best=Float.POSITIVE_INFINITY,y=tipY;
            for(int i=1;i<n;i+=2){
                float lo=intersections[i-1],hi=intersections[i];
                float trim=Math.min(5,(hi-lo)*.28f);
                float picked=StudioPropProfiles.clamp(wanted,lo+trim,hi-trim);
                if(Math.abs(picked-wanted)<best){best=Math.abs(picked-wanted);y=picked;}
            }
            return y;
        }
    }
    private static final Figure[] FIGURES=figures();
    private static Figure[] figures(){
        if(IDS.length!=48||OUTER.length!=IDS.length||HOLES.length!=IDS.length||BADGES.length!=IDS.length)
            throw new IllegalStateException("48 expected art figures");
        Figure[] figs=new Figure[IDS.length];
        for(int i=0;i<figs.length;i++)figs[i]=new Figure(i);
        return figs;
    }
    static Figure figure(int id){return FIGURES[id];}
    private static float[][] split(String s){
        String[] parts=s.split("/");
        float[][] all=new float[parts.length][];
        for(int j=0;j<all.length;j++){
            String[] bits=parts[j].trim().split("[ ,]+");
            all[j]=new float[bits.length];for(int i=0;i<bits.length;i++)all[j][i]=Float.parseFloat(bits[i]);
        }
        return all;
    }

    interface Project {
        float imageX(float x,float y,float side);
        float imageY(float x,float y,float side);
    }
    private static final class Brush {
        final Path path=new Path(), mask=new Path();
        int base,light,faint,mark,low;
        void ring(Path p,float[] a,Project u,float side){
            if(u==null){
                p.moveTo(a[0],a[1]);
                for(int i=2;i<a.length;i+=2)p.lineTo(a[i],a[i+1]);
            }else{
                p.moveTo(u.imageX(a[0],a[1],side),u.imageY(a[0],a[1],side));
                for(int i=2;i<a.length;i+=2)p.lineTo(u.imageX(a[i],a[i+1],side),u.imageY(a[i],a[i+1],side));
            }
            p.close();
        }
        void shape(Figure f,Project u,float side){
            mask.rewind();mask.setFillType(Path.FillType.EVEN_ODD);
            for(float[] a:f.outs)ring(mask,a,u,side);
            for(float[] a:f.holes)ring(mask,a,u,side);
        }
        void drawing(Canvas c,Paint p,int colour){
            p.setStyle(Paint.Style.FILL);p.setColor(colour);c.drawPath(path,p);
        }
        void poly(Canvas c,Paint p,int colour,float... xy){
            path.rewind();path.setFillType(Path.FillType.WINDING);
            ring(path,xy,null,0);drawing(c,p,colour);
        }

    }
    private static final ThreadLocal<Brush> BRUSH=new ThreadLocal<Brush>(){
        @Override protected Brush initialValue(){return new Brush();}
    };
    private RosterArt(){}
    private static int mix(int a,int b,float f){
        int r=a>>>16&255,g=a>>>8&255,k=a&255;
        return 0xff000000|((r+Math.round(((b>>>16&255)-r)*f))<<16)
            |((g+Math.round(((b>>>8&255)-g)*f))<<8)|(k+Math.round(((b&255)-k)*f));
    }

    private static void tone(Brush b,Arsenal.Skin s,boolean echo){
        b.base=mix(s.base,STEEL,.13f);
        b.low=mix(b.base,INK,.61f);b.faint=mix(b.base,INK,.32f);
        b.light=mix(b.base,PALE,.47f);b.mark=mix(s.accent,PALE,.13f);
        if(echo){
            b.base=mix(b.base,INK,.25f);b.low=mix(b.low,INK,.18f);
            b.faint=mix(b.faint,INK,.24f);b.light=mix(b.light,INK,.36f);b.mark=mix(b.mark,INK,.36f);
        }
    }
    private static void decal(Canvas c,Paint p,Brush b,Project v,int pigment,float... xy){
        if(v==null){b.poly(c,p,pigment,xy);return;}
        b.path.rewind();b.path.setFillType(Path.FillType.WINDING);
        b.ring(b.path,xy,v,1f);b.drawing(c,p,pigment);
    }
    /** Each finish rides the same illustrated surfaces on the hero card and in the hand. */
    private static void panels(Canvas c,Paint p,Brush b,Figure f,Project v,Arsenal.Skin s,
                               boolean detail,boolean ghost){
        StudioPropProfiles.Shape style=StudioPropProfiles.of(f);
        float w=f.hi-f.lo,x=f.lo+w*style.panel,y=f.by,r=w*.15f;
        float start=x-r*1.55f,end=x+r*1.55f;
        float midHeight=y+((style.finish==StudioPropProfiles.COWL)?9:4);
        // Long shadow plane and a narrow isolated light-break. No global pasted sticker.
        decal(c,p,b,v,b.faint,f.lo-2,y+7,start,y+4,end,midHeight,f.hi+1,midHeight-1,
              f.hi+1,f.bottom+1,f.lo-2,f.bottom+1);
        switch(style.finish){
            case StudioPropProfiles.STRATA:
                decal(c,p,b,v,b.light,start,y-26,x+r*.50f,y-22,end+r*.22f,y-11,end,y-8,x-r*.20f,y-15,start-r*.10f,y-19);
                decal(c,p,b,v,b.low,x-r*.92f,y+2,end,y+6,end-r*.25f,y+15,x-r*.65f,y+12);
                break;
            case StudioPropProfiles.COWL:
                decal(c,p,b,v,b.low,start,y-15,start+r*.48f,y-12,end,y-14,end+r*.38f,y+1,end,y+14,x-r*.89f,y+17);
                decal(c,p,b,v,b.light,start+r*.24f,y-21,end-r*.15f,y-21,end+r*.16f,y-13,start+r*.47f,y-11);
                break;
            case StudioPropProfiles.CUTS:
                decal(c,p,b,v,b.low,start,y-8,x-r*.65f,y-21,end,y-19,end-r*.28f,y+11,x-r*.88f,y+19);
                decal(c,p,b,v,b.light,x-r*.75f,y-26,end,y-24,end-r*.18f,y-18,x-r*.89f,y-19);
                break;
            case StudioPropProfiles.LENS:
            case StudioPropProfiles.LOOP:
                decal(c,p,b,v,b.low,x-r*1.17f,y+4,x-r*.87f,y-14,end-r*.40f,y-19,end,y-8,end-r*.17f,y+5,x+r*.17f,y+12,x-r*.72f,y+16);
                decal(c,p,b,v,b.light,x-r*.64f,y-20,x+r*.69f,y-24,x+r*1.20f,y-19,x-r*.90f,y-14);
                break;
            case StudioPropProfiles.TWIN:
                decal(c,p,b,v,b.low,start,y-15,end,y-12,end+r*.32f,y-2,x-r*.4f,y-5);
                decal(c,p,b,v,b.light,x+r*.06f,y+1,end+r*.23f,y+1,end,y+7,x-r*.44f,y+8);
                break;
            case StudioPropProfiles.FOLD:
                decal(c,p,b,v,b.low,start,y-13,x-r*.78f,y-22,end,y-16,end-r*.36f,y+16,x+r*.14f,y+9,x-r*.91f,y+12);
                decal(c,p,b,v,b.light,x-r*1.07f,y-19,x-r*.72f,y-27,x+r*.64f,y-24,x+r*.97f,y-19,x-r*.56f,y-22);
                break;
            default:
                decal(c,p,b,v,b.low,start,y-12,end,y-14,end,y+8,end-r*.38f,y+16,x-r*.74f,y+17,start,y+10);
                decal(c,p,b,v,b.light,start+r*.13f,y-22,end-r*.23f,y-23,end,y-17,start+r*.16f,y-17);
        }
        if(!ghost){
            if(v==null)Arsenal.paintHeldFinish(c,p,s,detail,x,y,1.10f);
            else{
                float gx=v.imageX(x,y,1),gy=v.imageY(x,y,1);
                float angle=(float)Math.toDegrees(Math.atan2(v.imageY(x+20,y,1)-gy,v.imageX(x+20,y,1)-gx));
                // Screen stamp follows the projected panel without turning emblems upside down.
                if(angle>90)angle-=180;if(angle<-90)angle+=180;
                c.save();c.translate(gx,gy);c.rotate(angle);
                Arsenal.paintHeldFinish(c,p,s,detail,0,0,.81f);
                c.restore();
            }
        }
        if(style.finish==StudioPropProfiles.LENS){
            // A cold glint only where the silhouette already has a raised art feature.
            float crest=f.top+8,rail=f.by-32;
            if(rail-crest>6){
                float xx=f.lo+w*.44f;
                decal(c,p,b,v,mix(b.light,b.mark,.45f),xx-w*.15f,crest,xx+w*.25f,crest,
                      xx+w*.24f,crest+3.4f,xx-w*.15f,crest+4f);
                decal(c,p,b,v,mix(b.base,b.low,.40f),xx-w*.13f,crest+7,xx+w*.24f,crest+8,
                      xx+w*.20f,crest+13,xx-w*.12f,crest+11);
            }
        }
        if(detail&&!ghost){
            // Deliberate last surviving highlights; change grouping with the art family, not the skin.
            float fwd=Math.min(f.hi-w*.08f,end+w*.026f),dy=style.finish==StudioPropProfiles.STRATA?-.9f:1.75f;
            int n=2+f.detail%3;
            for(int i=0;i<n;i++){
                float xx=fwd+i*w*.018f;
                decal(c,p,b,v,i==0?b.mark:b.faint,xx,y-9+i*dy,xx+w*.005f,y-9+i*dy,
                   xx+w*.019f,y+3+i*dy,xx+w*.013f,y+3+i*dy);
            }
        }
    }
    private static void paintSide(Canvas c,Paint p,Figure f,Arsenal.Skin s,Brush a,boolean detail,boolean neutral,boolean ghost){
        a.shape(f,null,0);
        if(neutral){p.setColor(0xffe7edec);p.setStyle(Paint.Style.FILL);c.drawPath(a.mask,p);return;}
        tone(a,s,ghost);
        p.setColor(INK);p.setStyle(Paint.Style.STROKE);p.setStrokeWidth(3.2f);c.drawPath(a.mask,p);
        p.setColor(a.base);p.setStyle(Paint.Style.FILL);c.drawPath(a.mask,p);
        c.save();c.clipPath(a.mask);
        panels(c,p,a,f,null,s,detail,ghost);
        // White catch only on truly upward facets, including the big distinct roof silhouettes.
        for(Edge e:f.edges){
            if(e.outY>-.42f||e.length<10f)continue;
            c.drawLine(e.ax-e.outX*2,e.ay-e.outY*2,e.bx-e.outX*2,e.by-e.outY*2,edgePaint(p,a,e,ghost));
        }
        c.restore();
    }
    /** One original painted lateral face in illustrator coordinates. The studio bakes
     * only this layer; silhouettes, openings, badges and skins still belong to this class. */
    static void paintStudioFace(Canvas canvas, Paint paint, int slot, int skin, boolean detail){
        Figure f=FIGURES[slot];
        paintSide(canvas,paint,f,Arsenal.ALL[slot].skins[skin],BRUSH.get(),detail,false,false);
    }
    private static Paint edgePaint(Paint p,Brush b,Edge e,boolean far){
        p.setStyle(Paint.Style.FILL);p.setStrokeWidth(e.hole?1.9f:2.9f);
        p.setColor(mix(b.base,b.light,far?.18f:e.hole?.37f:.75f));return p;
    }

    static void side(Canvas c,Paint p,int slot,int style,float left,float top,float width,float height,
                     boolean detail,boolean quiet,boolean neutral){
        if(width<14||height<14)return;
        Figure a=FIGURES[slot];Arsenal.Weapon w=Arsenal.ALL[slot];
        if(!w.id.equals(a.id))throw new IllegalStateException("Art order mismatch: "+w.id);
        quiet=quiet&&w.supportsQuietModule&&!neutral;
        float minX=a.lo-2,maxX=a.hi+a.twinX+(quiet?67:0)+2;
        float minY=a.top-a.twinY-2,maxY=a.bottom+2;
        float fit=a.compact?.71f:w.group==Arsenal.SMG?.79f:.85f;
        float z=Math.min(width*fit/(maxX-minX),height*.84f/(maxY-minY));
        final boolean aa=p.isAntiAlias();final Paint.Style st=p.getStyle();final Paint.Cap cp=p.getStrokeCap();
        final float sw=p.getStrokeWidth();final int color=p.getColor();
        Brush b=BRUSH.get();
        c.save();p.setAntiAlias(true);
        c.translate(left+width*.50f-z*(minX+maxX)*.50f,top+height*.48f-z*(minY+maxY)*.50f);
        c.scale(z,z);
        if(a.twin){
            c.save();c.translate(a.twinX,-a.twinY);paintSide(c,p,a,w.skins[style],b,detail,neutral,true);c.restore();
        }
        paintSide(c,p,a,w.skins[style],b,detail,neutral,false);
        if(quiet){
            c.save();c.translate(a.hi-1,a.tipY);c.rotate(90);
            QuietModuleArt.draw(c,p,0,0,true,QuietModuleState.IDLE,0,detail);c.restore();
        }
        c.restore();p.setAntiAlias(aa);p.setStyle(st);p.setStrokeCap(cp);p.setStrokeWidth(sw);p.setColor(color);
    }

    static void held(Canvas c,Paint p,Figure f,Project u,Arsenal.Skin s,boolean detail,boolean farHand){
        Brush b=BRUSH.get();tone(b,s,farHand);
        b.shape(f,u,-1);p.setStyle(Paint.Style.FILL);p.setColor(b.low);c.drawPath(b.mask,p);
        for(Edge e:f.edges){
            float ax=u.imageX(e.ax,e.ay,-1),ay=u.imageY(e.ax,e.ay,-1);
            float bx=u.imageX(e.bx,e.by,-1),by=u.imageY(e.bx,e.by,-1);
            float cx=u.imageX(e.ax,e.ay,1),cy=u.imageY(e.ax,e.ay,1);
            // Signed projected cross: retain the visible walls, including vertical noses
            // and the inner edge of carved negative spaces; the other backfaces disappear.
            float cross=(bx-ax)*(cy-ay)-(by-ay)*(cx-ax);
            float winding=e.outX*(e.by-e.ay)-e.outY*(e.bx-e.ax);
            if(cross*winding<-.06f||e.length<.05f)continue;
            float shade=StudioPropProfiles.clamp(.43f-.49f*e.outY+.23f*e.outX,.08f,.98f);
            int face=mix(e.hole?b.low:b.faint,e.hole?b.base:b.light,shade);
            band(c,p,b,u,e,-1,.76f,face);
            if(!e.hole)band(c,p,b,u,e,.76f,1,mix(face,shade>.52f?b.light:INK,.57f));
        }
        b.shape(f,u,1);p.setColor(INK);p.setStyle(Paint.Style.STROKE);p.setStrokeWidth(1.5f);c.drawPath(b.mask,p);
        p.setColor(b.base);p.setStyle(Paint.Style.FILL);c.drawPath(b.mask,p);
        c.save();c.clipPath(b.mask);
        panels(c,p,b,f,u,s,detail,farHand);
        for(Edge e:f.edges)if(e.outY<-.55f&&e.length>16f) {
            float y=e.ay-e.outY*2.7f,y2=e.by-e.outY*2.7f;
            c.drawLine(u.imageX(e.ax-e.outX*2.7f,y,1),u.imageY(e.ax-e.outX*2.7f,y,1),
                u.imageX(e.bx-e.outX*2.7f,y2,1),u.imageY(e.bx-e.outX*2.7f,y2,1),edgePaint(p,b,e,farHand));
        }
        c.restore();
    }
    private static void band(Canvas c,Paint p,Brush b,Project u,Edge e,float from,float to,int pigment){
        b.path.rewind();b.path.setFillType(Path.FillType.WINDING);
        b.path.moveTo(u.imageX(e.ax,e.ay,from),u.imageY(e.ax,e.ay,from));
        b.path.lineTo(u.imageX(e.bx,e.by,from),u.imageY(e.bx,e.by,from));
        b.path.lineTo(u.imageX(e.bx,e.by,to),u.imageY(e.bx,e.by,to));
        b.path.lineTo(u.imageX(e.ax,e.ay,to),u.imageY(e.ax,e.ay,to));
        b.path.close();b.drawing(c,p,pigment);
    }
}
