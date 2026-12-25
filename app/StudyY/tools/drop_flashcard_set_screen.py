"""Bo spec 'cl_flashcard_set_root' — no KHONG phai man hinh.

Layout `s03_flashcard_set_fragment.xml` la mot CARD cao 64dp (tieu de + so the +
chevron), duoc `<include>` ben trong man Thu vien the. No khong co header, khong
co noi dung rieng, khong the dung mot minh lam man hinh.

Neu de lai thi:
  - registry co mot "man hinh" ma khong ai toi duoc
  - nav graph co destination render ra dung mot card 64dp o goc man hinh
  - test do phu bao "mo coi" mai mai

Bam vao card trong thu vien di thang toi mat truoc the (da noi trong
gen_orphan_routes.py), dung nhu nguoi dung mong doi.

Cach dung:
    python drop_flashcard_set_screen.py [--write]
"""

import io
import json
import os
import re
import sys

sys.stdout.reconfigure(encoding="utf-8", errors="replace")

MAIN = r"D:\temp\fe-connect\app\StudyY\app\src\main"
REGISTRY = os.path.join(MAIN, "assets", "screen_registry.json")
NAV = os.path.join(MAIN, "res", "navigation", "flashcard_nav.xml")

WRITE = "--write" in sys.argv

SPEC_ID = "cl_flashcard_set_root"


def main():
    data = json.load(io.open(REGISTRY, encoding="utf-8"))

    before = len(data)
    data = [s for s in data if s["id"] != SPEC_ID]
    removed = before - len(data)

    print(f"registry: {before} -> {len(data)} spec (xoa {removed})")

    # Xóa mọi route trỏ tới spec vừa xóa (không để lại đích chết)
    dangling = 0
    ids = {s["id"] for s in data}
    for s in data:
        keep = []
        for r in s["routes"]:
            if r.get("target") in ids or r.get("target") in ("", None):
                keep.append(r)
            else:
                print(f"  bo route chet: {s['id']}/{r['view']} -> {r['target']}")
                dangling += 1
        s["routes"] = keep

    print(f"bo {dangling} route tro toi dich khong con")

    # Xóa fragment trong nav graph
    nav = io.open(NAV, encoding="utf-8", errors="replace").read()
    pattern = re.compile(
        r"\n\s*<fragment\s*\n\s*android:id=\"@\+id/" + re.escape(SPEC_ID)
        + r"\"\s*\n\s*android:name=\"[^\"]+\"\s*/>")

    nav2, n = pattern.subn("", nav)
    print(f"nav graph: xoa {n} fragment")

    if not WRITE:
        print("(chay lai voi --write)")
        return

    io.open(REGISTRY, "w", encoding="utf-8", newline="\n").write(
        json.dumps(data, ensure_ascii=False, indent=2) + "\n")

    if n:
        io.open(NAV, "w", encoding="utf-8", newline="\n").write(nav2)

    print("da ghi")


if __name__ == "__main__":
    main()