# ECU OBD2 🔧

เครื่องมือตรวจวินิจฉัยรถแบบ Web อ่านข้อมูลจาก ECU ผ่านโปรโตคอล **OBD-II** (SAE J1979) ด้วยโมดูล **ELM327** — มีทั้งโหมด **Simulator** (ECU รถจำลองในเบราว์เซอร์ ไม่ต้องมีอุปกรณ์จริง) และการต่ออุปกรณ์จริงผ่าน **Bluetooth (BLE)** หรือ **USB Serial**

## ฟีเจอร์

- **Live data** — RPM, ความเร็ว, อุณหภูมิน้ำหล่อเย็น, น้ำมัน, accelerator, MAF, แรงดัน manifold, แรงดันระบบ, O2 sensor, fuel trim แสดงบนเข็มวัด SVG + ค่าตัวเลข
- **DTC** — อ่านรหัสความผิดปกติ (mode 03), ลบรหัส (mode 04), ดู **freeze frame** (mode 05), แสดงชื่อ DTC ที่พบบ่อย + readiness monitors (mode 0C)
- **VIN** — อ่านผ่าน mode 09 (มี fallback เป็น raw `ATD0949`)
- **โปรโตคอล** — auto-detect (`ATDP`) หรือเลือกเอง: CAN 413 / CAN 250 / ISO 9141 (KWP) / J1850 VPW / J1850 PWM
- **Protocol log** — ดูเฟรมส่ง/รับแบบ hex รายบรรทัด
- **Simulator** — รถจำลอง (เครื่องยนต์ 4 สูบ) เปลี่ยนเกียร์/รอบตามคันเร่ง, จุดเทียนได้, **inject DTC เพื่อทดสอบ** ได้ครบวงจรผ่านโปรโตคอลจริง
- ยูนิต metric / imperial (km/h–mph, °C–°F), ระยะเวลา poll ปรับได้ 150–1000 ms
- **ไม่มี dependency ใด ๆ** — vanilla JS (ES modules) + server มาตรฐาน Node

## รันโปรเจ็ค

```bash
npm start          # → http://localhost:3000  (เปลี่ยนพорт: PORT=8080 npm start)
npm test           # ทดสอบโปรโตคอล stack (Node ≥ 18)
```

เปิดหน้าเว็บ → เลือก **Device = Simulator** → กด **Connect** → เปิดสวิตช์ *Engine ignition* แล้วลากราง *Throttle* เพื่อดูค่าวิ่งจริง กด *Inject DTC* เพื่อทดสอบระบบรหัสความผิดปกติ

## ต่ออุปกรณ์จริง (ELM327)

| Device | หมายเหตุ |
|---|---|
| **Bluetooth (BLE)** | ใช้ Chrome/Edge ผ่าน HTTPS — เลือก adapter ใน list ที่เด้งขึ้นมา |
| **USB Serial** | เลือก port + baud rate (ELM327 ส่วนใหญ่ค่าเริ่มต้น 9600) |

1. ต่อ adapter กับ OBD-II port ของรถ (ใต้พวงมาลัย) และเปิดกุญแจ (ignition ON)
2. ในเว็บเลือก device ที่ต้องการ + protocol (เริ่มต้นให้ **Auto detect**) → **Connect**
3. อ่าน live data / DTC ได้เลย

> Browser ต้องเป็น secure context (https หรือ localhost) สำหรับ Web Bluetooth / Web Serial — พรีวิวใน Arena ใช้ https อยู่แล้ว

## โครงสร้าง

```
server.mjs                  zero-dep static server (Node http)
public/
  index.html                หน้า dashboard
  css/styles.css            dark dashboard theme
  js/
    protocol/
      pids.js               ตาราง PID (mode 01), DTC dictionary, NRC, readiness
      elm327.js             ELM327 line protocol + OBD framing (CAN 7DF1 / ISO 7E81),
                            NRC handling, multi-frame, VIN, freeze frame
    transport/
      simulator.js          รถจำลอง + ELM327 จำลอง (ATZ/ATL/ATS/ATSP/ATDP/ATD + mode 01/03/04/05/09/0C)
      bluetooth.js          Web Bluetooth transport
      serial.js             Web Serial transport
    ui/
      gauges.js             SVG gauges + tiles
      app.js                app: connect flow, polling, DTC UI, log
test/protocol.test.mjs      automated protocol tests (node:test-free, assert)
```

## รายละเอียดโปรโตคอล (จุดที่แก้บั๊คบ่อย)

- **Framing** — CAN: `7DF1` + 8 data bytes (เติม 0) / ISO 9141 & J1850: `7E81` + 6 data bytes; parser รับ response ทั้ง `7D81`/`7E81` headers และ raw
- **Local echo (ATL1)** — response ของ ELM327 จะ echo คำสั่งก่อน — layer ต้อง skip บรรทัดที่เท่ากับคำสั่งที่ส่ง
- **Multi-frame** — mode 03 (DTC), 05 (freeze), 09 (VIN) ตอบหลายเฟรมจนกว่าจะ `READY` — ตัด padding `00` แล้วค่อย decode
- **NRC** — `7F <pid> <nrc>` → แปลผลตาม ISO 14229 (0x31 = service not supported ฯลฯ)
- **DTC encoding** — 16-bit: `0x2000 + ค่า 4 ตัวเลข` (เช่น P0301 = `0x212D`), type nibble P/C/B/U = 2/3/4/5
- **Size per frame** — ISO 9141 รับ payload ได้ 6 bytes → batch PID ≤ 3 data bytes/frame; CAN ≤ 4 bytes/frame (chunk อัตโนมัติตามโปรโตคอล)

## ข้อจำกัด

- Web Bluetooth/Serial รองรับเฉพาะ Chromium (Chrome/Edge)
- Simulator เป็นค่าประมาณเพื่อ demo/ทดสอบ ไม่ใช่ค่าจริงจากรถ
- อ่าน DTC/ข้อมูลได้เท่านั้น — ไม่สนับสนุน write/flash ECU
