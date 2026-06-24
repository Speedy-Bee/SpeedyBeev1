// Ejemplo Completo - SpeedyBeev1
// Demuestra todas las funcionalidades

#include "../SpeedyBeev1.h"

SpeedyBeev1Controller robot;

void setup() {
  robot.begin(true);  // Habilitar debug serial
  delay(2000);
}

void loop() {
  // Ejemplo 1: Control de motores
  Serial.println("\n[MOTOR TEST]");
  robot.motors().moveForward(200);
  delay(1000);
  robot.motors().stop();
  
  // Ejemplo 2: Lectura de botones
  Serial.println("[BUTTON TEST]");
  robot.buttons().update();
  if (robot.buttons().isK1Pressed()) {
    Serial.println("K1 detectado");
  }
  
  // Ejemplo 3: Lectura de sensores
  Serial.println("[SENSOR TEST]");
  robot.printAnalogValues();
  
  // Esperar
  delay(500);
}
