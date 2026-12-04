# Bundled report font

Noto Sans SC TrueType, fixed at weight 400 using fontTools 4.63.0 from the upstream variable font. SIL Open Font License 1.1 is included in OFL.txt; the original copyright metadata is retained inside the font.

Source: https://github.com/notofonts/noto-cjk/blob/f8d157532fbfaeda587e826d4cd5b21a49186f7c/Sans/Variable/TTF/Subset/NotoSansSC-VF.ttf

Upstream SHA-256: d68bafcb48a2707749396aa12bbbd833cb70401f3a9a689fd2902c7e0d295964

Bundled regular font SHA-256: bcd511b7fa20dfb86b972fd806f4233923b9ab60503d080e6d42d0afabff380e

Reproduce with: `python3 -m fontTools.varLib.instancer NotoSansSC-VF.ttf wght=400 --output=NotoSansSC-Regular.ttf`.

Downloaded 2026-09-12 for reproducible Chinese PDF rendering. PDFBox embeds a subset in each PDF; report export never fetches a remote font.
