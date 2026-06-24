// SpeedyBeev1 - Minisumo RC
// Control remoto vía UART/Bluetooth

#include "../01_Motor_Control/motor_library.h"

MotorController motors;

// Pines de sensores (opcional)
const int IR_FRONTAL_LEFT = A0;
const int IR_FRONTAL_RIGHT = A1;
const int EDGE_SENSOR_LEFT = A2;
const int EDGE_SENSOR_RIGHT = A3;

int currentSpeed = 180;  // Velocidad actual (0-255)

void setup() {
  motors.begin();
  Serial.begin(115200);
  Serial.println("SpeedyBeev1 RC Mode Active");
  Serial.println("F=Forward, B=Backward, L=Left, R=Right, S=Stop");
  Serial.println("+=Speed Up, -=Speed Down, ?=Sensor Status");
}

void loop() {
  // Leer comando de puerto serial
  if (Serial.available() > 0) {
    char command = Serial.read();
    
    // Debug
    Serial.print("[CMD] ");
    Serial.println(command);

    switch (command) {
      case 'F':  // Adelante
      case 'f':
        motors.moveForward(currentSpeed);
        Serial.println("Forward");
        break;

      case 'B':  // Atrás
      case 'b':
        motors.moveBackward(currentSpeed);
        Serial.println("Backward");
        break;

      case 'L':  // Girar izquierda
      case 'l':
        motors.turnLeft(currentSpeed);
        Serial.println("Left");
        break;

      case 'R':  // Girar derecha
      case 'r':
        motors.turnRight(currentSpeed);
        Serial.println("Right");
        break;

      case 'S':  // Parar
      case 's':
        motors.stop();
        Serial.println("Stop");
        break;

      case '+':  // Aumentar velocidad
        currentSpeed = min(255, currentSpeed + 10);
        Serial.print("Speed Up: ");
        Serial.println(currentSpeed);
        break;

      case '-':  // Disminuir velocidad
        currentSpeed = max(0, currentSpeed - 10);
        Serial.print("Speed Down: ");
        Serial.println(currentSpeed);
        break;

      case '?':  // Solicitar estado de sensores
        reportSensors();
        break;

      case 'T':  // Test motores
      case 't':
        testMotors();
        break;

      default:
        Serial.println("Comando no reconocido");
    }
  }
}

void reportSensors() {
  int irLeft = analogRead(IR_FRONTAL_LEFT);
  int irRight = analogRead(IR_FRONTAL_RIGHT);
  int edgeLeft = analogRead(EDGE_SENSOR_LEFT);
  int edgeRight = analogRead(EDGE_SENSOR_RIGHT);
  
  Serial.print("IR_L:");
  Serial.print(irLeft);
  Serial.print(" IR_R:");
  Serial.print(irRight);
  Serial.print(" EDGE_L:");
  Serial.print(edgeLeft);
  Serial.print(" EDGE_R:");
  Serial.println(edgeRight);
}

void testMotors() {
  Serial.println("[TEST] Motor 1 Forward");
  motors.setSpeed(0, 200, true);
  delay(1000);
  motors.stop();
  delay(500);
  
  Serial.println("[TEST] Motor 1 Backward");
  motors.setSpeed(0, 200, false);
  delay(1000);
  motors.stop();
  delay(500);
  
  Serial.println("[TEST] Motor 2 Forward");
  motors.setSpeed(1, 200, true);
  delay(1000);
  motors.stop();
  delay(500);
  
  Serial.println("[TEST] Motor 2 Backward");
  motors.setSpeed(1, 200, false);
  delay(1000);
  motors.stop();
  
  Serial.println("[TEST] Complete");
}
