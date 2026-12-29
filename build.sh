set -e
git clone --depth 1 https://github.com/Varun7009/Obsidian-Music.git obsidian
[ -f obsidian/app/src/main/AndroidManifest.xml ] || { echo "ERROR: Obsidian source code not found upstream"; exit 1; }
mkdir -p obsidian/app/src/main/java ~/.android
cp -r src/overlay/java/com obsidian/app/src/main/java/
cp src/debug.keystore ~/.android/debug.keystore
(cd obsidian && python3 ../src/patch.py && bash gradlew assembleDebug)
F=obsidian/app/build/outputs/apk
cp "$( (find $F -name '*universal*.apk'; find $F -name '*arm64*.apk'; find $F -name '*.apk') | head -1 )" ArenaLyrics.apk
gh release create "v$GITHUB_RUN_NUMBER" ArenaLyrics.apk --notes "Obsidian Music with ArenaLyrics overlay" --latest
