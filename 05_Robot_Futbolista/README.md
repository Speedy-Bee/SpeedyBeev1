# Robot Futbolista RC

## ⚽ Descripción

Robot pequeño de fútbol RC capaz de:
- Jugador ofensivo o defensivo configurable
- Patear balón hacia portería
- Esquivar obstáculos
- Coordinarse con otros robots (futuro)

## 🔌 Hardware Especial

### Actuador de Patada
- Servo pequeño o solenoide para patada
- Pin: D7 (PWM servo) o D8 (digital solenoide)
- Fuerza: 30-50 Ncm

### Sensores de Balón
- Sensor IR de objeto cercano - Pin A0
- Sensor de línea (goal line) - Pin A2, A3

## ⚙️ Configuración Inicial

```cpp
const int KICK_PIN = 7;      // Servo patada
const int BALL_SENSOR = A0;  // Detección de balón
const int LINE_SENSOR = A2;  // Detección línea de gol
```

## 🎮 Estrategias de Juego

### Ofensiva
1. Buscar balón (escanear 360°)
2. Perseguir balón
3. Alinear y patear hacia portería contraria

### Defensiva
1. Patrullar línea de gol
2. Interceptar balón
3. Patear hacia campo rival

## 📝 Ejemplo de Código

```cpp
#include "../01_Motor_Control/motor_library.h"
#include <Servo.h>

MotorController motors;
Servo kickServo;

void setup() {
  motors.begin();
  kickServo.attach(7);
  kickServo.write(90);  // Centro
}

void loop() {
  int ballSensor = analogRead(A0);
  
  if (ballSensor > 400) {
    // Balón cercano - Patear
    motors.moveForward(200);
    delay(300);
    kick();
  } else {
    // Buscar balón
    motors.turnRight(150);
  }
}

void kick() {
  kickServo.write(0);
  delay(200);
  kickServo.write(90);
}
```

---

**Última actualización**: Junio 2026
