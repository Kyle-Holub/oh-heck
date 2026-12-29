# Sourced by the other tools/dev scripts: paths, and the classpath for compiling without Gradle.
#
# libGDX and its desktop backend (for the screenshot run) come from Maven Central, checked
# against gradle/verification-metadata.xml, fetched once into build/dev/. Where Maven Central can't be reached, libGDX is
# built from its source on GitHub at the same version, and lwjgl3-stub stands in for the backend: enough to compile and test,
# not to play. JUnit 4 and Hamcrest come from a Gradle install or the Gradle/Maven caches. Override with GDX_JAR, JUNIT_JAR, HAMCREST_JAR.
# OHHECK_TREE points the scripts at another checkout's sources (the merge gate tests the
# branch being merged that way); their working files stay in this checkout's build/dev.
HOME_TREE=$(cd "$(dirname "${BASH_SOURCE[0]}")/../.." && pwd)
ROOT=${OHHECK_TREE:-$HOME_TREE}
DEV="$HOME_TREE/build/dev"
mkdir -p "$DEV"

find_jar() { # find_jar <name pattern>: the first match in the usual places
	for d in ${GRADLE_HOME:+$GRADLE_HOME/lib} /opt/gradle*/lib ~/.gradle/caches/modules-2/files-2.1 ~/.gradle/wrapper/dists ~/.m2/repository /usr/share/java; do
		[ -d "$d" ] && f=$(find "$d" -name "$1" 2>/dev/null | sort | tail -1) && [ -n "$f" ] && { echo "$f"; return; }
	done
}

GDX_VERSION=$(sed -n 's/^gdxVersion=//p' "$ROOT/gradle.properties")
METADATA="$ROOT/gradle/verification-metadata.xml"
fetch_gdx() { # fetch_gdx <artifact>: the libGDX jar from Maven Central, checked and kept in build/dev
	local jar="$DEV/$1-$GDX_VERSION.jar" sha
	if [ ! -f "$jar" ]; then
		echo "Fetching $1 $GDX_VERSION from Maven Central..." >&2
		sha=$(grep -A2 "<artifact name=\"$1-$GDX_VERSION.jar\">" "$METADATA" | sed -n 's/.*sha256 value="\([0-9a-f]*\)".*/\1/p')
		curl -sSfL --retry 5 --retry-all-errors --retry-delay 3 -o "$jar.part" "https://repo1.maven.org/maven2/com/badlogicgames/gdx/$1/$GDX_VERSION/$1-$GDX_VERSION.jar" \
			|| { rm -f "$jar.part"; return 1; }
		echo "$sha  $jar.part" | sha256sum -c --quiet >&2 || { echo "$1 from Maven Central isn't the jar it should be" >&2; rm -f "$jar.part"; return 2; }
		mv "$jar.part" "$jar"
	fi
	echo "$jar"
}
clone_tag() { # clone_tag <libgdx repository> <tag> <sources folder> <out dir>
	git -c advice.detachedHead=false clone -q --depth 1 --branch "$2" --filter=blob:none --sparse "https://github.com/libgdx/$1" "$4" \
		&& git -C "$4" sparse-checkout set "$3"
}
build_gdx() { # build_gdx: the folder of libGDX's classes, compiled from its source on GitHub and kept in build/dev
	local out="$DEV/gdx-source-$GDX_VERSION" work="$DEV/gdx-source.part" loader
	if [ ! -d "$out" ]; then
		echo "Building libGDX $GDX_VERSION from its source on GitHub instead..." >&2
		loader=$(sed -n 's/.*name="gdx-jnigen-loader" version="\([^"]*\)".*/\1/p' "$METADATA")
		rm -rf "$work" && mkdir -p "$work" \
			&& clone_tag libgdx "$GDX_VERSION" gdx/src "$work/gdx" >&2 \
			&& clone_tag gdx-jnigen "$loader" gdx-jnigen-loader/src/main/java "$work/loader" >&2 \
			&& javac -nowarn --release 17 -encoding UTF-8 -d "$work/classes" $(find "$work/gdx/gdx/src" "$work/loader/gdx-jnigen-loader/src" "$HOME_TREE/tools/dev/lwjgl3-stub" -name '*.java') > "$work/compile.txt" 2>&1 \
			&& mv "$work/classes" "$out" \
			|| { echo "Couldn't build libGDX from source (see build/dev/gdx-source.part)" >&2; return 1; }
		rm -rf "$work"
	fi
	echo "$out"
}
find_gdx() { # find_gdx: the class path of libGDX and its desktop backend; a jar with the wrong checksum stops here
	local gdx backend
	[ -d "$DEV/gdx-source-$GDX_VERSION" ] && build_gdx && return
	gdx=$(fetch_gdx gdx) && backend=$(fetch_gdx gdx-backend-lwjgl3) && echo "$gdx:$backend" && return
	[ $? -eq 1 ] && build_gdx
}
GDX_JAR=${GDX_JAR:-$(find_gdx)}
[ -n "$GDX_JAR" ] || { echo "No libGDX (set GDX_JAR to jars with libGDX and its desktop backend)" >&2; return 1 2>/dev/null || exit 1; }
JUNIT_JAR=${JUNIT_JAR:-$(find_jar 'junit-4.*.jar')}
HAMCREST_JAR=${HAMCREST_JAR:-$(find_jar 'hamcrest-core-*.jar')}
[ -n "$JUNIT_JAR" ] && [ -n "$HAMCREST_JAR" ] || { echo "JUnit 4 / Hamcrest jars not found (set JUNIT_JAR, HAMCREST_JAR)" >&2; return 1 2>/dev/null || exit 1; }
CP="$JUNIT_JAR:$HAMCREST_JAR:$GDX_JAR"

# compile_tree <source root> <out dir>: compiles core (main, test, arena) and the screenshot run
compile_tree() {
	rm -rf "$2" && mkdir -p "$2"
	(cd "$1" && javac -nowarn --release 17 -encoding UTF-8 -cp "$CP" -d "$2" \
		$(find core/src/main/java core/src/test/java core/src/arena/java lwjgl3/src/main/java -name '*.java')) 2>&1 \
		| grep -v '^Picked up JAVA_TOOL_OPTIONS'
	return "${PIPESTATUS[0]}"
}
