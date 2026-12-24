"""Bỏ spec 'cl_flashcard_set_root' — nó KHÔNG phải màn hình.

Layout `s03_flashcard_set_fragment.xml` là một CARD cao 64dp (tiêu đề + số thẻ +
chevron), được `<include>` bên trong màn Thư viện thẻ. Nó không có header, không
có nội dung riêng, không thể đứng một mình làm màn hình.

Nếu để lại thì:
  - registry có một "màn hình" mà không ai tới được
  - nav graph có destination render ra đúng một card 64dp ở góc màn hình
  - test độ phủ báo "mồ côi" mãi mãi

Bấm vào card trong thư viện đi thẳng tới mặt trước thẻ (đã nối trong
gen_orphan_routes.py), đúng như người dùng mong đợi.

Cách dùng:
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

    print(f"registry: {before} -> {len(data)} spec (xóa {removed})")

    # Xóa mọi route trỏ tới spec vừa xóa (không để lại đích chết)
    dangling = 0
    ids = {s["id"] for s in data}
    for s in data:
        keep = []
        for r in s["routes"]:
            if r.get("target") in ids or r.get("target") in ("", None):
                keep.append(r)
            else:
                print(f"  bỏ route chết: {s['id']}/{r['view']} -> {r['target']}")
                dangling += 1
        s["routes"] = keep

    print(f"bỏ {dangling} route trỏ tới đích không còn")

    # Xóa fragment trong nav graph
    nav = io.open(NAV, encoding="utf-8", errors="replace").read()
    pattern = re.compile(
        r"\n\s*<fragment\s*\n\s*android:id=\"@\+id/" + re.escape(SPEC_ID)
        + r"\"\s*\n\s*android:name=\"[^\"]+\"\s*/>")

    nav2, n = pattern.subn("", nav)
    print(f"nav graph: xóa {n} fragment")

    if not WRITE:
        print("(chạy lại với --write)")
        return

    io.open(REGISTRY, "w", encoding="utf-8", newline="\n").write(
        json.dumps(data, ensure_ascii=False, indent=2) + "\n")

    if n:
        io.open(NAV, "w", encoding="utf-8", newline="\n").write(nav2)

    print("đã ghi")


if __name__ == "__main__":
    main()