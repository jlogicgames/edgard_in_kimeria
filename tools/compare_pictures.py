#!/usr/bin/env python3
"""Compare two folders of room pictures pixel by pixel (#977): the before and after of a change of the maps.

    ./gradlew :lwjgl3:roomPictures -Pout=<folder> -Plevels=<level>,<level>
    python3 tools/compare_pictures.py <before> <after>

Prints each picture that differs (how many pixels, and the box round them) or exists on one side only, and exits with 1 if there is one.
"""
import argparse
from pathlib import Path

from PIL import Image, ImageChops


def difference(before, after):
    """None when the two pictures are equal, else what differs, in words."""
    one, two = Image.open(before).convert('RGB'), Image.open(after).convert('RGB')
    if one.size != two.size:
        return f'size {one.size} and {two.size}'
    change = ImageChops.difference(one, two)
    box = change.getbbox()
    if box is None:
        return None
    red, green, blue = change.split()
    most = ImageChops.lighter(ImageChops.lighter(red, green), blue)
    return f'{one.width * one.height - most.histogram()[0]} pixels in {box}, by up to {most.getextrema()[1]}'


def compare(before, after):
    """[(picture, what differs)] over the pictures of both folders that are in either; an empty folder is an error, not a pass."""
    names = {folder: {p.name for p in Path(folder).glob('*.png')} for folder in (before, after)}
    for folder, found in names.items():
        if not found:
            raise SystemExit(f'{folder}: no pictures')
    found = []
    for name in sorted(names[before] | names[after]):
        missing = [str(folder) for folder in (before, after) if name not in names[folder]]
        what = f'not in {missing[0]}' if missing else difference(Path(before) / name, Path(after) / name)
        if what:
            found.append((name, what))
    return found, len(names[before] | names[after])


def main():
    parser = argparse.ArgumentParser(description='Compare two folders of room pictures pixel by pixel.')
    parser.add_argument('before')
    parser.add_argument('after')
    folders = parser.parse_args()
    found, total = compare(folders.before, folders.after)
    for name, what in found:
        print(f'{name}: {what}')
    print(f'{total - len(found)} of {total} pictures are equal')
    return 1 if found else 0


if __name__ == '__main__':
    raise SystemExit(main())
