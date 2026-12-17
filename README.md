# ECU OBD2 — Motorcycle ECU Tool 🏍️

เครื่องมือสำหรับ **ECU มอเตอร์ไซค์** 2 โหมด:

1. **OBD-II (Bluetooth เป็นหลัก)** — ELM327 ผ่าน **Web Bluetooth (BLE)** (หรือ USB Serial) — สำหรับรถที่มี OBD-II port
2. **Bike ECU — Honda K-line** (port ของ [eculib](https://github.com/sirisakboy/eculib) + ROM read/write ที่ eculib ยังไม่มี) — ต่อ FTDI/K-line dongle ตรงเข้า ECU ผ่าน Web Serial @ 10400 baud

ออกแบบ workflow สำหรับ **ร้านซ่อมรถจักรยานยนต์และช่างเทคนิค**: เริ่มจากใบงาน (RO), ระบุทะเบียน/รุ่น/เลขไมล์/อาการ, เชื่อมต่อ ECU, ตรวจ DTC และส่งออกบันทึกงาน. ข้อมูลใบงานเก็บใน localStorage ของเครื่องนั้น ไม่ใช่ระบบฐานข้อมูลหลายผู้ใช้หรือระบบจัดการลูกค้า.

มี **Simulator** ทั้งสองโหมด — ใช้ฝึกช่างได้โดยไม่ต้องต่อรถจริง
และมีแอป Android **native (Kotlin + Compose)** ในโฟลเดอร์ `app/` ที่ **GitHub Actions auto-build APK ให้ทุก push เข้า `main`**

[![CI](https://github.com/sirisakboy/ecu-obd2/actions/workflows/ci.yml/badge.svg)](https://github.com/sirisakboy/ecu-obd2/actions/workflows/ci.yml)
[![Build APK](https://github.com/sirisakboy/ecu-obd2/actions/workflows/build-apk.yml/badge.svg)](https://github.com/sirisakboy/ecu-obd2/actions/workflows/build-apk.yml)
[![Latest APK](https://img.shields.io/github/v/release/sirisakboy/ecu-obd2?include_prereleases&label=APK)](https://github.com/sirisakboy/ecu-obd2/releases)

## รันโปรเจ็ค

```bash
npm start          # web → http://localhost:3000  (เปลี่ยนพอร์: PORT=8080 npm start)
npm test           # static checks + OBD-II/Honda protocol tests (20+19) + DTC write-gate and ECU ID catalog checks
npm run check      # เฉพาะ static checks: syntax, import graph, asset refs, AGP/Gradle/SDK matrix
npm run build:android   # APK (ต้อง_Android SDK + Gradle_บนเครื่อง — CI ทำให้อัตโนมัติอยู่แล้ว)
npm run test:android    # Kotlin unit tests (app/src/test)
```

เว็บใช้ dependency ที่ pin ไว้สำหรับ Honda K-Line SDK (`@smongrot/sdk` 0.1.3) ซึ่ง vendored พร้อม MIT license; ติดตั้ง dependencies ก่อนรันด้วย `npm install` หรือ `npm ci`.

## ใช้กับ OBD2 Bluetooth 📶

เลือก device = **ELM327 — Bluetooth (BLE)** (ตัวเลือกแรกโดยดีฟอลต์) → Connect → เลือก adapter ในเบราว์เซอร์ → auto-detect protocol (CAN413/CAN250/ISO9141/VPW/PWM) → live data + DTC

- ต้องใช้ **HTTPS** (Web Bluetooth เป็น secure-context API) — Chrome/Edge เท่านั้น
- **Classic Bluetooth (SPP)** ที่พบใน adapter ถูก ๆ ใช้ไม่ได้ในเบราว์เซอร์ — ต้องใช้สาย USB (ตัวเลือก USB Serial)
- บนมือถือ: เปิดแอปนี้ผ่าน Chrome + ต่อ ELM327 BLE + เปิดไฟเครื่อง = ใช้ได้เต็มรูปแบบ

## โหมด Bike ECU (Honda K-line)

ในหน้าเว็บส่วน **Honda K-Line SDK · read-only diagnostics** ใช้ `@smongrot/sdk` 0.1.3 สำหรับระบุ ECM, อ่าน live fields ตาม profile ที่ตรวจพบ และอ่าน fault codes รุ่น beta จาก USB K-Line cable ผ่าน Web Serial (Chrome/Edge บน desktop, HTTPS หรือ localhost). เลือก **Connect USB K-Line** แล้วเลือกพอร์ต; ใช้ไฟล์ source ที่ vendored ใน `public/vendor/smongrot-sdk/` พร้อม MIT license. ฐานข้อมูล `public/data/honda-ecu-id-profiles.json` นำรายการ ECU ID/region/MCU จาก PDF ที่แนบมา และจะแสดงผลเมื่อ ECM ID ตรงกันแบบ exact. PDF ไม่ได้เชื่อม ECM ID แต่ละตัวกับชื่อรุ่น/part number โดยตรง จึงไม่เดาความสัมพันธ์นั้น และไม่ใช้ข้อมูลนี้อนุมัติคำสั่งเขียนใด ๆ. SDK นี้เป็น read-only โดยเจตนา — ไม่มีคำสั่ง clear DTC, reset, erase หรือ flash; fault codes ที่อ่านได้เป็น beta และความเข้ากันได้ขึ้นกับ ECU/cable.

มีโครง write-gate แยกใน `public/js/honda/dtc-clear-gate.js` สำหรับ API `s.dtc.clear({ confirm, repaired, reason })`: หยุด live, ต้องยืนยันเครื่องดับ, อ่าน DTC ก่อน/หลัง, ตรวจ ECM ID เทียบกับ procedure ที่ bench-verified, และบันทึก audit log ใน localStorage (สูงสุด 500 รายการ) หรือ sink ที่แอปส่งให้ได้; localStorage เป็นบันทึกในเครื่องที่ผู้ใช้แก้ไขได้ ไม่ใช่ audit storage แบบ tamper-proof. ปัจจุบันไม่มี procedure ที่ลงทะเบียนไว้ ดังนั้นจะปฏิเสธก่อนส่งเฟรมทุกครั้ง จนกว่าจะดักและยืนยันคำสั่งจาก Honda MCS/HDS สำหรับ ECM รุ่นจริง; ไม่มีการเพิ่ม DTC OFF หรือการแก้ ROM เพื่อซ่อนข้อผิดพลาด.

ส่วน legacy ด้านล่างเป็นโปรโตคอล Honda K-line จาก `eculib/honda.py` — message format `mtype + length + data + 8-bit checksum` (two’s complement), response validation ตามกฎ eculib (mtype 1 byte → resp = `mtype & 0x0F`, 2 bytes → เท่ากัน, 3 bytes → `mtype[:2] | 0x10`)

| ฟังก์ชัน | คำสั่ง | หมายเหตุ |
|---|---|---|
| Ping | `FE 72` | ทดสอบว่า ECU ตอบ |
| Diag | `72 00 F0` | ตรวจสถานะ diagnostic |
| Detect state | `72 71 00` + fallback 7d/7b/7e/82 | OK / READ / WRITE / RECOVER… (ตาม state machine ของ eculib) |
| Faults current | `72 74 xx` | รหัสรูปแบบ `19-01` พร้อมคำอธิบายจาก DTC dictionary ของ eculib |
| Faults past | `72 73 xx` | รหัสที่เคยเกิดขึ้น |
| Probe tables | `72 71 xx` | ตารางข้อมูล 12 ตาราง (0x10…0xD1) |
| **ROM read** | `7e 01 06 <addr3>` | ดึง ROM ออกเป็น .bin (chunk 24 bytes/frame, progress + CRC32 + download) |
| **ROM write** | `7e 01 0b <addr3> <data>` | เขียน .bin เข้า ECU (3 bytes/frame ตามรูปแบบ erase frame ของ eculib, auto init-write + **readback verify**) |
| Init recovery | `7b …` | sequences ตาม eculib |
| Init write | `7d …` | sequences ตาม eculib |
| Erase + wait | `7e …` | ⚠ **ลบ ROM** — ใช้กับผู้เชี่ยวชาญเท่านั้น |
| Post-write | `7e 09/0a/0c/0d` | finalize หลังเขียน ROM |

**ROM read/write** = ส่วนที่ eculib ยังไม่มี — address 3 bytes ใช้ byte order เดียวกับ `format_read()` ของ eculib (`[loc>>16, loc&0xff, (loc>>8)&0xff]`), write frame ใช้รูปเดียวกับการ erase ของ eculib (`7e 01 0b addr data`), read sub-command `01 06` เป็น convention ของ port นี้ — **ต้อง verify กับ ECU จริง** (ค่า sub-command/configurable ผ่าน `readSub`/`writeSub`)

> ⚠ 10400 baud: 128 KB ≈ หลายนาที — **อย่าถอดสาย/ดับเครื่องระหว่าง transfer**

**ต่ออุปกรณ์จริง:** เลือก *FTDI / K-line dongle — Serial 10400* → Connect → เลือก port ในเบราว์เซอร์ (ต้องใช้ Chrome/Edge)

> หมายเหตุ: eculib ต้นฉบับใช้ FTDI bit-mode ตรวจสถานะสาย K-line (`kline()`) และ init pulse — Web Serial ทำไม่ได้ จึงใช้การ timeout แทน (ECU off → ตอบ `OFF`) ส่วน init pulse เป็น no-op

## โหมด OBD-II

เหมือนเดิม — live data (RPM gauge สำหรับไบค์: redline ~13,500), DTC (mode 03/04/05/0C), VIN, protocol log; ELM327 ผ่าน BLE หรือ USB Serial, โปรโตคอล auto/CAN413/CAN250/ISO9141/VPW/PWM

## CI/CD (GitHub Actions) 📦

```
ci/workflows/ci.yml                web: static checks + npm test (Node 20/22, 18 advisory) + HTTP smoke test + actionlint
ci/workflows/build-apk.yml         android: Kotlin unit tests → assembleDebug → artifact → GitHub Release (prerelease)
app/                               native Android app (Kotlin + Compose, AGP 8.8, minSdk 26, compileSdk 35)
```

| Pipeline | รันเมื่อไหร่ | ผลลัพธ์ |
|---|---|---|
| **CI** | ทุก push / PR เข้า `main` (+ `workflow_dispatch`) | เขียว/แดง — ไม่มี artifact |
| **Build APK** | ทุก push / PR เข้า `main` ที่แก้ฝั่ง Android (ข้าม `.md`, `public/**`, `test/**`, `server.mjs`, `scripts/**`) | `app-debug.apk` เป็น artifact ของ run + **Release** `apk-<run number>` (prerelease) เฉพาะ push/Run workflow บน `main` — มี input `skip_tests` สำหรับออก APK ด่วนข้าม test gate |

- เครื่องมือที่ lock กันไว้ใน `build-apk.yml`: **JDK 17 · Gradle 8.10.2 · AGP 8.8.0 · SDK/build-tools 35** (`npm run check` จะฟ้องถ้าแก้ `compileSdk` หรือ `agp` แล้วลืมอัปเดต workflow)
- `gradle testDebugUnitTest assembleDebug` รันในคำสั่งเดียว → unit tests พัง = ไม่ได้ APK (ไม่ต้องรอ 5 นาทีแล้วรู้ว่า fail)
- `workflow_dispatch` กดรันเองได้จาก tab Actions (อยากได้ APK รีบ ๆ โดยไม่ push)
- เอา APK มาใช้: **Actions → Build APK → run ล่าสุด → Artifacts → `ecu-obd2-apk`** หรือจากหน้า [Releases](https://github.com/sirisakboy/ecu-obd2/releases) (prerelease, debug-signed → `adb install -r app-debug.apk`)
- run summary ของ job จะโชว์ SHA-256 + ขนาดไฟล์ ไว้ตรวจว่า APK ที่โหลดมาไม่ถูกเปลี่ยน

### เปิดใช้ / อัปเดต workflow (ทำครั้งเดียว)

GitHub ปฏิเสธทุก push และ Contents API ที่สร้างหรือแก้ไฟล์ใต้ `.github/workflows/` เมื่อ actor เป็น GitHub App ที่ไม่มีสิทธิ์ `workflows` — repo นี้จึงเก็บ **source ของ workflow ไว้ที่ `ci/workflows/`** แล้วคัดลอกเข้าที่ด้วยสคริปต์:

```bash
npm run ci:install   # copy ci/workflows/*.yml → .github/workflows/  (owner รัน แล้ว commit/push)
npm run ci:check     # ตรวจ drift: ไฟล์ใน .github/workflows ยังตรงกับ source ไหม (ไม่ตรง → exit 1)
```

หรือไม่ต้องแตะ terminal: เจ้าของ repo ไปที่ **Settings → Third-party Access → [App ที่ใช้ push] → Edit → Repository permissions → Workflows: Read and write** แล้วให้ agent push ให้เอง

### Troubleshooting

- Stage `Publish rolling prerelease`ได้ **403** → Settings → Actions → General → **Workflow permissions** ต้องเป็น *Read and write permissions* (job build ไม่ต้องใช้, job release ใช้ `contents: write`)
- Gradle ฟ้องเรื่อง AGP/compileSdk/SDK component → ดูตารางเวอร์ชันด้านบน แล้วแก้ `gradle/libs.versions.toml` + `env:` ใน workflow ให้สอดคล้องกัน (อย่าแก้ข้างเดียว)
- repo ยัง **ไม่มี Gradle wrapper** (`gradlew`) → CI ดึง Gradle ผ่าน `gradle/actions/setup-gradle`; ถ้าจะ build บนเครื่องตัวเองง่ายสุดคือรัน `gradle wrapper --gradle-version 8.10.2` ครั้งเดียวแล้ว commit `gradlew` + `gradle/wrapper/` มาด้วย (CI จะเปลี่ยนไปใช้ `./gradlew` ได้เลย)
- อย่า commit `.gradle/` หรือ `build/` (build cache + `.lock` files) — `.gitignore` ใน repo กันไว้แล้ว ถ้าติดมาจาก commit ก่อนหน้า: `git rm -r --cached .gradle && git commit`

### 🚨 Runbook ยามฉุกเฉิน (แก้เองได้ ไม่ต้องรอใคร)

**1. อยากได้ APK ด่วน ทั้งที่ CI แดงอยู่** — กดข้าม test gate ได้ (ตัว workflow มี input สำหรับกรณีนี้โดยเฉพาะ)

```bash
gh workflow run "Build APK" --ref main -f skip_tests=true
# หรือ: Actions → Build APK → Run workflow → ติ๊ก skip_tests
```
ได้ทั้ง artifact และ Release (ชื่อ release จะต่อท้ายว่า `(tests skipped)` เพื่อไม่ให้หลุดใช้ผิด)

**2. ดูว่าแดงเพราะอะไร**

```bash
gh run list -R sirisakboy/ecu-obd2 --workflow "Build APK" --limit 5
gh run view <RUN_ID> -R sirisakboy/ecu-obd2 --log-failed | tail -60
gh run view <RUN_ID> -R sirisakboy/ecu-obd2 --json conclusion,jobs   --jq '.jobs[] | select(.conclusion=="failure") | .name'
```

**3.เอา APK ตัวที่ใช้งานได้กลับมา** (ไม่ต้อง build ใหม่)

```bash
gh release list -R sirisakboy/ecu-obd2 --limit 5
gh release download apk-2 -R sirisakboy/ecu-obd2 --pattern '*.apk'
gh run download <RUN_ID> -R sirisakboy/ecu-obd2 -n ecu-obd2-apk   # หรือจาก artifact ของ run
```

**4. "no runs found" / push แล้ว CI ไม่รัน** — ไล่ 3 ข้อนี้ตามลำดับ

| เช็ก | เหตุผล |
|---|---|
| `git log -1 --format=%s` ต้องอยู่บน **push เข้า `main`** (หรือ PR / กด Run workflow) | การ *สร้าง branch* ใน GitHub UI เป็น `create` event ไม่ใช่ `push` → workflow ไม่รัน |
| ไฟล์ที่แก้ไม่ตกใน `paths-ignore` ของ `build-apk.yml` (`.md`, `public/**`, `test/**`, `scripts/**`, `server.mjs`, `.github/workflows/ci.yml`) | ตั้งใจให้ข้ามบิลด์ APK เวลาแก้ docs/ฝั่ง web — ถ้าจะบังคับบิลด์ ให้ `gh workflow run "Build APK" --ref main` |
| Settings → Actions → General: **Allow all actions** + **Workflow permissions: Read and write** | ตั้งค่าผิด → `release` job 403 หรือทุก job ไม่รัน |

**5.แก้ workflow แล้วไม่มีผล** — เพราะมีสองสำเนา (source + ตัวที่ active)

```bash
npm run ci:check     # บอกว่า drift ไหม
npm run ci:install   # copy ci/workflows/*.yml → .github/workflows/
git add .github/workflows && git commit -m "ci: sync workflows" && git push
```

**6.เน็ตล่ม / Actions ปิด / ต้อง build บนเครื่อง**

```bash
sdkmanager "platforms;android-35" "build-tools;35.0.0" "platform-tools"
echo "sdk.dir=$ANDROID_HOME" > local.properties
gradle testDebugUnitTest assembleDebug --console=plain
# ผลลัพธ์: app/build/outputs/apk/debug/app-debug.apk
```
repo ยังไม่มี `gradlew` — ถ้า build บนเครื่องบ่อย ๆ ทำให้ sekali: `gradle wrapper --gradle-version 8.10.2` แล้ว commit `gradlew` + `gradle/wrapper/` (ทีนี้ `./gradlew` ใช้ได้ทุกเครื่อง ไม่ต้องติดตั้ง Gradle เอง)

**7.ปิด pipeline ชั่วคราว** → Actions → เลือก workflow → `···` → **Disable workflow** (หรือ `gh api -X PUT repos/sirisakboy/ecu-obd2/actions/workflows/build-apk.yml/disable`)

**8.ย้อนกลับการตั้งค่า CI** → `git revert <sha> && npm run ci:install && git push` — ปลอดภัยเพราะ source ของ workflow อยู่ใน repo พร้อมกันทั้งสองสำเนา

**9.อย่าลบ branch `main`** — GitHub ลบ run history ของ branch นั้นทิ้งทั้งแถว (เคยเกิดแล้ว: `apk-2` ยังอยู่แต่ `gh run list` กลายเป็นว่า "no runs found") และต้องไม่ตั้ง default branch เป็น branch ชั่วคราว

## โครงสร้าง

```
server.mjs                     zero-dep static server
scripts/
  check.mjs                    zero-dep CI checks (syntax / imports / refs / AGP-Gradle-SDK matrix)
  install-workflows.mjs        activate + drift-check: ci/workflows → .github/workflows
ci/workflows/                  source ของ workflow (คัดลอกเข้า .github/workflows/ ด้วย npm run ci:install)
  ci.yml                       web CI: checks + npm test + smoke test + actionlint
  build-apk.yml                android CD: unit tests + assembleDebug + artifact + prerelease
app/                           native Android app (Kotlin + Compose)
public/
  index.html                   dashboard (OBD + Bike K-line + ROM)
  css/styles.css
  js/
    honda/
      kline.js                 ★ Honda K-line protocol (port จาก eculib) + DTC dict + ROM read/write
    protocol/
      elm327.js                ELM327 line protocol + OBD framing
      pids.js                  PID table, SAE DTC dict, NRC, readiness
    transport/
      klineSimulator.js        ★ Honda bike ECU จำลอง (raw K-line + ROM 128KB)
      simulator.js             OBD-II bike simulator (600cc 4-cyl)
      serialRaw.js             ★ Web Serial raw bytes @ 10400 (FTDI K-line)
      bluetooth.js             Web Bluetooth (ELM327 BLE)
      serial.js                Web Serial line-based (ELM327 USB)
    ui/
      gauges.js                SVG gauges + tiles
      app.js                   app wiring (OBD + Bike + ROM)
test/
  protocol.test.mjs            OBD-II stack tests (20)
  honda.test.mjs               Honda K-line tests (19, รวม ROM read/write)
  dtc-clear-gate.test.mjs      Honda DTC write-gate safety tests
  ecu-id-profiles.test.mjs     ECU ID catalog and vendored SDK import checks
```

## จุดที่ต่างจาก eculib (Python) — port แบบ defensive

- `get_faults()` ต้นฉบับ crash ถ้า `send_command` คืน None → เพิ่ม guard
- `do_erase_wait()` ต้นฉบับ loop รันไม่รู้จบถ้า ECU ติด → เพิ่ม max-try guard
- K-line state/echo ตอบรับเป็น **atomic burst** (echo → response) เหมือน adapter จริง
- ความแตกต่างเรื่อง K-line line-state/init pulse ดูด้านบน

## ข้อจำกัด

- ฝั่ง **web** ต้องใช้ Chromium (Chrome/Edge) ผ่าน HTTPS สำหรับ Web Bluetooth/Web Serial — ส่วน **แอป native** (`app/`) พูดกับ BLE adapter ตรง ๆ จึงไม่ต้องใช้เบราว์เซอร์
- ROM read sub-command (`01 06`) เป็น convention ของ port นี้ — write frame ใช้รูปของ eculib โดยตรง (ทั้งฝั่ง JS และ Kotlin)
- Simulator เป็นค่าประมาณเพื่อ demo/ทดสอบ
- `app/` (native) กับ `public/` (web) เป็น 2 implementation ของ protocol เดียวกัน — แก้ logic แล้วรัน `npm test` + `npm run test:android` ทั้งคู่ (CI ทำให้อัตโนมัติ)
