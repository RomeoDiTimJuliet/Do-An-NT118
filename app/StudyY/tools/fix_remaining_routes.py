"""Noi 2 man hinh that con lai, va loai 1 spec trung lap.

1. cl_group_join_pass_root ("Tham gia phong voi mat khau")
   Vao tu nut "Tham gia" o man chi tiet nhom. Figma ghi route 422:1389 -> 422:1764;
   422:1764 chinh la man nhap mat khau.

2. cl_test_edit_settings_root ("Chinh sua bo kiem tra")
   Vao tu dong trang thai nhap o man Cai dat bo kiem tra ("40 cau hoi . Da luu
   ban nhap"). Phai bat clickable cho TextView do vi layout goc khong khai bao.

3. sv_auth_profile_edit_root — LOAI BO.
   No dung CHUNG layout voi sv_auth_profile_root va khong co nav destination.
   Man "Sua ho so" da duoc lam bang cach sua tai cho trong ProfileFragment
   (bam "Sua ho so" -> hien o nhap).

Cach dung:
    python fix_remaining_routes.py            # bao cao
    python fix_remaining_routes.py --write    # ghi
"""

import io
import json
import os
import re
import sys

sys.stdout.reconfigure(encoding="utf-8", errors="replace")

MAIN = r"D:\temp\fe-connect\app\StudyY\app\src\main"
LAYOUT = os.path.join(MAIN, "res", "layout")
REGISTRY = os.path.join(MAIN, "assets", "screen_registry.json")

WRITE = "--write" in sys.argv

# --- 1. route moi, khong can sua layout
NEW = [
    ("cl_group_details_root", "btn_group_join", "cl_group_join_pass_root"),
    ("cl_flashcard_set_root", "cl_flashcard_set_root", "cl_flashcard_front_root"),
]

# --- 2. view can bat clickable
CLICKABLE = [
    ("s04_test_settings_fragment.xml", "node_422_2885"),
]

# --- 3. spec trung lap
DROP = ["sv_auth_profile_edit_root"]

# --- 4. route can DOI dich (tu man cu sang man moi)
RETARGET = [
    # Bang "Chinh sua bo kiem tra" mo tu dong trang thai nhap.
    ("cl_test_settings_root", "node_422_2885", "cl_test_edit_settings_root"),
    # Nut "Tham gia" o man chi tiet nhom phai di tiep sang buoc nhap mat khau
    # phong (Figma: 422:1389 -> 422:1764). Truoc day no tro nguoc ve danh sach
    # nhom, nen man nhap mat khau khong co duong vao nao.
    ("cl_group_details_root", "btn_group_join", "cl_group_join_pass_root"),
]


def main():
    data = json.load(io.open(REGISTRY, encoding="utf-8"))
    by_id = {s["id"]: s for s in data}
    ids = set(by_id)

    for view, path in CLICKABLE:
        p = os.path.join(LAYOUT, view)
        s = io.open(p, encoding="utf-8", errors="replace").read()
        n = s.count(f'android:id="@+id/{path}"')
        if n != 1:
            print(f"CANH BAO: {view} co {n} view id {path} (can dung 1)")
            continue
        # Them clickable ngay sau dong id
        pattern = re.compile(
            r'(android:id="@\+id/' + re.escape(path) + r'")(\s*\n\s*)')
        s2, cnt = pattern.subn(r'\1\2android:clickable="true"\2'
                               r'android:focusable="true"\2', s, count=1)
        if cnt:
            print(f"  bat clickable: {view} / {path}")
            if WRITE:
                io.open(p, "w", encoding="utf-8", newline="\n").write(s2)

    for source, view, target in NEW:
        spec = by_id.get(source)
        if spec is None or target not in ids:
            print(f"  BO QUA {source} -> {target}")
            continue
        if any(r["view"] == view for r in spec["routes"]):
            print(f"  da co route {source}/{view}")
            continue
        spec["routes"].append({
            "view": view, "target": target,
            "action": "navigate", "label": "static sample flow"})
        print(f"  + {source:28s} {view:26s} -> {target}")

    for source, view, target in RETARGET:
        spec = by_id.get(source)
        if spec is None:
            continue
        for r in spec["routes"]:
            if r["view"] == view:
                print(f"  doi dich {source}/{view}: {r['target']} -> {target}")
                r["target"] = target
                break
        else:
            spec["routes"].append({
                "view": view, "target": target,
                "action": "navigate", "label": "static sample flow"})
            print(f"  + {source:28s} {view:26s} -> {target}")

    for sid in DROP:
        spec = by_id.get(sid)
        if spec is None:
            print(f"  {sid}: khong ton tai")
            continue
        layout = spec["layout"]
        same = [s["id"] for s in data if s["layout"] == layout and s["id"] != sid]
        if not same:
            print(f"  KHONG XOA {sid}: layout {layout} khong co spec nao khac dung")
            continue
        data = [s for s in data if s["id"] != sid]
        print(f"  - xoa spec trung lap {sid} (dung chung layout voi {same[0]})")

    print(f"\ntong spec: {len(data)}")

    if not WRITE:
        print("(chay lai voi --write)")
        return

    io.open(REGISTRY, "w", encoding="utf-8", newline="\n").write(
        json.dumps(data, ensure_ascii=False, indent=2) + "\n")
    print("da ghi")


if __name__ == "__main__":
    main()