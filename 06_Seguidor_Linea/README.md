# Robot Seguidor de Línea

## 📍 Descripción

Robot autónomo que sigue una línea negra sobre fondo blanco:
- Control PID para seguimiento suave
- 3x sensores IR de línea
- Velocidad adaptativa según curvatura
- Capaz de giros de 90°

## 🔧 Sensores de Línea

### Conexión de 3 Sensores IR
```
Sensor Izquierdo   ─── A0
Sensor Centro      ─── A1
Sensor Derecho     ─── A2
GND ─── GND
VCC ─── 5V
```

### Calibración
```
0-200   : Blanco (no ve línea)
200-400 : Gris (frontera)
400+    : Negro (ve línea)
```

## 🎛️ Control PID

Se utiliza control PID para seguimiento suave:

```cpp
P (Proporcional):  0.5
I (Integral):      0.1
D (Derivativo):    0.3
```

## 📝 Código Base

```cpp
#include "../01_Motor_Control/motor_library.h"

MotorController motors;

const int SENSOR_LEFT = A0;
const int SENSOR_CENTER = A1;
const int SENSOR_RIGHT = A2;
const int LINE_THRESHOLD = 300;

float Kp = 0.5, Ki = 0.1, Kd = 0.3;
int lastError = 0;
int integral = 0;

void setup() {
  motors.begin();
}

void loop() {
  int leftVal = analogRead(SENSOR_LEFT) > LINE_THRESHOLD;
  int centerVal = analogRead(SENSOR_CENTER) > LINE_THRESHOLD;
  int rightVal = analogRead(SENSOR_RIGHT) > LINE_THRESHOLD;
  
  int error = (rightVal - leftVal);
  integral += error;
  int derivative = error - lastError;
  lastError = error;
  
  int correction = Kp * error + Ki * integral + Kd * derivative;
  
  int speedLeft = 180 + correction;
  int speedRight = 180 - correction;
  
  motors.setSpeed(0, speedLeft, true);
  motors.setSpeed(1, speedRight, true);
}
```

## 🧪 Calibración

1. **Ajustar Kp**: Aumentar si es lento, disminuir si es inestable
2. **Ajustar Ki**: Para correcciones de largo plazo
3. **Ajustar Kd**: Para estabilidad

## 📊 Tipos de Pista

- **Pista Simple**: Línea recta negra
- **Pista con Curvas**: Radio mínimo 30cm
- **Pista con Intersecciones**: Seguir línea principal
- **Pista con Dead-Ends**: Retroceder y continuar

---

**Última actualización**: Junio 2026
