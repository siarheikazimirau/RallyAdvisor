// RallyAdvisor button: one button on a Pro Micro nRF52840 (nice!nano compatible), read by the app over Bluetooth LE.
//
// Wiring: button between pin 017 (P0.17) and GND, nothing else. The protocol is described in README.md.
//
// Over USB serial, for tests without a button: "p" acts as a press, "x" forgets the owner, "i" prints the state.

#include <Adafruit_LittleFS.h>
#include <InternalFileSystem.h>
#include <bluefruit.h>
#include <nrf_gpio.h>

#define SERVICE_UUID "6b1f0001-3c5e-4c0b-9d57-5a3f7e2ab6c4"
#define PRESS_UUID "6b1f0002-3c5e-4c0b-9d57-5a3f7e2ab6c4"
#define KEY_UUID "6b1f0003-3c5e-4c0b-9d57-5a3f7e2ab6c4"

static const uint32_t LED = NRF_GPIO_PIN_MAP(0, 15);
static const uint32_t BUTTON = NRF_GPIO_PIN_MAP(0, 17);
static const uint32_t DEBOUNCE_MS = 15;
static const uint32_t BIND_WINDOW_MS = 20000;  // a free button can be bound this long after a press
static const uint32_t KEY_TIMEOUT_MS = 10000;  // a phone that does not show its key by then is dropped
static const uint32_t RESET_MIN_MS = 5000;     // held from power-on and let go within these limits: forget the owner
static const uint32_t RESET_MAX_MS = 15000;

static const uint8_t KEY_LEN = 20;  // the first ID_LEN bytes are the phone's public id, the rest is secret
static const uint8_t ID_LEN = 4;
static const char* OWNER_FILE = "/owner";

enum Advert : uint8_t { FREE = 0, BINDING = 1, OWNED = 2 };
enum Event : uint8_t { UP = 0, DOWN = 1, ACCEPTED = 2, REFUSED = 3 };

BLEService service(SERVICE_UUID);
BLECharacteristic pressChar(PRESS_UUID);
BLECharacteristic keyChar(KEY_UUID);

uint8_t owner[KEY_LEN];
bool owned = false;
uint8_t presses = 0;
bool wasDown = false;
uint32_t bindUntil = 0;  // 0: no window

// Written by the Bluetooth task, handled in loop().
volatile uint16_t phone = BLE_CONN_HANDLE_INVALID;
volatile bool accepted = false;
volatile bool keyArrived = false;
volatile uint32_t connectedAt = 0;
uint8_t shownKey[KEY_LEN];

using namespace Adafruit_LittleFS_Namespace;

void loadOwner() {
  File file(InternalFS);
  if (file.open(OWNER_FILE, FILE_O_READ)) {
    owned = file.read(owner, KEY_LEN) == KEY_LEN;
    file.close();
  }
}

bool saveOwner(const uint8_t* key) {
  InternalFS.remove(OWNER_FILE);
  File file(InternalFS);
  if (!file.open(OWNER_FILE, FILE_O_WRITE)) return false;
  bool ok = file.write(key, KEY_LEN) == KEY_LEN;
  file.close();
  if (ok) {
    memcpy(owner, key, KEY_LEN);
    owned = true;
  }
  return ok;
}

// Shows in the advert whether the button is free, waits to be bound, or whose it is, so that other phones stay away.
void advertise() {
  bool idle = phone == BLE_CONN_HANDLE_INVALID;
  if (idle) Bluefruit.Advertising.stop();
  uint8_t data[2 + 1 + ID_LEN] = {0xFF, 0xFF, FREE};  // 0xFFFF: no registered company
  if (owned) {
    data[2] = OWNED;
    memcpy(data + 3, owner, ID_LEN);
  } else if (bindUntil) {
    data[2] = BINDING;
  }
  Bluefruit.Advertising.clearData();
  Bluefruit.Advertising.addFlags(BLE_GAP_ADV_FLAGS_LE_ONLY_GENERAL_DISC_MODE);
  Bluefruit.Advertising.addService(service);
  Bluefruit.Advertising.addManufacturerData(data, sizeof(data));
  if (idle) Bluefruit.Advertising.start(0);
}

void forgetOwner() {
  InternalFS.remove(OWNER_FILE);
  owned = false;
  bindUntil = 0;
  if (phone != BLE_CONN_HANDLE_INVALID) Bluefruit.disconnect(phone);
  advertise();
  Serial.println("owner forgotten");
}

void blink(int times) {
  while (times--) {
    nrf_gpio_pin_set(LED);
    delay(80);
    nrf_gpio_pin_clear(LED);
    delay(80);
  }
}

bool send(Event event) {
  uint8_t value[2] = {presses, event};
  return pressChar.notify(value, sizeof(value));
}

void report(bool down) {
  if (down) presses++;
  bool sent = accepted && send(down ? DOWN : UP);
  nrf_gpio_pin_write(LED, down);
  Serial.printf("%s %u %s\n", down ? "down" : "up", presses, sent ? "sent" : "no phone");
  if (down && !owned && !accepted) {
    bindUntil = max(millis() + BIND_WINDOW_MS, (uint32_t)1);
    advertise();
    Serial.println("can be bound now");
  }
}

void onConnect(uint16_t handle) {
  accepted = false;
  keyArrived = false;
  connectedAt = millis();
  phone = handle;
  Serial.println("connected");
}

void onDisconnect(uint16_t, uint8_t reason) {
  phone = BLE_CONN_HANDLE_INVALID;
  accepted = false;
  Serial.printf("disconnected 0x%02X\n", reason);
}

void onKey(uint16_t, BLECharacteristic*, uint8_t* data, uint16_t len) {
  if (len != KEY_LEN || keyArrived) return;
  memcpy(shownKey, data, KEY_LEN);
  keyArrived = true;
}

void checkPhone() {
  if (phone == BLE_CONN_HANDLE_INVALID || accepted) return;
  if (!keyArrived) {
    if (millis() - connectedAt > KEY_TIMEOUT_MS) {
      Serial.println("no key");
      Bluefruit.disconnect(phone);
      connectedAt = millis();
    }
    return;
  }
  bool ok = owned && memcmp(shownKey, owner, KEY_LEN) == 0;
  bool binds = !owned && bindUntil && saveOwner(shownKey);
  keyArrived = false;
  if (ok || binds) {
    accepted = true;
    bindUntil = 0;
    // From here on the button may sleep through 9 of 10 radio slots while nothing happens. Not earlier: every answer to
    // the phone then takes up to half a second, and Apple devices ask so much at first that the key would come too late.
    Bluefruit.Connection(phone)->requestConnectionParameter(40, 9, 600);
    send(ACCEPTED);
    Serial.println(binds ? "bound" : "owner is here");
    if (binds) {
      advertise();  // for the time after this connection
      blink(3);
    }
  } else {
    send(REFUSED);
    Serial.println("refused");
    delay(300);
    if (phone != BLE_CONN_HANDLE_INVALID) Bluefruit.disconnect(phone);
    connectedAt = millis();
  }
}

// Held from power-on for 5 to 15 s and let go. A button that is stuck, or a latching one left in, changes nothing.
void checkReset() {
  uint32_t start = millis();
  while (nrf_gpio_pin_read(BUTTON) == 0) {
    uint32_t held = millis() - start;
    if (held > RESET_MAX_MS) break;
    nrf_gpio_pin_write(LED, held > RESET_MIN_MS && (held / 100) % 2);
    delay(10);
  }
  uint32_t held = millis() - start;
  nrf_gpio_pin_clear(LED);
  if (held >= RESET_MIN_MS && held <= RESET_MAX_MS) forgetOwner();
}

void setup() {
  Serial.begin(115200);
  nrf_gpio_cfg_output(LED);
  nrf_gpio_pin_clear(LED);
  nrf_gpio_cfg_input(BUTTON, NRF_GPIO_PIN_PULLUP);

  Bluefruit.autoConnLed(false);
  // Room for 6 unsent messages, so that quick presses are not dropped while the phone is slow to answer.
  Bluefruit.configPrphConn(BLE_GATT_ATT_MTU_DEFAULT, BLE_GAP_EVENT_LENGTH_DEFAULT, 6, BLE_GATTC_WRITE_CMD_TX_QUEUE_SIZE_DEFAULT);
  Bluefruit.begin();
  Bluefruit.setTxPower(4);
  Bluefruit.setName("RA Button");
  Bluefruit.Periph.setConnectCallback(onConnect);
  Bluefruit.Periph.setDisconnectCallback(onDisconnect);
  InternalFS.begin();
  loadOwner();

  service.begin();
  pressChar.setProperties(CHR_PROPS_NOTIFY);
  pressChar.setPermission(SECMODE_OPEN, SECMODE_NO_ACCESS);
  pressChar.setFixedLen(2);
  pressChar.begin();
  keyChar.setProperties(CHR_PROPS_WRITE);
  keyChar.setPermission(SECMODE_NO_ACCESS, SECMODE_OPEN);
  keyChar.setMaxLen(KEY_LEN);
  keyChar.setWriteCallback(onKey);
  keyChar.begin();

  Bluefruit.ScanResponse.addName();
  Bluefruit.Advertising.restartOnDisconnect(true);
  Bluefruit.Advertising.setInterval(160, 1636);  // 100 ms at first, about 1 s later
  Bluefruit.Advertising.setFastTimeout(30);
  checkReset();
  wasDown = nrf_gpio_pin_read(BUTTON) == 0;
  advertise();
}

void loop() {
  checkPhone();
  if (bindUntil && phone == BLE_CONN_HANDLE_INVALID && (int32_t)(millis() - bindUntil) > 0) {
    bindUntil = 0;
    advertise();
    Serial.println("binding time is over");
  }
  bool down = nrf_gpio_pin_read(BUTTON) == 0;
  if (down != wasDown) {
    delay(DEBOUNCE_MS);
    if ((nrf_gpio_pin_read(BUTTON) == 0) == down) {
      wasDown = down;
      report(down);
    }
  }
  while (Serial.available()) {
    switch (Serial.read()) {
      case 'p':
        report(true);
        delay(50);
        report(false);
        break;
      case 'x':
        forgetOwner();
        break;
      case 'i':
        Serial.printf("%s, %s\n", owned ? "owned" : "free", accepted ? "owner connected" : phone != BLE_CONN_HANDLE_INVALID ? "phone connected" : "no phone");
        break;
    }
  }
  delay(10);  // the chip sleeps in here
}
