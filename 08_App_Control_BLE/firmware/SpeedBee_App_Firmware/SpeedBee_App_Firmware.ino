/*
   ==========================================================
    SpeedBee - Firmware para la app SpeedBee (sin RemoteXY)
    ESP32-C3 Super Mini + BLE
   ==========================================================
   - Nombre Bluetooth: "SpeedBee"
   - La app SpeedBee.apk envia paquetes de 5 bytes:
        [0] 0x53 ('S')  cabecera
        [1] x   int8  -100..100  (giro)
        [2] y   int8  -100..100  (avance)
        [3] vmax uint8   0..100  (limite de velocidad %)
                 bit 7 (0x80) = STOP de emergencia
        [4] checksum = b0 ^ b1 ^ b2 ^ b3
   - Mezcla tipo tanque + aceleracion rapida (sin retraso)
   - Arranque con PWM minimo para que el motor responda al instante
   - Frenado inmediato al soltar y boton STOP con freno activo
   - Seguridad: si no llegan paquetes por 600 ms, frena
   - LED: apagado = sin conexion, fijo = conectado y quieto,
          parpadeo = en movimiento

   Placa en Arduino IDE: "ESP32C3 Dev Module" (core ESP32 2.x o 3.x)
   No necesita librerias extra.
*/

#include <BLEDevice.h>
#include <BLEServer.h>
#include <BLEUtils.h>
#include <BLE2902.h>

#define NOMBRE_BLE   "SpeedBee"
#define SERVICE_UUID "6E400001-B5A3-F393-E0A9-E50E24DCCA9E"
#define RX_UUID      "6E400002-B5A3-F393-E0A9-E50E24DCCA9E"  // app -> robot
#define TX_UUID      "6E400003-B5A3-F393-E0A9-E50E24DCCA9E"  // robot -> app

//================== PINES (tu placa) ==================
const int M1_A = 7;   // Motor 1 (izquierdo)
const int M1_B = 10;
const int M2_A = 2;   // Motor 2 (derecho)
const int M2_B = 8;
const int LED  = 20;

//================== AJUSTES ===========================
const int VEL_MAX      = 255;
const int PWM_MINIMO   = 90;    // PWM con el que el motor empieza a girar (sube si tarda en arrancar)
const int ZONA_MUERTA  = 6;     // de 100
const int TIEMPO_ACELERACION_MS = 60;  // 0 -> maximo (0 = instantaneo)
const int TIEMPO_RAMPA = 4;     // ms entre pasos
const bool FRENO_ACTIVO = true; // al soltar/STOP: frena en seco (no rueda libre)
const int  TIEMPO_FRENO_MS = 120;
const unsigned long TIMEOUT_MS = 500;

const bool INVERTIR_M1 = false;           // motor 1 gira al reves
const bool INVERTIR_M2 = false;           // motor 2 gira al reves
const bool INTERCAMBIAR_MOTORES = false;  // izquierda/derecha cruzados

//================== ESTADO ============================
volatile int8_t  cmdX = 0, cmdY = 0;
volatile uint8_t cmdVmax = 100;
volatile bool cmdStop = false;
volatile unsigned long ultimoPaquete = 0;
volatile bool conectado = false;

BLEServer* servidor = nullptr;
bool reanunciar = false;

int velIzq = 0, velDer = 0;
int pwmAplicado[2][2] = {{-1, -1}, {-1, -1}};   // evita reescribir el PWM si no cambia
unsigned long frenoHasta = 0;
unsigned long ultimoPasoRampa = 0, ultimoParpadeo = 0;
bool estadoLed = false;

//================== BLE CALLBACKS =====================
class ServerCB : public BLEServerCallbacks {
  void onConnect(BLEServer* s) override {
    conectado = true;
    ultimoPaquete = millis();
    Serial.println("App conectada");
  }
  // Pedir un intervalo de conexion corto (7.5-15 ms) => menos retraso
#if defined(CONFIG_BLUEDROID_ENABLED)
  void onConnect(BLEServer* s, esp_ble_gatts_cb_param_t* param) override {
    s->updateConnParams(param->connect.remote_bda, 6, 12, 0, 400);
  }
#endif
#if defined(CONFIG_NIMBLE_ENABLED)
  void onConnect(BLEServer* s, ble_gap_conn_desc* desc) override {
    s->updateConnParams(desc->conn_handle, 6, 12, 0, 400);
  }
#endif
  void onDisconnect(BLEServer* s) override {
    conectado = false;
    cmdX = 0; cmdY = 0;
    reanunciar = true;
    Serial.println("App desconectada");
  }
};

class RxCB : public BLECharacteristicCallbacks {
  void onWrite(BLECharacteristic* c) override {
    uint8_t* d = c->getData();
    size_t n = c->getLength();
    if (n < 5 || d[0] != 0x53) return;
    if ((uint8_t)(d[0] ^ d[1] ^ d[2] ^ d[3]) != d[4]) return;

    cmdX    = constrain((int8_t)d[1], -100, 100);
    cmdY    = constrain((int8_t)d[2], -100, 100);
    cmdStop = (d[3] & 0x80) != 0;
    cmdVmax = min((int)(d[3] & 0x7F), 100);
    ultimoPaquete = millis();
  }
};

//======================================================

void setup() {
  Serial.begin(115200);

  pinMode(M1_A, OUTPUT); pinMode(M1_B, OUTPUT);
  pinMode(M2_A, OUTPUT); pinMode(M2_B, OUTPUT);
  pinMode(LED, OUTPUT);
  detener();

  BLEDevice::init(NOMBRE_BLE);
  servidor = BLEDevice::createServer();
  servidor->setCallbacks(new ServerCB());

  BLEService* servicio = servidor->createService(SERVICE_UUID);

  BLECharacteristic* rx = servicio->createCharacteristic(
      RX_UUID,
      BLECharacteristic::PROPERTY_WRITE | BLECharacteristic::PROPERTY_WRITE_NR);
  rx->setCallbacks(new RxCB());

  BLECharacteristic* tx = servicio->createCharacteristic(
      TX_UUID, BLECharacteristic::PROPERTY_NOTIFY);
  tx->addDescriptor(new BLE2902());

  servicio->start();

  BLEAdvertising* adv = BLEDevice::getAdvertising();
  adv->addServiceUUID(SERVICE_UUID);
  adv->setScanResponse(true);
  BLEDevice::startAdvertising();

  Serial.println("SpeedBee listo - esperando la app");
}

//======================================================

void loop() {
  // Volver a anunciarse tras una desconexion
  if (reanunciar) {
    delay(200);
    BLEDevice::startAdvertising();
    reanunciar = false;
  }

  int objIzq = 0, objDer = 0;
  bool enLinea = conectado && (millis() - ultimoPaquete < TIMEOUT_MS);

  if (enLinea && !cmdStop) calcularObjetivo(objIzq, objDer);

  // STOP o perdida de conexion: freno inmediato
  if (cmdStop || !enLinea) {
    if (velIzq != 0 || velDer != 0) frenoHasta = millis() + TIEMPO_FRENO_MS;
    velIzq = 0; velDer = 0;
  } else if (millis() - ultimoPasoRampa >= TIEMPO_RAMPA) {
    ultimoPasoRampa = millis();
    int antes = abs(velIzq) + abs(velDer);
    velIzq = acercar(velIzq, objIzq);
    velDer = acercar(velDer, objDer);
    if (antes > 0 && velIzq == 0 && velDer == 0) frenoHasta = millis() + TIEMPO_FRENO_MS;
  }

  bool frenar = FRENO_ACTIVO && velIzq == 0 && velDer == 0 && millis() < frenoHasta;

  if (INTERCAMBIAR_MOTORES) { moverMotor(2, velIzq, frenar); moverMotor(1, velDer, frenar); }
  else                      { moverMotor(1, velIzq, frenar); moverMotor(2, velDer, frenar); }

  actualizarLed();
  delay(1);
}

//======================================================
void calcularObjetivo(int &izq, int &der) {
  int x = cmdX, y = cmdY;
  if (abs(x) < ZONA_MUERTA) x = 0;
  if (abs(y) < ZONA_MUERTA) y = 0;

  int mi = y + x;
  int md = y - x;
  int mayor = max(abs(mi), abs(md));
  if (mayor > 100) { mi = mi * 100 / mayor; md = md * 100 / mayor; }

  long tope = (long)VEL_MAX * cmdVmax / 100;
  izq = escalar(mi, tope);
  der = escalar(md, tope);
}

// -100..100 -> PWM, saltando la zona donde el motor no gira
int escalar(int v, long tope) {
  if (v == 0) return 0;
  long minimo = min((long)PWM_MINIMO, tope);
  long pwm = minimo + (long)(abs(v) - 1) * (tope - minimo) / 99;
  return v > 0 ? (int)pwm : -(int)pwm;
}

int acercar(int actual, int objetivo) {
  if (actual == objetivo) return actual;

  // Soltar o cambiar de sentido: inmediato (sin esperar)
  if (objetivo == 0 || (actual > 0 && objetivo < 0) || (actual < 0 && objetivo > 0)) {
    if (objetivo == 0 || TIEMPO_ACELERACION_MS == 0) return objetivo;
    actual = 0;
  }
  // Bajar velocidad: inmediato
  if (abs(objetivo) < abs(actual)) return objetivo;

  if (TIEMPO_ACELERACION_MS == 0) return objetivo;

  // Arrancar directo en el PWM minimo (el motor responde al instante)
  if (actual == 0) {
    int arranque = min(PWM_MINIMO, abs(objetivo));
    actual = objetivo > 0 ? arranque : -arranque;
  }

  int paso = max(1, (VEL_MAX * TIEMPO_RAMPA) / TIEMPO_ACELERACION_MS);
  if (actual < objetivo) { actual += paso; if (actual > objetivo) actual = objetivo; }
  else                   { actual -= paso; if (actual < objetivo) actual = objetivo; }
  return actual;
}

void escribir(int idxMotor, int idxPin, int pin, int valor) {
  if (pwmAplicado[idxMotor][idxPin] == valor) return;
  pwmAplicado[idxMotor][idxPin] = valor;
  analogWrite(pin, valor);
}

// Segun tu codigo original, "adelante" = PWM en el pin B
void moverMotor(int motor, int vel, bool frenar) {
  int pinAdelante, pinAtras; bool inv;
  if (motor == 1) { pinAdelante = M1_B; pinAtras = M1_A; inv = INVERTIR_M1; }
  else            { pinAdelante = M2_B; pinAtras = M2_A; inv = INVERTIR_M2; }
  if (inv) vel = -vel;
  vel = constrain(vel, -255, 255);
  int m = motor - 1;

  if (frenar)       { escribir(m, 0, pinAdelante, 255); escribir(m, 1, pinAtras, 255); }  // freno activo
  else if (vel > 0) { escribir(m, 1, pinAtras, 0);      escribir(m, 0, pinAdelante, vel); }
  else if (vel < 0) { escribir(m, 0, pinAdelante, 0);   escribir(m, 1, pinAtras, -vel); }
  else              { escribir(m, 0, pinAdelante, 0);   escribir(m, 1, pinAtras, 0); }
}

void detener() {
  analogWrite(M1_A, 0); analogWrite(M1_B, 0);
  analogWrite(M2_A, 0); analogWrite(M2_B, 0);
}

void actualizarLed() {
  if (!conectado) { digitalWrite(LED, LOW); return; }
  if (velIzq != 0 || velDer != 0) {
    if (millis() - ultimoParpadeo >= 150) {
      ultimoParpadeo = millis();
      estadoLed = !estadoLed;
      digitalWrite(LED, estadoLed);
    }
  } else {
    digitalWrite(LED, HIGH);
  }
}
