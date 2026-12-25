"""Dien du lieu mau cho cac layout con duoc <include> TINH.

gen_static_samples.py chi xu ly layout cua "man hinh" trong registry. Nhung
layout con duoc <include> vao man hinh (card nhom, hang thanh vien, bong chat,
o cau hoi) khong nam trong danh sach do, nen `android:text=""` cua chung van
hien TRONG tren man hinh that.

Vi du: tab "Nhom" co 2 dong trang o card nhom dau tien vi
`tv_group_set_title` / `tv_group_set_subtitle` de rong.

Nguyen tac:
 - Chi sua layout DUOC <include> tinh (noi dung co dinh, khong ai ghi de).
 - KHONG sua layout do adapter bom luc chay (QuestionGridAdapter...), vi gia
   tri mau se bi ghi de va chi lam nhap nhay.
 - KHONG sua layout khong duoc dung o dau (khong hien ra thi sua cung vo ich).

Cach dung:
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
    """Ten layout duoc <include> o mot layout khac."""
    found = set()
    for p in glob.glob(os.path.join(LAYOUT, "*.xml")):
        s = io.open(p, encoding="utf-8", errors="replace").read()
        for m in re.finditer(r'<include[^>]*layout="@layout/([A-Za-z0-9_]+)"', s):
            found.add(m.group(1))
    return found


def used_by_code():
    """Ten layout duoc code tham chieu (adapter inflate / binding)."""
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

    print(f"layout duoc <include> tinh: {len(inc)}")
    print(f"layout do code dung (bo qua): {len(inc & code)}")
    print(f"se xu ly: {len(targets)}\n")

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

    print(f"\n{total_files} layout, {total_fields} o duoc dien")

    if not WRITE:
        print("(chay lai voi --write)")


if __name__ == "__main__":
    main()
