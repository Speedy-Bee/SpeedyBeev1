// SpeedyBeev1 Motor Library
// Librería para control simplificado de motores

#ifndef MOTOR_LIBRARY_H
#define MOTOR_LIBRARY_H

#include <Arduino.h>

// Definiciones de motores
#define MOTOR_1 0
#define MOTOR_2 1

class MotorController {
  private:
    const int M1_A = 5;
    const int M1_B = 6;
    const int M2_A = 10;
    const int M2_B = 11;

  public:
    // Inicializar los pines de los motores
    void begin() {
      pinMode(M1_A, OUTPUT);
      pinMode(M1_B, OUTPUT);
      pinMode(M2_A, OUTPUT);
      pinMode(M2_B, OUTPUT);
      stop();
    }

    // Establecer velocidad de un motor
    // motor: MOTOR_1 o MOTOR_2
    // speed: 0-255 (0 = parado, 255 = máxima)
    // positive: true = adelante, false = atrás
    void setSpeed(int motor, int speed, bool forward = true) {
      speed = constrain(speed, 0, 255);
      
      if (motor == MOTOR_1) {
        if (forward) {
          analogWrite(M1_A, speed);
          analogWrite(M1_B, 0);
        } else {
          analogWrite(M1_A, 0);
          analogWrite(M1_B, speed);
        }
      } else if (motor == MOTOR_2) {
        if (forward) {
          analogWrite(M2_A, speed);
          analogWrite(M2_B, 0);
        } else {
          analogWrite(M2_A, 0);
          analogWrite(M2_B, speed);
        }
      }
    }

    // Detener un motor específico
    void stopMotor(int motor) {
      if (motor == MOTOR_1) {
        analogWrite(M1_A, 0);
        analogWrite(M1_B, 0);
      } else if (motor == MOTOR_2) {
        analogWrite(M2_A, 0);
        analogWrite(M2_B, 0);
      }
    }

    // Detener ambos motores
    void stop() {
      stopMotor(MOTOR_1);
      stopMotor(MOTOR_2);
    }

    // Movimiento adelante con velocidad
    void moveForward(int speed) {
      setSpeed(MOTOR_1, speed, true);
      setSpeed(MOTOR_2, speed, true);
    }

    // Movimiento atrás con velocidad
    void moveBackward(int speed) {
      setSpeed(MOTOR_1, speed, false);
      setSpeed(MOTOR_2, speed, false);
    }

    // Girar a la izquierda
    void turnLeft(int speed) {
      setSpeed(MOTOR_1, speed, false);
      setSpeed(MOTOR_2, speed, true);
    }

    // Girar a la derecha
    void turnRight(int speed) {
      setSpeed(MOTOR_1, speed, true);
      setSpeed(MOTOR_2, speed, false);
    }
};

#endif // MOTOR_LIBRARY_H
