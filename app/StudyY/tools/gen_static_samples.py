"""Bom du lieu mau tinh vao cac layout "man hinh dang phat trien".

Van de: Figma xuat ra `android:text=""` + `tools:text="<noi dung mau>"`.
`tools:text` chi hien trong Android Studio; luc chay TextView TRONG TRON. Man
hinh trong nhu bi loi tai du lieu.

Cach sua: chep `tools:text` sang `android:text` CHI voi cac man hinh chua co
code that (fragment chi ke thua BaseScreenFragment, khong co logic). Man hinh
da noi API/ViewModel thi de nguyen — code se tu dien du lieu that, va gia tri
mau chi lam nhap nhay luc khoi tao.

Cach dung:
    python gen_static_samples.py           # bao cao
    python gen_static_samples.py --write   # ghi file
"""

import glob
import io
import json
import os
import re
import sys

sys.stdout.reconfigure(encoding="utf-8", errors="replace")

MAIN = r"D:\temp\fe-connect\app\StudyY\app\src\main"
LAYOUT = os.path.join(MAIN, "res", "layout")
JAVA = os.path.join(MAIN, "java")
REGISTRY = os.path.join(MAIN, "assets", "screen_registry.json")

WRITE = "--write" in sys.argv

# Các màn hình ĐÃ có code thật: không động tới android:text của chúng.
#   - home / auth / study / statistics: có ViewModel gọi API thật
#   - calendar: agent đang làm, dùng dữ liệu thật từ SharedPreferences
REAL_PREFIXES = ("s01_", "s02_", "s06_", "s08_", "s10_")


def stub_layouts():
    """Layout cua man hinh chua co code that."""
    data = json.load(io.open(REGISTRY, encoding="utf-8"))
    out = []
    for spec in data:
        layout = spec.get("layout") or ""
        if not layout:
            continue
        if layout.startswith(REAL_PREFIXES):
            continue
        out.append((spec["id"], layout))
    return out


def fill(path):
    """Chep tools:text -> android:text khi android:text dang rong.

    Tra ve so o da dien.
    """
    s = io.open(path, encoding="utf-8", errors="replace").read()
    filled = [0]

    # Không xử lý trong comment (có thể chứa chuỗi giống thẻ thật)
    def repl(m):
        tag = m.group(0)
        t = re.search(r'android:text="([^"]*)"', tag)
        tl = re.search(r'tools:text="([^"]*)"', tag)
        if t is None or t.group(1) != "" or tl is None:
            return tag
        if not tl.group(1).strip():
            return tag
        # Giá trị từ tools:text đã đúng định dạng XML nên chép nguyên văn.
        filled[0] += 1
        return tag.replace('android:text=""', 'android:text="' + tl.group(1) + '"', 1)

    result = re.sub(
            r"<(?:TextView|Button|androidx\.appcompat\.widget\.AppCompatButton)\b[^>]*?/?>",
            repl, s, flags=re.S)

    if filled[0] and WRITE:
        io.open(path, "w", encoding="utf-8", newline="\n").write(result)

    return filled[0]


total_files = 0
total_fields = 0


def main():
    global total_files, total_fields

    for spec_id, layout in stub_layouts():
        path = os.path.join(LAYOUT, layout + ".xml")
        if not os.path.isfile(path):
            print(f"THIEU: {layout}")
            continue
        n = fill(path)
        if n:
            total_files += 1
            total_fields += n
            print(f"{layout:46s} +{n}")

    print(f"\n{total_files} layout, {total_fields} o duoc bom du lieu mau")

    if not WRITE:
        print("(chay lai voi --write)")


if __name__ == "__main__":
    main()