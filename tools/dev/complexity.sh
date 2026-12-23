#!/bin/bash
# Fails if any method's cognitive complexity is over 15 (PMD's rule; see docs/READABILITY.md), a method takes more than 5
# parameters, a ?: sits inside another, or a parameter or private field is unused, a field could be a local, or a
# field never reassigned isn't final, an object is cast, or upper or lower case is asked for without a Locale.
# Downloads PMD once into build/dev/pmd, checked against its published SHA-256. Used by CI and by hand.
set -e
ROOT="$(cd "$(dirname "$0")/../.." && pwd)"
VERSION=7.7.0
SHA256=be8bf68f6c1d66984bd9645a93e631b78a1c2f42f5f0f8719082fead67553940
PMD="$ROOT/build/dev/pmd/pmd-bin-$VERSION/bin/pmd"
if [ ! -x "$PMD" ]; then
	mkdir -p "$ROOT/build/dev/pmd"
	ZIP="$ROOT/build/dev/pmd/pmd.zip"
	curl -sSfL --retry 5 --retry-all-errors --retry-delay 2 -o "$ZIP" "https://github.com/pmd/pmd/releases/download/pmd_releases%2F$VERSION/pmd-dist-$VERSION-bin.zip"
	echo "$SHA256  $ZIP" | sha256sum -c --quiet
	unzip -q -o "$ZIP" -d "$ROOT/build/dev/pmd"
	rm "$ZIP"
fi
cd "$ROOT"
"$PMD" check --no-cache --no-progress -f text -R tools/dev/complexity.xml \
	-d core/src/main/java,lwjgl3/src/main/java,android/src/main/java
echo "Every method's cognitive complexity is 15 or less, none takes over 5 parameters, no ?: is nested, nothing is left unused, no object is cast, and every change of case names its Locale."
