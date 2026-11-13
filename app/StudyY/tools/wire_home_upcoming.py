"""Noi card 'Sap dien ra' o trang chu toi man lich.

Card nay la <include> cua s06_calendar_event_item. Truoc day no la mot khung
trang khong bam duoc. Gio lich da luu that va Home hien su kien gan nhat, nen
bam vao card phai mo dung man lich (giong moi card tom tat khac o trang chu).
"""

import io
import json
import os
import re
import sys

sys.stdout.reconfigure(encoding="utf-8", errors="replace")

MAIN = r"D:\temp\fe-connect\app\StudyY\app\src\main"
REGISTRY = os.path.join(MAIN, "assets", "screen_registry.json")
LAYOUT_DIR = os.path.join(MAIN, "res", "layout")

WRITE = "--write" in sys.argv

SOURCE = "cl_home_root"
VIEW = "inc_home_upcoming_event"
TARGET = "cl_calendar_events_root"


def main():
    data = json.load(io.open(REGISTRY, encoding="utf-8"))
    by_id = {s["id"]: s for s in data}
    ids = set(by_id)

    spec = by_id.get(SOURCE)
    if spec is None:
        print("KHONG THAY spec", SOURCE)
        sys.exit(1)

    if TARGET not in ids:
        print("KHONG THAY dich", TARGET)
        sys.exit(1)

    if any(r["view"] == VIEW for r in spec["routes"]):
        print("da co route", VIEW)
        return

    spec["routes"].append({
        "view": VIEW,
        "target": TARGET,
        "action": "navigate",
        "label": "Card / Sự kiện sắp diễn ra",
    })

    print(f"+ {SOURCE}  {VIEW} -> {TARGET}")
    print(f"tong route cua {SOURCE}: {len(spec['routes'])}")

    # Bat clickable cho <include> trong layout home
    path = os.path.join(LAYOUT_DIR, "s02_home_fragment.xml")
    s = io.open(path, encoding="utf-8", errors="replace").read()

    if 'android:id="@+id/inc_home_upcoming_event"' not in s:
        print("KHONG THAY include trong layout")
        sys.exit(1)

    if 'android:clickable="true"' not in s.split("android:id=\"@+id/inc_home_upcoming_event\"")[1][:400]:
        s2 = s.replace(
            'android:id="@+id/inc_home_upcoming_event"',
            'android:id="@+id/inc_home_upcoming_event"\n                android:clickable="true"\n                android:focusable="true"',
            1,
        )
        print("  bat clickable cho include")
        if WRITE:
            io.open(path, "w", encoding="utf-8", newline="\n").write(s2)

    if not WRITE:
        print("(chay lai voi --write)")
        return

    io.open(REGISTRY, "w", encoding="utf-8", newline="\n").write(
        json.dumps(data, ensure_ascii=False, indent=2) + "\n")
    print("da ghi registry")


if __name__ == "__main__":
    main()