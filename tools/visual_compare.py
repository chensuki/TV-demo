from __future__ import annotations

import sys
from pathlib import Path

from PIL import Image, ImageChops, ImageFilter, ImageStat


REFERENCE_SIZE = (1280, 720)


def compare(reference_path: Path, runtime_path: Path, output_prefix: Path) -> float:
    reference = Image.open(reference_path).convert("RGB")
    runtime = Image.open(runtime_path).convert("RGB")
    if reference.size != REFERENCE_SIZE:
        raise ValueError(
            f"reference must be {REFERENCE_SIZE[0]}x{REFERENCE_SIZE[1]}, "
            f"got {reference.size[0]}x{reference.size[1]}",
        )
    original_runtime_size = runtime.size
    if runtime.size != reference.size:
        runtime = runtime.resize(reference.size, Image.Resampling.LANCZOS)

    output_prefix.parent.mkdir(parents=True, exist_ok=True)
    runtime_output = Path(f"{output_prefix}-runtime.png")
    overlay_output = Path(f"{output_prefix}-overlay.png")
    edges_output = Path(f"{output_prefix}-edges.png")

    runtime.save(runtime_output)
    Image.blend(reference, runtime, 0.5).save(overlay_output)

    reference_edges = reference.convert("L").filter(ImageFilter.FIND_EDGES)
    runtime_edges = runtime.convert("L").filter(ImageFilter.FIND_EDGES)
    Image.merge("RGB", (reference_edges, runtime_edges, runtime_edges)).save(edges_output)

    difference = ImageChops.difference(reference, runtime)
    channel_means = ImageStat.Stat(difference).mean
    mean_absolute_error = sum(channel_means) / len(channel_means)
    print(
        f"reference={reference.size[0]}x{reference.size[1]} "
        f"runtime={original_runtime_size[0]}x{original_runtime_size[1]} "
        f"rgb_mae={mean_absolute_error:.4f}",
    )
    return mean_absolute_error


def main(arguments: list[str]) -> int:
    if len(arguments) != 4:
        print(
            "usage: python tools/visual_compare.py "
            "<reference.png> <runtime.png> <output-prefix>",
            file=sys.stderr,
        )
        return 2
    compare(Path(arguments[1]), Path(arguments[2]), Path(arguments[3]))
    return 0


if __name__ == "__main__":
    raise SystemExit(main(sys.argv))
