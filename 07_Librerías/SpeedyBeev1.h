// SpeedyBeev1 - Librería Principal
// Incluye todas las funcionalidades de la placa

#ifndef SPEEDYBEEV1_H
#define SPEEDYBEEV1_H

#include <Arduino.h>
#include "../01_Motor_Control/motor_library.h"
#include "../02_Button_Input/button_handler.h"

// Definiciones globales
#define SPEEDYBEEV1_VERSION "1.0"

// Pines del sistema
namespace SpeedyBeev1 {
  // Motores
  const int M1_A = 5;
  const int M1_B = 6;
  const int M2_A = 10;
  const int M2_B = 11;
  
  // Botones
  const int K1 = 13;
  const int K2 = 12;
  
  // Entradas Analógicas
  const int A0 = 14;  // A0
  const int A1 = 15;  // A1
  const int A2 = 16;  // A2
  const int A3 = 17;  // A3
  
  // Comunicación
  const int SERIAL_BAUD = 115200;
  const int I2C_SPEED = 400000;  // 400kHz
  
  // Velocidades preestablecidas
  const int SPEED_STOP = 0;
  const int SPEED_SLOW = 85;      // 33%
  const int SPEED_MEDIUM = 170;   // 67%
  const int SPEED_FAST = 255;     // 100%
  const int SPEED_DEFAULT = 180;  // 71%
}

// Clase unificada de la placa
class SpeedyBeev1Controller {
  private:
    MotorController motorCtrl;
    ButtonHandler buttonCtrl;
    bool initialized = false;
    
  public:
    SpeedyBeev1Controller() {}
    
    // Inicialización completa
    void begin(bool enableSerial = true) {
      motorCtrl.begin();
      buttonCtrl.begin();
      
      if (enableSerial) {
        Serial.begin(SpeedyBeev1::SERIAL_BAUD);
        delay(100);
        Serial.println("\n\n=== SpeedyBeev1 v" SPEEDYBEEV1_VERSION " ===");
        Serial.println("Sistema inicializado correctamente");
      }
      
      initialized = true;
    }
    
    // Acceso a controladores
    MotorController& motors() {
      return motorCtrl;
    }
    
    ButtonHandler& buttons() {
      return buttonCtrl;
    }
    
    // Modo de depuración
    void debugMode() {
      if (!Serial) return;
      
      Serial.println("\n[DEBUG MODE]");
      Serial.println("F: Motor adelante, B: Motor atrás");
      Serial.println("L: Girar izq, R: Girar der, S: Parar");
      Serial.println("?: Leer sensores");
      
      while (true) {
        if (Serial.available()) {
          char cmd = Serial.read();
          
          switch (cmd) {
            case 'F':
              motorCtrl.moveForward(200);
              Serial.println("Forward");
              break;
            case 'B':
              motorCtrl.moveBackward(200);
              Serial.println("Backward");
              break;
            case 'L':
              motorCtrl.turnLeft(200);
              Serial.println("Left");
              break;
            case 'R':
              motorCtrl.turnRight(200);
              Serial.println("Right");
              break;
            case 'S':
              motorCtrl.stop();
              Serial.println("Stop");
              break;
            case '?':
              printAnalogValues();
              break;
          }
        }
      }
    }
    
    // Imprimir valores analógicos
    void printAnalogValues() {
      Serial.print("A0:");
      Serial.print(analogRead(A0));
      Serial.print(" A1:");
      Serial.print(analogRead(A1));
      Serial.print(" A2:");
      Serial.print(analogRead(A2));
      Serial.print(" A3:");
      Serial.println(analogRead(A3));
    }
};

#endif // SPEEDYBEEV1_H
