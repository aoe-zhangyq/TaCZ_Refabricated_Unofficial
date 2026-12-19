"""Build a local HandTest3 or HandTest4 copy from BSL_v10.1.9_Metal_Gloss.zip.

Run python scripts/build_bsl_handtest3.py PATH_TO_ZIP [--version 4] and select the new pack
in Iris. Both versions enhance first-person gold and aluminium in the
Overworld. Version 4 adds copper, chrome, silver and polished iron. No shader pack is bundled with the mod.
"""
from argparse import ArgumentParser
from pathlib import Path
from zipfile import ZIP_DEFLATED, ZipFile

HAND = "shaders/program/gbuffers_hand.glsl"
ANCHOR = b"#if (defined OVERWORLD || defined END) && defined ADVANCED_MATERIALS && SPECULAR_HIGHLIGHT > 0"
OPTIONS = "ADVANCED_MATERIALS=true\nALBEDO_METAL=true\nMETAL_SMOOTHNESS=0\n"


def main():
    parser = ArgumentParser(description=__doc__)
    parser.add_argument("source", type=Path)
    parser.add_argument("--version", choices=("3", "4"), default="3")
    args = parser.parse_args()
    source = args.source
    output = source.with_name(source.stem + f"_HandTest{args.version}.zip")
    settings = output.with_suffix(".zip.txt")
    if output.exists() or settings.exists():
        parser.error("HandTest output already exists. Use a separate directory.")
    snippet = Path(__file__).with_name(f"bsl_handtest{args.version}.glsl").read_text(encoding="utf-8")
    with ZipFile(source) as pack:
        hand = pack.read(HAND)
        if hand.count(ANCHOR) != 1 or b"hvRay" in hand or b"float stripDist" in hand:
            parser.error("Expected an unpatched BSL 10.1.9 Metal Gloss shader.")
        patched = hand.replace(ANCHOR, b"\n" + snippet.encode("utf-8") + ANCHOR)
        with ZipFile(output, "x", compression=ZIP_DEFLATED) as result:
            for entry in pack.infolist():
                data = patched if entry.filename == HAND else pack.read(entry)
                result.writestr(entry.filename, data)
    with settings.open("x", encoding="ascii", newline="\n") as config:
        config.write(OPTIONS)
    print(output)


if __name__ == "__main__":
    main()
