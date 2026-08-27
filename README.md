# ECU OBD2 — Motorcycle ECU Tool 🏍️

เครื่องมือสำหรับ **ECU มอเตอร์ไซค์** 2 โหมด:

1. **Bike ECU — Honda K-line** (port ของ [eculib](https://github.com/sirisakboy/eculib)) — ต่อ FTDI/K-line dongle ตรงเข้า ECU ผ่าน Web Serial @ 10400 baud
2. **OBD-II** (ELM327 ผ่าน Bluetooth/USB) — สำหรับรถที่มี OBD-II port

มี **Simulator** ทั้งสองโหมด — ทดสอบในเบราว์เซอร์ได้โดยไม่ต้องมีอุปกรณ์จริง

## รันโปรเจ็ค

```bash
npm start          # → http://localhost:3000  (เปลี่ยนพอร์: PORT=8080 npm start)
npm test           # 34 automated tests (OBD-II 20 + Honda K-line 14)
```

## โหมด Bike ECU (Honda K-line)

JS port ของโปรโตคอล Honda K-line จาก `eculib/honda.py` — message format `mtype + length + data + 8-bit checksum` (two’s complement), response validation ตามกฎ eculib (mtype 1 byte → resp = `mtype & 0x0F`, 2 bytes → เท่ากัน, 3 bytes → `mtype[:2] | 0x10`)

| ฟังก์ชัน | คำสั่ง | หมายเหตุ |
|---|---|---|
| Ping | `FE 72` | ทดสอบว่า ECU ตอบ |
| Diag | `72 00 F0` | ตรวจสถานะ diagnostic |
| Detect state | `72 71 00` + fallback 7d/7b/7e/82 | OK / READ / WRITE / RECOVER… (ตาม state machine ของ eculib) |
| Faults current | `72 74 xx` | รหัสรูปแบบ `19-01` พร้อมคำอธิบายจาก DTC dictionary ของ eculib |
| Faults past | `72 73 xx` | รหัสที่เคยเกิดขึ้น |
| Probe tables | `72 71 xx` | ตารางข้อมูล 12 ตาราง (0x10…0xD1) |
| Init recovery | `7b …` | sequences ตาม eculib |
| Init write | `7d …` | sequences ตาม eculib |
| Erase + wait | `7e …` | ⚠ **ลบ ROM** — ใช้กับผู้เชี่ยวชาญเท่านั้น |
| Post-write | `7e 09/0a/0c/0d` | finalize หลังเขียน ROM |

**ต่ออุปกรณ์จริง:** เลือก *FTDI / K-line dongle — Serial 10400* → Connect → เลือก port ในเบราว์เซอร์ (ต้องใช้ Chrome/Edge)

> หมายเหตุ: eculib ต้นฉบับใช้ FTDI bit-mode ตรวจสถานะสาย K-line (`kline()`) และ init pulse — Web Serial ทำไม่ได้ จึงใช้การ timeout แทน (ECU off → ตอบ `OFF`) ส่วน init pulse เป็น no-op

## โหมด OBD-II

เหมือนเดิม — live data (RPM gauge สำหรับไบค์: redline ~13,500), DTC (mode 03/04/05/0C), VIN, protocol log; ELM327 ผ่าน BLE หรือ USB Serial, โปรโตคอล auto/CAN413/CAN250/ISO9141/VPW/PWM

## โครงสร้าง

```
server.mjs                     zero-dep static server
public/
  index.html                   dashboard (OBD + Bike K-line)
  css/styles.css
  js/
    honda/
      kline.js                 ★ Honda K-line protocol (port จาก eculib) + DTC dict
    protocol/
      elm327.js                ELM327 line protocol + OBD framing
      pids.js                  PID table, SAE DTC dict, NRC, readiness
    transport/
      klineSimulator.js        ★ Honda bike ECU จำลอง (raw K-line)
      simulator.js             OBD-II car/bike simulator (600cc 4-cyl)
      serialRaw.js             ★ Web Serial raw bytes @ 10400 (FTDI K-line)
      bluetooth.js             Web Bluetooth (ELM327 BLE)
      serial.js                Web Serial line-based (ELM327 USB)
    ui/
      gauges.js                SVG gauges + tiles
      app.js                   app wiring (OBD + Bike)
test/
  protocol.test.mjs            OBD-II stack tests (20)
  honda.test.mjs               Honda K-line tests (14)
```

## จุดที่ต่างจาก eculib (Python) — port แบบ defensive

- `get_faults()` ต้นฉบับ crash ถ้า `send_command` คืน None → เพิ่ม guard
- `do_erase_wait()` ต้นฉบับ loop รันไม่รู้จบถ้า ECU ติด → เพิ่ม max-try guard
- K-line state/echo ตอบรับเป็น **atomic burst** (echo → response) เหมือน adapter จริง
- ความแตกต่างเรื่อง K-line line-state/init pulse ดูด้านบน

## ข้อจำกัด

- Web Bluetooth/Serial รองรับเฉพาะ Chromium
- Flash/recovery tools มีให้ตาม eculib แต่การถ่าย ROM (data transfer) ยังไม่อยู่ใน repo นี้
- Simulator เป็นค่าประมาณเพื่อ demo/ทดสอบ
