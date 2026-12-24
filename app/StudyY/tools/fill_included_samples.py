"""Điền dữ liệu mẫu cho các layout con được <include> TĨNH.

gen_static_samples.py chỉ xử lý layout của "màn hình" trong registry. Nhưng
layout con được <include> vào màn hình (card nhóm, hàng thành viên, bóng chat,
ô câu hỏi) không nằm trong danh sách đó, nên `android:text=""` của chúng vẫn
hiện TRỐNG trên màn hình thật.

Ví dụ: tab "Nhóm" có 2 dòng trắng ở card nhóm đầu tiên vì
`tv_group_set_title` / `tv_group_set_subtitle` để rỗng.

Nguyên tắc:
 - Chỉ sửa layout ĐƯỢC <include> tĩnh (nội dung cố định, không ai ghi đè).
 - KHÔNG sửa layout do adapter bơm lúc chạy (QuestionGridAdapter...), vì giá
   trị mẫu sẽ bị ghi đè và chỉ làm nhấp nháy.
 - KHÔNG sửa layout không được dùng ở đâu (không hiện ra thì sửa cũng vô ích).

Cách dùng:
    python fill_included_samples.py [--write]
"""

import glob
import io
import os
import re
import sys

sys.stdout.reconfigure(encoding="utf-8", errors="replace")

MAIN = r"D:\temp\fe-connect\app\StudyY\app\src\main"
LAYOUT = os.path.join(MAIN, "res", "layout")
JAVA = os.path.join(MAIN, "java")

WRITE = "--write" in sys.argv


def included_layouts():
    """Tên layout được <include> ở một layout khác."""
    found = set()
    for p in glob.glob(os.path.join(LAYOUT, "*.xml")):
        s = io.open(p, encoding="utf-8", errors="replace").read()
        for m in re.finditer(r'<include[^>]*layout="@layout/([A-Za-z0-9_]+)"', s):
            found.add(m.group(1))
    return found


def used_by_code():
    """Tên layout được code tham chiếu (adapter inflate / binding)."""
    found = set()
    for p in glob.glob(os.path.join(JAVA, "**", "*.java"), recursive=True):
        s = io.open(p, encoding="utf-8", errors="replace").read()
        for m in re.finditer(r"R\.layout\.([A-Za-z0-9_]+)", s):
            found.add(m.group(1))
    return found


def fill(path):
    s = io.open(path, encoding="utf-8", errors="replace").read()
    filled = [0]

    def repl(m):
        tag = m.group(0)
        t = re.search(r'android:text="([^"]*)"', tag)
        tl = re.search(r'tools:text="([^"]*)"', tag)
        if t is None or t.group(1) != "" or tl is None:
            return tag
        if not tl.group(1).strip():
            return tag
        filled[0] += 1
        return tag.replace('android:text=""', 'android:text="' + tl.group(1) + '"', 1)

    out = re.sub(
        r"<(?:TextView|Button|androidx\.appcompat\.widget\.AppCompatButton)\b[^>]*?/?>",
        repl, s, flags=re.S)

    if filled[0] and WRITE:
        io.open(path, "w", encoding="utf-8", newline="\n").write(out)

    return filled[0]


def main():
    inc = included_layouts()
    code = used_by_code()

    targets = sorted(inc - code)

    print(f"layout được <include> tĩnh: {len(inc)}")
    print(f"layout do code dùng (bỏ qua): {len(inc & code)}")
    print(f"sẽ xử lý: {len(targets)}\n")

    total_files = 0
    total_fields = 0

    for name in targets:
        path = os.path.join(LAYOUT, name + ".xml")
        if not os.path.isfile(path):
            continue
        n = fill(path)
        if n:
            total_files += 1
            total_fields += n
            print(f"  {name:40s} +{n}")

    print(f"\n{total_files} layout, {total_fields} ô được điền")

    if not WRITE:
        print("(chạy lại với --write)")


if __name__ == "__main__":
    main()
