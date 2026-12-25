"""Mo rong screen_registry.json voi cac man hinh moi + route.

Giu nguyen 21 spec cu (ScreenRegistryTest khoa con so 21 -> se cap nhat test
sau). Them spec cho cac man hinh vua sinh, va route cho ca man hinh cu.

Cach dung:
    python gen_registry.py           # bao cao
    python gen_registry.py --write   # ghi file
"""

import io
import json
import os
import sys

sys.stdout.reconfigure(encoding="utf-8", errors="replace")

ASSET = r"D:\temp\fe-connect\app\StudyY\app\src\main\assets\screen_registry.json"
WRITE = "--write" in sys.argv

sys.path.insert(0, r"D:\temp\fe-connect\app\StudyY\tools")
from gen_screens import SCREENS, ROUTES, EXTRA_ROUTES_ON_EXISTING, EXISTING_CLASS, MODULES

# spec id -> (tên hiển thị đầy đủ, primary)
NAMES = {sid: label for sid, lay, mod, label in SCREENS}


def build():
    old = json.load(io.open(ASSET, encoding="utf-8"))
    by_id = {s["id"]: s for s in old}

    added = 0
    for sid, lay, mod, label in SCREENS:
        if sid in by_id:
            continue
        by_id[sid] = {
            "id": sid,
            "name": f"SCREEN {sid} | {label}",
            "module": mod,
            "layout": lay,
            "background": "#fff6f8fd",
            "kind": "page",
            "routes": [],
            "primary": False,
            "designWidth": 393,
            "designHeight": 852,
            "parent": "",
        }
        added += 1

    # route: gộp với route đã có, không ghi đè route cũ cùng view
    route_changed = 0
    for sid, pairs in ROUTES.items():
        if sid not in by_id:
            continue
        spec = by_id[sid]
        existing = {r["view"] for r in spec["routes"]}
        for view, target in pairs:
            if view in existing:
                continue
            spec["routes"].append({
                "view": view,
                "target": target,
                "action": "navigate",
                "label": "",
            })
            route_changed += 1

    for sid, pairs in EXTRA_ROUTES_ON_EXISTING.items():
        if sid not in by_id:
            continue
        spec = by_id[sid]
        existing = {r["view"] for r in spec["routes"]}
        for view, target in pairs:
            if view in existing:
                continue
            spec["routes"].append({
                "view": view,
                "target": target,
                "action": "navigate",
                "label": "",
            })
            route_changed += 1

    old_ids = {o["id"] for o in old}
    ordered = [by_id[s["id"]] for s in old if s["id"] in by_id]
    new_ids = [i for i in by_id if i not in old_ids]
    ordered += [by_id[i] for i in sorted(new_ids)]

    return ordered, added, route_changed


def main():
    data, added, route_changed = build()

    print(f"spec cu: 21")
    print(f"spec moi: {added}")
    print(f"tong   : {len(data)}")
    print(f"route moi: {route_changed}")

    # kiểm tra target có tồn tại
    ids = {s["id"] for s in data}
    bad = []
    for s in data:
        for r in s["routes"]:
            t = r.get("target") or ""
            if r["action"] == "navigate" and t and t not in ids:
                bad.append((s["id"], r["view"], t))
    print(f"\ntarget khong ton tai: {len(bad)}")
    for sid, view, t in bad:
        print(f"  {sid} / {view} -> {t}")

    if not WRITE:
        print("\n(chay lai voi --write)")
        return

    io.open(ASSET, "w", encoding="utf-8", newline="\n").write(
        json.dumps(data, ensure_ascii=False, indent=2) + "\n")
    print(f"\nda ghi {ASSET}")


if __name__ == "__main__":
    main()