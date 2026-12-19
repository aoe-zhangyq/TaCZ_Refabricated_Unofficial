"""Build a local HandTest3 copy from BSL_v10.1.9_Metal_Gloss.zip.

Run python scripts/build_bsl_handtest3.py PATH_TO_ZIP and select the new pack
in Iris. This optional effect applies to all first-person LabPBR gold and
aluminium surfaces in the Overworld. No shader pack is bundled with the mod.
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
    source = parser.parse_args().source
    output = source.with_name(source.stem + "_HandTest3.zip")
    settings = output.with_suffix(".zip.txt")
    if output.exists() or settings.exists():
        parser.error("HandTest3 output already exists. Use a separate directory.")
    snippet = Path(__file__).with_name("bsl_handtest3.glsl").read_text(encoding="utf-8")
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
