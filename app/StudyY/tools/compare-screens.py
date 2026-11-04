import argparse
import json
from pathlib import Path

import numpy as np
from PIL import Image


def compare_screens(project, threshold):
    inventory = json.loads((project / "design/figma-inventory.json").read_text(encoding="utf-8"))
    rows = []
    for screen in inventory["screens"]:
        basename = screen["id"].replace(":", "_") + ".png"
        reference_path = project / "design/screenshots/figma" / basename
        actual_path = project / "design/screenshots/app" / basename
        with Image.open(reference_path) as reference, Image.open(actual_path) as actual:
            if reference.size != (393, 852) or actual.size != reference.size:
                raise ValueError(f"Unexpected dimensions for {screen['id']}: {reference.size}, {actual.size}")
            expected_pixels = np.asarray(reference.convert("RGB"), dtype=np.int16)
            actual_pixels = np.asarray(actual.convert("RGB"), dtype=np.int16)
        difference = np.abs(expected_pixels - actual_pixels)
        rows.append({
            "id": screen["id"],
            "name": screen["name"],
            "mean_absolute_error": round(float(difference.mean()), 4),
            "changed_pixel_percent": round(float((difference.max(axis=2) > threshold).mean() * 100), 4),
        })
    if len(rows) != 87:
        raise ValueError(f"Expected 87 pairs, found {len(rows)}")
    return {
        "pairs": len(rows),
        "viewport": "393x852",
        "channel_threshold": threshold,
        "mean_absolute_error": round(sum(row["mean_absolute_error"] for row in rows) / len(rows), 4),
        "mean_changed_pixel_percent": round(sum(row["changed_pixel_percent"] for row in rows) / len(rows), 4),
        "notes": "Raw RGB pixel metrics, not a pass/fail visual acceptance test. Font rasterization, shadows and fixtures may differ.",
        "screens": sorted(rows, key=lambda row: row["mean_absolute_error"], reverse=True),
    }


def main():
    parser = argparse.ArgumentParser(description="Compare local Android and Figma screenshots without modifying images.")
    parser.add_argument("--project", type=Path, default=Path(__file__).resolve().parents[1])
    parser.add_argument("--threshold", type=int, default=12)
    arguments = parser.parse_args()
    if not 0 <= arguments.threshold <= 255:
        parser.error("threshold must be between 0 and 255")
    report = compare_screens(arguments.project, arguments.threshold)
    output = arguments.project / "design/screenshots/comparison.json"
    output.write_text(json.dumps(report, ensure_ascii=False, indent=2) + "\n", encoding="utf-8")
    print(json.dumps({key: value for key, value in report.items() if key != "screens"}, ensure_ascii=False))
    for row in report["screens"][:12]:
        print(f"{row['id']}: MAE={row['mean_absolute_error']:.2f}, changed={row['changed_pixel_percent']:.2f}%")


if __name__ == "__main__":
    main()
