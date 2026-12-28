// RallyAdvisor button: one button on a Pro Micro nRF52840 (nice!nano compatible), read by the app over Bluetooth LE.
//
// Wiring: button between pin 017 (P0.17) and GND, nothing else.
//
// The characteristic holds two bytes and is sent on every change: [number of presses, wraps at 256] [1 down, 0 up].
// Over USB serial, "p" acts as a press, for tests without a button.

#include <bluefruit.h>
#include <nrf_gpio.h>

#define SERVICE_UUID "6b1f0001-3c5e-4c0b-9d57-5a3f7e2ab6c4"
#define PRESS_UUID "6b1f0002-3c5e-4c0b-9d57-5a3f7e2ab6c4"

static const uint32_t LED = NRF_GPIO_PIN_MAP(0, 15);
static const uint32_t BUTTON = NRF_GPIO_PIN_MAP(0, 17);
static const uint32_t DEBOUNCE_MS = 15;

BLEService service(SERVICE_UUID);
BLECharacteristic pressChar(PRESS_UUID);
uint8_t presses = 0;
bool wasDown = false;

void report(bool down) {
  if (down) presses++;
  uint8_t value[2] = {presses, (uint8_t)(down ? 1 : 0)};
  pressChar.write(value, sizeof(value));
  bool sent = pressChar.notify(value, sizeof(value));
  nrf_gpio_pin_write(LED, down);
  Serial.printf("%s %u %s\n", down ? "down" : "up", presses, sent ? "sent" : "no phone");
}

void onConnect(uint16_t handle) {
  // Answers within about 50 ms, but may sleep through 9 of 10 radio slots while nothing happens.
  Bluefruit.Connection(handle)->requestConnectionParameter(40, 9, 600);
  Serial.println("connected");
}

void onDisconnect(uint16_t, uint8_t reason) {
  Serial.printf("disconnected 0x%02X\n", reason);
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

  service.begin();
  pressChar.setProperties(CHR_PROPS_READ | CHR_PROPS_NOTIFY);
  pressChar.setPermission(SECMODE_OPEN, SECMODE_NO_ACCESS);
  pressChar.setFixedLen(2);
  pressChar.begin();
  uint8_t zero[2] = {0, 0};
  pressChar.write(zero, sizeof(zero));

  Bluefruit.Advertising.addFlags(BLE_GAP_ADV_FLAGS_LE_ONLY_GENERAL_DISC_MODE);
  Bluefruit.Advertising.addService(service);
  Bluefruit.ScanResponse.addName();
  Bluefruit.Advertising.restartOnDisconnect(true);
  Bluefruit.Advertising.setInterval(160, 1636);  // 100 ms at first, about 1 s later
  Bluefruit.Advertising.setFastTimeout(30);
  Bluefruit.Advertising.start(0);
}

void loop() {
  bool down = nrf_gpio_pin_read(BUTTON) == 0;
  if (down != wasDown) {
    delay(DEBOUNCE_MS);
    if ((nrf_gpio_pin_read(BUTTON) == 0) == down) {
      wasDown = down;
      report(down);
    }
  }
  while (Serial.available()) {
    if (Serial.read() == 'p') {
      report(true);
      delay(50);
      report(false);
    }
  }
  delay(10);  // the chip sleeps in here
}
