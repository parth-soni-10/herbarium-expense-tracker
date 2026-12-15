"""Move the tail of a Compose screen file into a second file in the same package.

Usage: python split_screen.py <source.kt> <marker> <target.kt> [name-to-internal ...]

The marker is the exact text where the moved part starts (for example
"@Composable\nprivate fun AccountRow("). The import block is copied to both files,
so the moved code keeps the names it used before.
"""

import io
import sys

source, marker, target = sys.argv[1], sys.argv[2].replace("\\n", "\n"), sys.argv[3]
internal_names = sys.argv[4:]

with io.open(source, encoding="utf-8") as handle:
    text = handle.read()

package_line = text.splitlines()[0]
imports = [line for line in text.splitlines() if line.startswith("import ")]

start = text.index(marker)
head = text[:start].rstrip("\n") + "\n"
tail = text[start:]

for name in internal_names:
    before = "private fun " + name + "("
    if before in tail:
        tail = tail.replace(before, "internal fun " + name + "(")
    else:
        raise SystemExit("not found: " + before)

new_file = package_line + "\n\n" + "\n".join(imports) + "\n\n" + tail
with io.open(target, "w", encoding="utf-8") as handle:
    handle.write(new_file)
with io.open(source, "w", encoding="utf-8") as handle:
    handle.write(head)

print("screen lines:", head.count("\n"), "moved lines:", tail.count("\n"))
