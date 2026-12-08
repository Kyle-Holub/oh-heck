# Sourced by the other tools/dev scripts: paths, and the classpath for compiling without Gradle.
#
# libGDX's core jar comes from Maven Central, checked against gradle/verification-metadata.xml,
# fetched once into build/dev/. JUnit 4 and Hamcrest come from a Gradle install or
# the Gradle/Maven caches. Override with GDX_JAR, JUNIT_JAR, HAMCREST_JAR.
# OHHECK_TREE points the scripts at another checkout's sources (the merge gate tests the
# branch being merged that way); their working files stay in this checkout's build/dev.
HOME_TREE=$(cd "$(dirname "${BASH_SOURCE[0]}")/../.." && pwd)
ROOT=${OHHECK_TREE:-$HOME_TREE}
DEV="$HOME_TREE/build/dev"
mkdir -p "$DEV"

find_jar() { # find_jar <name pattern>: the first match in the usual places
	for d in ${GRADLE_HOME:+$GRADLE_HOME/lib} /opt/gradle*/lib ~/.gradle/caches/modules-2/files-2.1 ~/.m2/repository /usr/share/java; do
		[ -d "$d" ] && f=$(find "$d" -name "$1" 2>/dev/null | sort | tail -1) && [ -n "$f" ] && { echo "$f"; return; }
	done
}

GDX_VERSION=$(sed -n 's/^gdxVersion=//p' "$ROOT/gradle.properties")
GDX_JAR=${GDX_JAR:-$DEV/gdx-$GDX_VERSION.jar}
if [ ! -f "$GDX_JAR" ]; then
	echo "Fetching libGDX $GDX_VERSION from Maven Central..." >&2
	sha=$(grep -A2 "<artifact name=\"gdx-$GDX_VERSION.jar\">" "$ROOT/gradle/verification-metadata.xml" | sed -n 's/.*sha256 value="\([0-9a-f]*\)".*/\1/p')
	curl -sSfL -o "$GDX_JAR.part" "https://repo1.maven.org/maven2/com/badlogicgames/gdx/gdx/$GDX_VERSION/gdx-$GDX_VERSION.jar" \
		&& echo "$sha  $GDX_JAR.part" | sha256sum -c --quiet && mv "$GDX_JAR.part" "$GDX_JAR" \
		|| { echo "Couldn't fetch libGDX (set GDX_JAR to a jar with libGDX)" >&2; rm -f "$GDX_JAR.part"; return 1 2>/dev/null || exit 1; }
fi
JUNIT_JAR=${JUNIT_JAR:-$(find_jar 'junit-4.*.jar')}
HAMCREST_JAR=${HAMCREST_JAR:-$(find_jar 'hamcrest-core-*.jar')}
[ -n "$JUNIT_JAR" ] && [ -n "$HAMCREST_JAR" ] || { echo "JUnit 4 / Hamcrest jars not found (set JUNIT_JAR, HAMCREST_JAR)" >&2; return 1 2>/dev/null || exit 1; }
CP="$JUNIT_JAR:$HAMCREST_JAR:$GDX_JAR"

# compile_tree <source root> <out dir>: compiles core (main, test, arena); CI compiles the screenshot run
compile_tree() {
	rm -rf "$2" && mkdir -p "$2"
	(cd "$1" && javac -nowarn --release 17 -encoding UTF-8 -cp "$CP" -d "$2" \
		$(find core/src/main/java core/src/test/java core/src/arena/java -name '*.java')) 2>&1 \
		| grep -v '^Picked up JAVA_TOOL_OPTIONS'
	return "${PIPESTATUS[0]}"
}
