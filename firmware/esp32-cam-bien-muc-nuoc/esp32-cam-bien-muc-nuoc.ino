/*
  Node đo mực nước ESP32 – ghép nối với app cảnh báo.
  Thư viện cần cài (Arduino IDE → Library Manager): PubSubClient, ArduinoJson.

  Cách ghép: cấp nguồn, mở Serial Monitor (115200). Mạch in "MA GHEP NOI: XXXXXX".
  Nhập mã đó vào app (tab Thiết bị).

  Giao thức MQTT (khớp với app):
    mạch → nuoc/<mã>/data  {"mm":182,"bat":86,"rssi":-72}   (mỗi 15 phút, hoặc khi nhận lệnh read)
    app  → nuoc/<mã>/cmd   {"cmd":"thr","lo":100,"hi":300} | {"cmd":"mute"} | {"cmd":"read"}
    mạch → nuoc/<mã>/ack   {"ok":true,"cmd":"..."}
*/
#include <WiFi.h>
#include <PubSubClient.h>
#include <ArduinoJson.h>

// ====== CẤU HÌNH ======
const char* WIFI_SSID = "TEN_WIFI";
const char* WIFI_PASS = "MAT_KHAU_WIFI";
const char* MQTT_HOST = "broker.hivemq.com";   // broker thử nghiệm công cộng; dùng broker riêng khi triển khai thật
const int   MQTT_PORT = 1883;

const int PIN_BUZZER = 25;
const int PIN_LED    = 26;
const int PIN_BAT    = 34;      // chân ADC đo pin (qua cầu chia áp), tuỳ mạch
const int PIN_TRIG   = 5;       // ví dụ cảm biến siêu âm JSN-SR04T
const int PIN_ECHO   = 18;
const int TANK_HEIGHT_MM = 400; // khoảng cách từ cảm biến xuống đáy

const unsigned long READ_EVERY_MS = 15UL * 60UL * 1000UL;
// ======================

int loMm = 100, hiMm = 300;
int overCount = 0, underCount = 0;
bool alarmOn = false, muted = false;
unsigned long lastRead = 0;
String code, tData, tCmd, tAck;

WiFiClient net;
PubSubClient mqtt(net);

// ĐỔI HÀM NÀY theo cảm biến thật của dự án. Trả về mực nước (mm), -1 nếu lỗi.
int readLevelMm() {
  digitalWrite(PIN_TRIG, LOW);  delayMicroseconds(2);
  digitalWrite(PIN_TRIG, HIGH); delayMicroseconds(10);
  digitalWrite(PIN_TRIG, LOW);
  long us = pulseIn(PIN_ECHO, HIGH, 30000);
  if (us == 0) return -1;
  int distMm = (int)(us * 0.343 / 2.0);       // khoảng cách tới mặt nước
  return constrain(TANK_HEIGHT_MM - distMm, 0, TANK_HEIGHT_MM);
}

int readBatteryPercent() {                      // chỉnh theo mạch chia áp thực tế
  int raw = analogRead(PIN_BAT);
  return constrain(map(raw, 1900, 2600, 0, 100), 0, 100);
}

void setAlarm(bool on) {
  alarmOn = on;
  if (!on) muted = false;
  digitalWrite(PIN_LED, on ? HIGH : LOW);
  digitalWrite(PIN_BUZZER, (on && !muted) ? HIGH : LOW);
}

void publishReading(int mm) {
  JsonDocument d;
  d["mm"] = mm; d["bat"] = readBatteryPercent(); d["rssi"] = WiFi.RSSI();
  char buf[96]; serializeJson(d, buf);
  mqtt.publish(tData.c_str(), buf);
}

void doReading() {
  int mm = readLevelMm();
  if (mm < 0) return;                           // lỗi cảm biến: bỏ qua lần này
  overCount  = (mm > hiMm) ? overCount + 1 : 0;
  underCount = (mm < loMm) ? underCount + 1 : 0;
  if (overCount >= 3 || underCount >= 3) setAlarm(true);   // 3 lần đọc liên tiếp
  else if (alarmOn) setAlarm(false);                        // về bình thường thì tắt
  publishReading(mm);
  Serial.printf("mm=%d over=%d under=%d alarm=%d\n", mm, overCount, underCount, alarmOn);
}

void ack(const char* c) {
  JsonDocument d; d["ok"] = true; d["cmd"] = c;
  char buf[64]; serializeJson(d, buf);
  mqtt.publish(tAck.c_str(), buf);
}

void onMessage(char*, byte* payload, unsigned int len) {
  JsonDocument d;
  if (deserializeJson(d, payload, len)) return;
  const char* c = d["cmd"] | "";
  if (!strcmp(c, "thr")) { loMm = d["lo"] | loMm; hiMm = d["hi"] | hiMm; ack(c); }
  else if (!strcmp(c, "mute")) { muted = true; digitalWrite(PIN_BUZZER, LOW); ack(c); }
  else if (!strcmp(c, "read")) { doReading(); ack(c); }
}

void connectAll() {
  if (WiFi.status() != WL_CONNECTED) {
    WiFi.begin(WIFI_SSID, WIFI_PASS);
    while (WiFi.status() != WL_CONNECTED) delay(500);
  }
  while (!mqtt.connected()) {
    if (mqtt.connect(("esp32-" + code).c_str())) mqtt.subscribe(tCmd.c_str());
    else delay(3000);
  }
}

void setup() {
  Serial.begin(115200);
  pinMode(PIN_BUZZER, OUTPUT); pinMode(PIN_LED, OUTPUT);
  pinMode(PIN_TRIG, OUTPUT);   pinMode(PIN_ECHO, INPUT);

  uint64_t mac = ESP.getEfuseMac();
  char c[7]; snprintf(c, sizeof(c), "%06X", (uint32_t)(mac >> 24) & 0xFFFFFF);
  code = c;
  tData = "nuoc/" + code + "/data";
  tCmd  = "nuoc/" + code + "/cmd";
  tAck  = "nuoc/" + code + "/ack";
  Serial.println("MA GHEP NOI: " + code);

  mqtt.setServer(MQTT_HOST, MQTT_PORT);
  mqtt.setCallback(onMessage);
  connectAll();
  doReading();                                  // gửi gói đầu tiên ngay để app hoàn tất ghép nối
}

void loop() {
  if (!mqtt.connected() || WiFi.status() != WL_CONNECTED) connectAll();
  mqtt.loop();
  if (millis() - lastRead >= READ_EVERY_MS) { lastRead = millis(); doReading(); }
}
