// SpeedyBeev1 - Minisumo Autónomo
// Robot de combate minisumo completamente autónomo

#include "../01_Motor_Control/motor_library.h"

MotorController motors;

// Pines de sensores
const int IR_FRONTAL_LEFT = A0;   // Sensor IR frontal izquierdo
const int IR_FRONTAL_RIGHT = A1;  // Sensor IR frontal derecho
const int EDGE_SENSOR_LEFT = A2;  // Sensor de borde izquierdo
const int EDGE_SENSOR_RIGHT = A3; // Sensor de borde derecho

// Configuración
const int IR_THRESHOLD = 400;    // Umbral para detectar oponente
const int EDGE_THRESHOLD = 500;  // Umbral para detectar borde
const int SPEED_ATTACK = 255;    // Velocidad ataque máximo
const int SPEED_SEARCH = 180;    // Velocidad búsqueda
const int SPEED_RETREAT = 150;   // Velocidad retirada

void setup() {
  motors.begin();
  Serial.begin(115200);
  Serial.println("[STARTUP] Minisumo Autónomo Iniciado");
  delay(1000);
}

void loop() {
  // Leer sensores
  int irLeft = analogRead(IR_FRONTAL_LEFT);
  int irRight = analogRead(IR_FRONTAL_RIGHT);
  int edgeLeft = analogRead(EDGE_SENSOR_LEFT);
  int edgeRight = analogRead(EDGE_SENSOR_RIGHT);

  // Debug cada 500ms
  static unsigned long lastDebug = 0;
  if (millis() - lastDebug > 500) {
    Serial.print("IR_L:");
    Serial.print(irLeft);
    Serial.print(" IR_R:");
    Serial.print(irRight);
    Serial.print(" EDGE_L:");
    Serial.print(edgeLeft);
    Serial.print(" EDGE_R:");
    Serial.println(edgeRight);
    lastDebug = millis();
  }

  // Lógica de combate
  
  // 1. DEFENSA: Si detecta borde, retroceder
  if (edgeLeft > EDGE_THRESHOLD || edgeRight > EDGE_THRESHOLD) {
    Serial.println("[ACTION] Borde detectado - Retirarse");
    motors.moveBackward(SPEED_RETREAT);
    delay(300);
    motors.turnRight(SPEED_ATTACK);
    delay(400);
  }
  // 2. ATAQUE: Si detecta oponente, atacar recto
  else if (irLeft > IR_THRESHOLD || irRight > IR_THRESHOLD) {
    Serial.println("[ACTION] Oponente detectado - Ataque!");
    motors.moveForward(SPEED_ATTACK);
  }
  // 3. BÚSQUEDA: Si no hay oponente, girar buscando
  else {
    Serial.println("[ACTION] Buscando oponente...");
    motors.turnRight(SPEED_SEARCH);
  }

  delay(50);  // Control loop
}
