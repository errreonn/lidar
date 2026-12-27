"""Заменяет SRG-имена (m_123_, f_123_) на официальные названия Mojang.
Запуск из папки проекта после:  gradlew createMcpToSrg
"""
import pathlib, re, sys

root = pathlib.Path(__file__).parent
tsrg = root / "build/createMcpToSrg/output.tsrg"
if not tsrg.exists():
    sys.exit("Нет файла маппингов. Сначала выполни: gradlew createMcpToSrg")

names = {}
for line in tsrg.read_text(encoding="utf-8").splitlines()[1:]:
    parts = line.split()
    srg = [p for p in parts if re.fullmatch(r"[mf]_\d+_", p)]
    if srg:
        named = [p for p in parts if not p.startswith("(") and not p.isdigit() and p != srg[0]]
        if named:
            names[srg[0]] = named[0]

left = set()
def repl(m):
    if m[0] not in names:
        left.add(m[0])
    return names.get(m[0], m[0])

for f in (root / "src/main/java").rglob("*.java"):
    f.write_text(re.sub(r"\b[mf]_\d+_\b", repl, f.read_text(encoding="utf-8")), encoding="utf-8")

print("Готово. Не найдено имён:", len(left))
