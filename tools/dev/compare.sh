#!/bin/bash
# Checks that a change which should alter nothing really alters nothing: runs this tree and another commit through the
# same games and compares every picture, sound and state.
#   tools/dev/compare.sh                this tree against main's newest commit
#   tools/dev/compare.sh <ref>          this tree against <ref> (a branch, tag or commit)
#   tools/dev/compare.sh <ref> quick    the tour and one wander: a smoke check while working
# The runs: "tour" goes through every screen, "season" plays campaign games to their endings, and each "wander" taps
# around at random from its own seed (lwjgl3's GameRecorder; both trees are run with this tree's recorder).
# It says IDENTICAL, or which frames differ, and puts before/after pictures of the worst in build/dev/compare/.
# The other commit's recordings stay in build/dev/compare/<key>, so checking against it again takes half the time.
# Exit status 0 if nothing differs beyond rounding, 1 if something does, 2 if it couldn't run.
source "$(dirname "$0")/env.sh" || exit 2
cd "$ROOT" || exit 2
REF=${1:-$(git for-each-ref --sort=-committerdate --format='%(refname:short)' refs/heads/main refs/remotes/origin/main | head -1)}
case "$2" in
quick) RUNS="tour 1" ;;
"") RUNS="tour season 1 2 3 4 5 6" ;;
*) echo "Unknown option $2 (only \"quick\")" >&2; exit 2 ;;
esac
SHA=$(git rev-parse -q --verify "$REF^{commit}") || { echo "No commit $REF" >&2; exit 2; }
KEY=$( (echo "$SHA"; git hash-object lwjgl3/src/main/java/ohheck/lwjgl3/*.java) | sha1sum | cut -c1-12)
OUT="$DEV/compare"
OLD="$OUT/$KEY" NEW="$OUT/new"
mkdir -p "$OUT"
# one comparison at a time, whichever checkout asks: each uses every processor
exec 9> "$(git rev-parse --path-format=absolute --git-common-dir)/compare.lock"
flock -n 9 || { echo "Waiting for another comparison to finish..."; flock 9; }
# what earlier comparisons left: this tree's recordings, the pictures, and recordings of commits compared with before
find "${OUT:?}" -mindepth 1 -maxdepth 1 ! -name "$KEY" -exec rm -r {} +
mkdir -p "$OLD/tree" "$NEW"

JARS="$DEV/run-classpath-$GDX_VERSION.txt"
if [ ! -s "$JARS" ]; then
	echo "Asking Gradle for the desktop libraries (once)..."
	./gradlew -q lwjgl3:runtimeJars 2> "$DEV/gradle.txt" | grep natives > "$JARS" \
		|| { echo "Couldn't get the desktop libraries from Gradle:" >&2; head -20 "$DEV/gradle.txt" >&2; exit 2; }
fi
RUN_CP=$(cat "$JARS")

git archive "$SHA" core assets | tar -x -C "$OLD/tree" || exit 2
build() { # build <recordings folder> <tree>: that tree's game with this tree's recorder
	mkdir -p "$1/classes"
	javac -nowarn --release 17 -encoding UTF-8 -cp "$RUN_CP" -d "$1/classes" \
		$(find "$2/core/src/main/java" "$ROOT/lwjgl3/src/main/java" -name '*.java') > "$1/compile.txt" 2>&1 && return
	echo "$2 doesn't compile:"; grep -A2 'error:' "$1/compile.txt" | head -20
	return 1
}
build "$OLD" "$OLD/tree" & BUILDING=$!
build "$NEW" "$ROOT" || { wait; exit 2; }
wait $BUILDING || exit 2

record() { # record <recordings folder> <assets> <run>
	local dir="$1/$3"
	[ -f "$dir/done" ] && return
	mkdir -p "$dir/home"
	(cd "$2" && LIBGL_ALWAYS_SOFTWARE=1 LP_NUM_THREADS=1 timeout 280 xvfb-run -a -s "-screen 0 1600x800x24" \
		java -Duser.home="$dir/home" -cp "$1/classes:$RUN_CP" ohheck.lwjgl3.GameRecorder "$dir" "$3" > "$dir/output.txt" 2>&1) \
		|| echo "stopped early" >> "$dir/log.txt"
	touch "$dir/done"
}
export -f record
export RUN_CP
echo "Playing $(echo "$RUNS" | wc -w) runs on this tree and on $REF..."
for run in $RUNS; do
	printf '%s\0%s\0%s\0' "$OLD" "$OLD/tree/assets" "$run" "$NEW" "$ROOT/assets" "$run"
done | xargs -0 -P "$(nproc)" -n 3 bash -c 'record "$@"' _ 9>&-
python3 "$ROOT/tools/dev/compare.py" "$OLD" "$NEW" "$OUT" $RUNS
status=$?
find "${NEW:?}" -name frames.bin -delete
exit $status
