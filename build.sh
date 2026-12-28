#!/bin/sh
# 시트 미니를 out/ 에 빌드합니다.
#   gen5w-seat-mini-v<버전>.zip                   HMG-API 모드 (서명됨)
#   gen5w-seat-mini-v<버전>-hmgapi-usb.zip        HMG-API 앱으로 넣는 USB 드라이브
#   gen5w-seat-mini-v<버전>-nemesis.zip           NEMESIS USB 드라이브   (MKNEMESISMOD 있을 때)
#   gen5w-seat-mini-v<버전>-nemesis-package.zip   NEMESIS 패키지 (Package Store 제출용)
#   SHA256SUMS
#
# 필요한 것:
#   JDK 17 javac 권장 (빌드툴 30의 d8 이 JDK 21 클래스에서 실패합니다)
#   ANDROID_JAR        API 19 (안드로이드 4.4) 의 android.jar
#   BUILD_TOOLS        안드로이드 build-tools 폴더 (aapt, d8, zipalign, apksigner)
#   APP_KEYSTORE       앱에 서명할 키스토어(.p12), APP_KEYSTORE_PASS 는 그 비밀번호
#   HMGAPI_CP          hmgapi.engine.Signing 이 든 클래스패스 (모드 SDK 의 lib/hmgapi-engine.jar)
#   MOD_KEY            이 모드의 HMG-API 작성자 키
#   MKNEMESISMOD       (선택) HMG-API 의 tools/mknemesismod.sh
#
# 키는 저장소에 넣지 않습니다.
set -eu
cd "$(dirname "$0")"
: "${ANDROID_JAR:?}" "${BUILD_TOOLS:?}" "${APP_KEYSTORE:?}" "${APP_KEYSTORE_PASS:?}" "${HMGAPI_CP:?}" "${MOD_KEY:?}"
JAVAC=${JAVAC:-javac}
ID=gen5w-seat-mini
V=$(sed -n 's/.*"version": *"\([^"]*\)".*/\1/p' mod.json | head -1)
OUT=out
B=$OUT/build

# 지난 빌드 결과를 비웁니다 (이 폴더만)
if [ -d "$OUT" ]; then rm -rf "$OUT"; fi
mkdir -p "$B/app/src" "$B/app/cls" "$B/app/dex" "$B/mod/app" "$B/usb/HMGAPI/updates"
cp -r app/java/. "$B/app/src/"

# 문자열을 코드에서 쓰기 때문에 R.java 를 먼저 만들고, 그다음 컴파일합니다
"$BUILD_TOOLS/aapt" package -f -m -J "$B/app/src" -M app/AndroidManifest.xml -S app/res -I "$ANDROID_JAR"

$JAVAC --release 8 -encoding UTF-8 -nowarn -cp "$ANDROID_JAR" -d "$B/app/cls" \
    $(find "$B/app/src" -name '*.java')
(cd "$B/app/cls" && jar cf ../classes.jar .)
"$BUILD_TOOLS/d8" --min-api 19 --lib "$ANDROID_JAR" --output "$B/app/dex" "$B/app/classes.jar"

"$BUILD_TOOLS/aapt" package -f -M app/AndroidManifest.xml -S app/res -I "$ANDROID_JAR" -F "$B/app/unsigned.apk"
(cd "$B/app/dex" && "$BUILD_TOOLS/aapt" add ../unsigned.apk classes.dex >/dev/null)
"$BUILD_TOOLS/zipalign" -f 4 "$B/app/unsigned.apk" "$B/app/aligned.apk"
"$BUILD_TOOLS/apksigner" sign --v4-signing-enabled false \
    --ks "$APP_KEYSTORE" --ks-pass "pass:$APP_KEYSTORE_PASS" \
    --out "$B/mod/app/SeatMini.apk" "$B/app/aligned.apk"

# HMG-API 모드. 같은 소스가 같은 바이트를 내도록 시각을 고정합니다.
cp mod.json "$B/mod/"
if [ -d icon ] && [ -n "$(ls -A icon 2>/dev/null)" ]; then
    mkdir -p "$B/mod/icon" && cp icon/*.png "$B/mod/icon/"
fi
java -cp "$HMGAPI_CP" hmgapi.engine.Signing sign "$B/mod" "$MOD_KEY"
# 같은 소스·같은 키면 어느 기계에서든 같은 zip 이 나오도록 (공식 mkmodpkg.sh 와 같은 방식)
(cd "$B/mod" && export TZ=UTC LC_ALL=C && \
    find . -type f | sort | xargs touch -d 2026-01-01T00:00:00 && \
    find . -type f | sort | sed 's|^\./||' | zip -q -X -D "../../$ID-v$V.zip" -@)
java -cp "$HMGAPI_CP" hmgapi.engine.Signing verify "$B/mod"

cp "$OUT/$ID-v$V.zip" "$B/usb/HMGAPI/updates/"
(cd "$B/usb" && TZ=UTC zip -r -X -D -q "../../$ID-v$V-hmgapi-usb.zip" HMGAPI)

# NEMESIS 패키지 (Package Store 제출·USB 설치용)
if [ -n "${MKNEMESISMOD:-}" ]; then
    mkdir -p "$B/nemesis"
    sh "$MKNEMESISMOD" "$PWD/$OUT/$ID-v$V.zip" "$PWD/$B/nemesis" >/dev/null
    # 스토어 아이콘: descriptor 1.2 (NEMESIS 1.17~) 의 favicon. mknemesismod 은 1.1 로 만들어서 여기서 넣습니다.
    #   패키지 맨 위에 icon.png (256 KB 이하) 를 두고 NEMESIS.data 의 [nemesis] 에 favicon=icon.png
    if [ -f docs/store-icon.png ]; then
        NB="$PWD/$B/nemesis"; P="$NB/pkg"; U="$NB/usb"
        PKGZIP=$(ls "$NB"/*-nemesis-package.zip); USBZIP=$(ls "$NB"/*-nemesis.zip | grep -v -- -package)
        mkdir -p "$P" "$U"
        (cd "$P" && unzip -q "$PKGZIP")
        cp docs/store-icon.png "$P/icon.png"
        python3 - "$P/NEMESIS.data" "$V" <<'PY'
import os, re, sys
f, ver = sys.argv[1], sys.argv[2]; s = open(f, encoding="utf-8").read()
s = re.sub(r"(?m)^version=1\.1$", "version=1.2", s, count=1)
if "favicon=" not in s:
    s = s.replace("[nemesis]\n", "[nemesis]\nfavicon=icon.png\n", 1)
def one(t):   # NEMESIS.data 값: 한 줄, 큰따옴표 없음
    return " ".join(t.replace('"', "'").split())
def put(key, val):
    global s
    line = '%s="%s"' % (key, val)
    if re.search(r"(?m)^%s=" % key, s): s = re.sub(r"(?m)^%s=.*$" % key, lambda m: line, s, count=1)
    else: s = s.replace("[nemesis]\n", "[nemesis]\n" + line + "\n", 1)
# About: about.txt 전체 (NEMESIS 한도 256자, 넘으면 설치 거부라 빌드를 멈춤)
if os.path.exists("about.txt"):
    t = one(open("about.txt", encoding="utf-8").read())
    if len(t) > 256: sys.exit("about.txt 가 %d자입니다 (최대 256)" % len(t))
    put("detailed-desc", t)
# What's new: whatsnew.txt 의 「<버전> | 문구」 중 이번 버전 줄 (한도 64자)
if os.path.exists("whatsnew.txt"):
    t = None
    for l in open("whatsnew.txt", encoding="utf-8"):
        if "|" in l and l.split("|", 1)[0].strip() == ver: t = one(l.split("|", 1)[1])
    if t is None: print("whatsnew.txt 에 %s 줄이 없어 What's new 는 비워 둡니다" % ver, file=sys.stderr)
    elif len(t) > 64: sys.exit("whatsnew.txt %s 문구가 %d자입니다 (최대 64)" % (ver, len(t)))
    elif t: put("changelog", t)
open(f, "w", encoding="utf-8").write(s)
PY
        find "$P" -exec touch -d 2026-01-01T00:00:00 {} +
        (cd "$P" && TZ=UTC zip -r -X -D -q "$NB/pkg.zip" .)
        (cd "$U" && unzip -q "$USBZIP")
        cp "$NB/pkg.zip" "$U/packages/hmgapi.$ID.zip"
        find "$U" -exec touch -d 2026-01-01T00:00:00 {} +
        (cd "$U" && TZ=UTC zip -r -X -D -q "$NB/usb.zip" .)
        mv "$NB/pkg.zip" "$OUT/$ID-v$V-nemesis-package.zip"
        mv "$NB/usb.zip" "$OUT/$ID-v$V-nemesis.zip"
    else
        mv "$B"/nemesis/*-nemesis.zip         "$OUT/$ID-v$V-nemesis.zip"
        mv "$B"/nemesis/*-nemesis-package.zip "$OUT/$ID-v$V-nemesis-package.zip"
    fi
fi

if command -v sha256sum >/dev/null 2>&1; then SUM="sha256sum"; else SUM="shasum -a 256"; fi
(cd "$OUT" && $SUM $(ls $ID-v$V*.zip) > SHA256SUMS && cat SHA256SUMS)
echo
echo "빌드 끝. $OUT/ 을 보세요."
