#!/usr/bin/env python3
"""Audit a uiautomator dump: tap-target size (48dp) and missing labels on clickable nodes.

A clickable node counts as labelled when it, or any descendant, carries text or a
content description (Compose merges child semantics into the clickable parent).

Usage: a11y_audit.py <ui.xml> <density-dpi>
"""
import re
import sys
import xml.etree.ElementTree as ET


def label_of(node: ET.Element) -> str:
    for candidate in node.iter():
        text = (candidate.get("text") or "").strip()
        desc = (candidate.get("content-desc") or "").strip()
        if text or desc:
            return text or desc
    return ""


def main() -> int:
    path, density = sys.argv[1], float(sys.argv[2])
    min_px = 48 * density / 160
    root = ET.parse(path).getroot()
    small = []
    unlabeled = []
    total = 0
    for node in root.iter():
        if node.get("clickable") != "true":
            continue
        total += 1
        bounds = re.match(r"\[(\d+),(\d+)\]\[(\d+),(\d+)\]", node.get("bounds", ""))
        if not bounds:
            continue
        x1, y1, x2, y2 = map(int, bounds.groups())
        width, height = x2 - x1, y2 - y1
        label = label_of(node)
        if width < min_px or height < min_px:
            small.append((node.get("class", "?").split(".")[-1], label, width, height))
        if not label:
            unlabeled.append((node.get("class", "?").split(".")[-1], node.get("resource-id", ""), node.get("bounds", "")))

    print(f"clickable nodes: {total}")
    print(f"tap targets below 48dp ({min_px:.0f}px at {density:.0f}dpi): {len(small)}")
    for cls, label, width, height in small:
        print(f"  {cls} {label!r} {width}x{height}px")
    print(f"clickable nodes without a label (self or descendants): {len(unlabeled)}")
    for cls, resource_id, bounds in unlabeled:
        print(f"  {cls} {resource_id} {bounds}")
    return 0


if __name__ == "__main__":
    sys.exit(main())
