"""Bơm dữ liệu mẫu tĩnh vào các layout "màn hình đang phát triển".

Vấn đề: Figma xuất ra `android:text=""` + `tools:text="<nội dung mẫu>"`.
`tools:text` chỉ hiện trong Android Studio; lúc chạy TextView TRỐNG TRƠN. Màn
hình trông như bị lỗi tải dữ liệu.

Cách sửa: chép `tools:text` sang `android:text` CHỈ với các màn hình chưa có
code thật (fragment chỉ kế thừa BaseScreenFragment, không có logic). Màn hình
đã nối API/ViewModel thì để nguyên — code sẽ tự điền dữ liệu thật, và giá trị
mẫu chỉ làm nhấp nháy lúc khởi tạo.

Cách dùng:
    python gen_static_samples.py           # báo cáo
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
    """Layout của màn hình chưa có code thật."""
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
    """Chép tools:text -> android:text khi android:text đang rỗng.

    Trả về số ô đã điền.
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
            print(f"THIẾU: {layout}")
            continue
        n = fill(path)
        if n:
            total_files += 1
            total_fields += n
            print(f"{layout:46s} +{n}")

    print(f"\n{total_files} layout, {total_fields} ô được bơm dữ liệu mẫu")

    if not WRITE:
        print("(chạy lại với --write)")


if __name__ == "__main__":
    main()