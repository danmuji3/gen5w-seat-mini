# Gen5W Seat Mini (gen5w-seat-mini)

[한국어](#한국어) · [English](#english)

## 한국어

현대·기아 5세대 인포테인먼트(Gen5W) 헤드유닛에서 **앞좌석 열선·통풍, 핸들 열선, 뒷좌석 열선**을
지도 위에 떠 있는 작은 버튼으로 바로 조작하는 HMG-API 모드입니다. 외기 온도에 따라 시동을 걸 때
열선·통풍을 **자동으로** 켜 줄 수도 있습니다.

차량 제어는 **HMG-API 의 심사된 명령만** 씁니다. 로그를 뒤지지 않고, 차량 네트워크에
직접 쓰지 않습니다.

![설정 화면 — 왼쪽 탭, 가운데 설정, 오른쪽 미리보기](docs/images/settings.png)

<sub>설정 화면 (에뮬레이터 1920×720 화면 캡처). 실차 사진은 추가 예정입니다.</sub>

| | |
|---|---|
| 명령 | `seat_heat` · `seat_vent` · `wheel_heat` |
| 읽기 | `seat_state.driver` · `seat_state.passenger` · `seat_state.rear_left` · `seat_state.rear_right` · `wheel_heat` · `outside_temp` · `battery12v.soc` · `hv.ready` |
| 통신 | `hmgapid` 추상 소켓 (`@hmgapid`) — root 불필요, 앱 uid 로 인증 |

## 필요한 것

- NEMESIS 1.17 이상
- **HMG-API 1.1.0-rc.10 이상** — 이 버전부터 `seat_vent` 가 있습니다
- 아이오닉 6 · 아이오닉 5 (국내) 에 설치됩니다. **실차 테스트는 아이오닉 6 에서만 했습니다.**
  아이오닉 5 에서 써 보시고 결과(잘 되는지, 안 되는 기능)를 이슈로 알려 주시면 반영하겠습니다

> HMG-API 를 지우거나 낮추지 마세요. NEMESIS 1.17 이 깔린 상태에서 HMG-API 를 지우면
> 헤드유닛이 먹통이 될 수 있다고 공식 문서가 경고합니다.

## 할 수 있는 것

### 버튼

| 버튼 | 단계 | 누를 때마다 |
|---|---|---|
| 운전석 · 조수석 열선 | 3단 | 꺼짐 → 3단 → 2단 → 1단 → 꺼짐 (차 실물 버튼과 같은 차례) |
| 운전석 · 조수석 통풍 | 3단 | 꺼짐 → 3단 → 2단 → 1단 → 꺼짐 |
| 핸들 열선 | 켜기·끄기 | 켬 ↔ 끔 |
| 뒷좌석 열선 (뒤 왼쪽 · 뒤 오른쪽) | 2단 (막대 2칸) | 꺼짐 → 강 → 약 → 꺼짐 — 처음에는 꺼져 있고 설정에서 켭니다 |

- 열선은 **붉은 채운 불꽃**, 통풍은 **푸른 6갈래 눈송이**. 켜지면 버튼 배경이 색으로 채워지고 단계 막대가 켜집니다
- 버튼 일곱 개를 **하나씩 켜고 끌 수** 있고, 「위젯 켜기」 로 한 번에 전부 끌 수 있습니다. 글자 라벨을 끄면 아이콘만 남습니다

### 크기 · 방향 · 테마

![크기와 방향 비교](docs/images/sizes.png)

- **크기 4단계** — 버튼 하나가 1920×720 화면에서 아주 작게 66×52 · 작게 84×66 · 보통 100×80 · 크게 124×98 픽셀.
  화면 밀도와 상관없이 이 크기로 나옵니다
- **버튼 방향** — 세로로 쌓기 / 가로로 늘어놓기. 지도 아이콘과 겹치지 않는 쪽으로 고르세요
- **배치** — 좌우 분리 (운전석 쪽은 왼쪽, 조수석 쪽은 오른쪽) / 통합 좌하단 · 우하단 · 하단중앙

![테마 4종](docs/images/themes.png)

- **테마 4종** — 다크 · 순정풍 · 라이트 · 미니멀. 주간·야간 전환 (라이트는 야간에 다크로 바뀜)

### 위치 · 보일 화면

![2초 꾹 누르면 이동 모드](docs/images/move.png)

- **위치 옮기기** — 버튼 묶음을 **2초 꾹 누르면** 이동 모드가 됩니다 (파란 테두리 + ✕).
  끌어서 옮기고 **✕ 를 누르면 고정**됩니다. 평소에는 버튼을 눌러도 자리가 움직이지 않습니다.
  설정 화면의 ◀ ▶ ▲ ▼ 로 조금씩 옮길 수도 있습니다
- **화면마다 위치를 따로 기억합니다** — 순정 내비와 카플레이에 각각 다른 자리를 잡아 두면,
  화면이 바뀔 때 스스로 옮겨 갑니다. 시동을 껐다 켜도 남습니다
- **보일 화면** — 기본은 순정 내비 · 카플레이 · 안드로이드 오토에서만 뜨고, 차량 메뉴 같은
  그 외 화면에서는 숨습니다. 화면마다 켜고 끌 수 있습니다

> **카플레이 · 안드로이드 오토에서는 지도가 아니어도 뜹니다.**
> 헤드유닛 입장에서 카플레이·안드로이드 오토는 «휴대폰 화면을 받아 보여 주는 앱» 하나입니다.
> 그 안에서 지도(티맵·네이버 지도 등)를 보고 있는지, 음악이나 전화 화면을 보고 있는지는
> 헤드유닛이 알려 주지 않습니다. 그래서 Gen5W Seat Mini 는 카플레이·안드로이드 오토가 앞에 떠 있으면
> 안의 화면과 상관없이 버튼을 띄웁니다.
>
> 지도일 때만 띄우려면 화면을 캡처해 그림을 분석해야 하는데, 그러려면 HMG-API 명령보다 높은 권한이
> 필요하고 이 모드의 원칙(심사된 명령만 쓰기)을 벗어나서 넣지 않았습니다.
> 카플레이에서 버튼이 거슬리면 설정 → 보일 화면에서 「카플레이」 를 끄거나, 카플레이용 위치를
> 따로 잡아 두세요 (화면마다 위치를 따로 기억합니다).

### 자동 단계 낮추기 (타이머)

| 설정 | 기본값 | 바꿀 수 있는 것 |
|---|---|---|
| 3단 → 2단 (열선 · 통풍) | **켬, 20분** | 켜기·끄기, 5~60분 |
| 2단 → 1단 (열선 · 통풍) | 끔, 20분 | 켜기·끄기, 5~60분 |
| 핸들 열선 끄기 | **켬, 10분** | 켜기·끄기, 5~60분 |

- 한 단계에 정해 둔 시간만큼 머물면 자동으로 낮춥니다. 버튼이나 차 버튼으로 단계를 바꾸면 그때부터 다시 셉니다
- 뒷좌석(2단)은 직접 「강」으로 켰을 때 3단 → 2단 설정대로 「약」으로 내립니다 (뒷좌석을 자동으로 켜지는 않습니다)
- 자동으로 바꿀 때만 「자동: 운전석 열선 3단 → 2단 (20분 지남)」 처럼 짧게 알리고, 설정의 최근 자동 동작에 남깁니다

### 12V 배터리 잔량

설정 → 「12V 배터리 잔량 표시」 를 켜면 배터리 그림과 잔량(%)이 작게 늘 떠 있습니다 (처음에는 꺼짐).
60% 이상 초록, 40~59% 주황, 40% 미만 빨강. 1분마다 다시 읽습니다 (HMG-API `battery12v.soc`).
시트 버튼과 따로 2초 꾹 눌러 옮길 수 있고, 크기 · 테마 · 보일 화면 설정을 함께 따릅니다.
경고 알림은 없습니다 — 화면에 늘 보이니까요. 기록·경고가 필요하면 Battery Watchdog 모드를 쓰세요.

### 자동 시트 (외기 온도)

시동을 걸 때 외기 온도를 한 번 보고 열선·통풍을 켭니다. **처음에는 꺼져 있습니다.**

| 조건 | 기본값 | 바꿀 수 있는 것 |
|---|---|---|
| 추울 때 | **5°C 이하** → 운전석 열선 2단 + 핸들 열선 | 기준 온도, 단계(끔 · 1~3단), 핸들 열선 켤지 |
| 더울 때 | **28°C 이상** → 운전석 통풍 2단 | 기준 온도, 단계(끔 · 1~3단) |
| 공통 | 운전석만 | 조수석도 같이 |

- 시동 직후 외기 온도가 늦게 들어오면 **최대 5분 기다렸다** 판단합니다
- **이미 켜진 좌석은 그대로** 두고, 주행 중에는 다시 건드리지 않습니다 (직접 끈 버튼을 다시 켜지 않음)
- 켜면 「자동 시트 · 외기 4°C (기준 5°C 이하) / 운전석 열선 2단, 핸들 열선 켬」 처럼 안내가 잠깐 뜨고,
  설정의 **최근 자동 동작** 에도 남습니다
- 위젯을 꺼 둬도 동작합니다

### 앱 메뉴 아이콘

순정 앱 메뉴와 같은 그라데이션(주간·야간·비활성)으로 좌석·불꽃·눈송이를 그린 아이콘입니다.
원본 모양은 `docs/icon-source.png` 에 있습니다.

<img src="icon/icon_night.png" width="66"> <img src="icon/icon.png" width="66">

### 설정 화면

- 왼쪽 탭 — 화면 표시 · 버튼 · 자동 · 모양 · 위치 · 차량 상태
- 가운데 — 고른 탭의 설정. 켜고 끄는 건 토글, 보일 버튼·화면은 눌러서 켜는 칩
- 오른쪽 — **미리보기**: 순정 내비 · 카플레이 · 안드로이드 오토 · 그 외 화면 그림 위에 지금 설정대로 버튼이 어디에
  어떤 크기 · 테마로 뜨는지 바로 보여 줍니다

![자동 탭 — 자동 시트와 자동 단계 낮추기](docs/images/settings-auto.png)

> 처음 쓰는 명령(열선 · 통풍 · 핸들 열선)은 HMG-API 가 한 번씩 허용 여부를 묻습니다.
> 허용하면 저장되어 다음부터는 묻지 않습니다. 허용 창이 뜬 그 순간의 누름은 실행되지 않으니
> 허용한 뒤 한 번 더 누르세요.

## 설치

### 1. 파일 받기

[Releases](https://github.com/danmuji3/gen5w-seat-mini/releases) 에서
**`gen5w-seat-mini-v<버전>-nemesis.zip`** 을 받습니다. 직접 빌드했다면 `out/` 에 있습니다.

| 파일 | 쓰는 곳 |
|---|---|
| `*-nemesis.zip` | **USB 로 설치** — 보통은 이것만 쓰면 됩니다 |
| `*-nemesis-package.zip` | NEMESIS Package Store 제출용 |
| `*-hmgapi-usb.zip` | HMG-API 앱으로 설치할 때 |
| `gen5w-seat-mini-v<버전>.zip` | 서명된 모드 원본 |

### 2. USB 준비

- **비어 있는 USB** 를 쓰세요. USB 에는 NEMESIS 패키지를 **하나만** 둬야 합니다.
- 형식은 **FAT32 또는 exFAT**.
- zip 을 **USB 최상위에 풉니다.** 풀고 나면 USB 를 열었을 때 바로 이렇게 보여야 합니다.

```
USB/
├── NEMESIS.data
├── README.txt
└── packages/
    └── hmgapi.gen5w-seat-mini.zip
```

> **맥에서 주의** — zip 을 더블클릭하면 `gen5w-seat-mini-v<버전>-nemesis` 라는 폴더가
> 하나 더 생깁니다. **폴더째 넣으면 차가 인식하지 못합니다.** 폴더를 열어 안의 세 개만
> USB 로 옮기거나, 터미널에서 바로 푸세요.
>
> ```
> unzip gen5w-seat-mini-v1.0.9-nemesis.zip -d /Volumes/<USB 이름>
> ```

### 3. 차에서 설치

1. 시동을 켜고 **헤드유닛이 완전히 켜질 때까지** 기다립니다.
2. USB 를 꽂으면 NEMESIS 가 「Gen5W Seat Mini」 설치를 묻습니다. 확인합니다.
   HMG-API 가 없으면 NEMESIS Manager 가 알려 줍니다.
3. 재시작하라고 나오면 재시작하고 USB 를 뺍니다.
4. 앱 메뉴에서 **「Gen5W Seat Mini」** 를 열면 설정 화면이 나오고, 지도 위에 버튼이 뜹니다.

지원 차량(아이오닉 5·6 국내)이 아니면 설치되지 않습니다. 실차 테스트는 아이오닉 6 에서만 했습니다.

### 4. 처음 켰을 때 확인

**진단 표시**는 처음에는 꺼져 있습니다. 버튼이 안 먹거나 카플레이에서 안 뜨는 등 문제가 있을 때
설정 → 「진단 표시 (차에서 확인용)」 을 켜면, 위젯 아래에 차량에서 읽어 온 값과
지금 앞에 떠 있는 화면 이름이 그대로 나옵니다. 설정 화면의 「차량 상태 읽기」 버튼으로도 같은 값을 볼 수 있습니다.

| 보이는 것 | 뜻 |
|---|---|
| `seat_state.driver=6` 처럼 **숫자** | 차량 값 읽기 정상 |
| `seat_state.driver=-` | 값이 안 들어옴 — 이 차에서 해당 값이 아직 연결되지 않았을 수 있습니다 |
| `읽기 실패: HMG-API 가 돌고 있지 않습니다` | HMG-API 가 꺼져 있거나 설치되지 않음 |
| `화면=carplay (...)` | 카플레이 화면으로 인식. 괄호 안은 실제 앱 이름 |
| `outside_temp=3.5` | 외기 온도 (자동 시트가 쓰는 값). 시동 직후엔 `-` 였다가 조금 뒤 들어옵니다 |

확인이 끝나면 진단 표시를 다시 끄면 됩니다.
카플레이가 다른 이름으로 잡히면 설정 → 「화면 알아보기」 에서 지정할 수 있습니다.

### 5. 업데이트 · 삭제

- **업데이트** — 새 버전의 `*-nemesis.zip` 으로 같은 방법을 반복합니다. 설정은 유지됩니다.
- **삭제** — NEMESIS Manager → My Packages 에서 「Gen5W Seat Mini」 를 제거합니다.
  이 모드가 바꾼 것은 원래대로 돌아갑니다.

> **HMG-API 는 지우지 마세요.** Gen5W Seat Mini 만 지우면 됩니다. NEMESIS 1.17 이 깔린 상태에서
> HMG-API 를 지우면 헤드유닛이 먹통이 될 수 있습니다. 목록에서 이름을 꼭 확인하세요.

## 빌드

**GitHub Actions 로 빌드하기** — 저장소 비밀값 `APP_KEYSTORE_B64` · `APP_KEYSTORE_PASS` · `MOD_KEY_B64` 를
등록해 두면, Actions 탭 → **Build** → Run workflow 로 서명된 zip 을 만들 수 있습니다 (결과는 Artifacts).
`v*` 태그를 푸시하면 같은 빌드가 돌고 그 태그의 릴리스에 zip 을 붙입니다.
자세한 내용은 `.github/workflows/build.yml` 맨 위 설명을 보세요.

**내 컴퓨터에서 빌드하기** —

`build.sh` 를 보세요. 환경변수로 SDK 경로와 키를 받습니다. **키는 저장소에 넣지 않습니다.**

API 19 (안드로이드 4.4) 의 `android.jar` 이 필요합니다. `targetSdk 19` 로 빌드하는 이유는
그래야 **오버레이 권한이 설치 시점에 함께 붙기** 때문입니다. 올리면 사용자가 차에서
직접 허용해야 합니다.

아이콘은 코드에서 그립니다(`Icons.java`). 구버전 `aapt` 가 벡터 드로어블을 못 쓰기도 하고,
크기 네 단계에서 선 굵기까지 같이 늘어나야 깔끔해서입니다.

## 출처와 라이선스

- `app/java/kr/danmuji/seatmini/Daemon.java` 는
  [gen5w-basic-seats-comfort](https://github.com/DeFlight/gen5w-basic-seats-comfort)
  (DeFlight, **MIT**) 의 `Daemon.java` 를 옮긴 것입니다. `hmgapid` 전문 형식과 소켓 처리를
  그대로 쓰고 차량 호출 두 개를 덧붙였습니다.
- 나머지는 이 저장소에서 새로 쓴 코드이며 **MIT License** 입니다. `LICENSE` 를 보세요.
- 이 모드는 HMG-API(AGPL-3.0) 와 NEMESIS(AGPL-3.0) 위에서 돕니다. 그 코드를 가져다
  쓰는 것이 아니라 `hmgapid` 소켓으로 말을 걸기 때문에, 이 저장소는 MIT 로 둘 수 있습니다.
- 열선 붉은색 · 통풍 파란색, 좌석 열선·통풍 픽토그램은 자동차 업계 공통 표기이며
  현대·기아 실물 버튼에 쓰이는 것입니다.

---

## English

An HMG-API mod for Hyundai/Kia Gen5W head units: small floating buttons over the map for
**front seat heating/ventilation, steering-wheel heating and rear seat heating**. It can also turn
heating or ventilation on automatically from the outside temperature when the car starts.

The car is controlled **only through HMG-API's reviewed commands** (`seat_heat`, `seat_vent`,
`wheel_heat`). It reads no logs and writes nothing to the vehicle network directly.

### Requirements

- NEMESIS 1.17+ and **HMG-API 1.1.0-rc.10+** (`seat_vent` appeared there)
- Installs on Ioniq 6 and Ioniq 5 (Korean market). **Tested on a real car only on an Ioniq 6**
- Do not remove or downgrade HMG-API: with NEMESIS 1.17 that can leave the head unit unusable

### Features

| Button | Levels | Each tap |
|---|---|---|
| Driver / passenger seat heat | 3 | off → 3 → 2 → 1 → off |
| Driver / passenger seat ventilation | 3 | off → 3 → 2 → 1 → off |
| Steering-wheel heat | on/off | toggles |
| Rear left / right seat heat | 2 | off → high → low → off (off by default; enable in settings) |

- **Sizes** extra small 66×52 · small 84×66 · medium 100×80 · large 124×98 px on a 1920×720 screen;
  vertical or horizontal stacking; split (driver left, passenger right) or combined layouts
- **Themes** dark · OEM-like · light · minimal, day/night
- **Move**: hold a group for 2 s (blue outline + ✕), drag, tap ✕ to lock. Positions are kept per screen
- **Visible on** the stock navigation, CarPlay and Android Auto (each can be turned off); hidden on other
  screens. On CarPlay/Android Auto the buttons show even when a map isn't on screen, because the head
  unit doesn't tell apps what the phone is showing
- **12V battery** level chip (always on screen, off by default): green ≥60 %, amber 40–59 %, red <40 %
- **Auto seat** (off by default): at start-up, ≤5 °C → driver heat level 2 + steering-wheel heat,
  ≥28 °C → driver ventilation level 2. Thresholds, levels, wheel and passenger are configurable
- **Auto step-down**: level 3 → 2 after 20 min (on), 2 → 1 after 20 min (off), steering-wheel heat off
  after 10 min (on); 5–60 min. A short notice appears only when the mod changes something
- **Settings** with tabs (display · buttons · auto · look · position · vehicle) and a live preview

The first use of each command asks the owner through HMG-API; once allowed, it isn't asked again.
The press that triggered the question isn't carried out, so press again after allowing.

### Install

1. Download **`gen5w-seat-mini-v<version>-nemesis.zip`** from
   [Releases](https://github.com/danmuji3/gen5w-seat-mini/releases)
2. Unzip it to the **root** of an empty FAT32/exFAT USB stick (`NEMESIS.data`, `README.txt`, `packages/`)
3. With the head unit fully started, plug the stick in and confirm the install in NEMESIS
4. Open **Gen5W Seat Mini** from the app menu

Updates install over the previous version and keep the settings. To remove it, uninstall
«Gen5W Seat Mini» in NEMESIS Manager → My Packages (**not** HMG-API).

### Build

See `build.sh` and `.github/workflows/build.yml`. With the repository secrets `APP_KEYSTORE_B64`,
`APP_KEYSTORE_PASS` and `MOD_KEY_B64`, Actions → **Build** → Run workflow produces the signed zips.
Keys are never stored in the repository.

### Credits and license

MIT License (`LICENSE`). `Daemon.java` is adapted from
[gen5w-basic-seats-comfort](https://github.com/DeFlight/gen5w-basic-seats-comfort) (DeFlight, MIT).
The mod talks to HMG-API (AGPL-3.0) and NEMESIS (AGPL-3.0) over the `hmgapid` socket only.

