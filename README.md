# SpeedyBeev1 - Placa de Control para Robots Autónomos

![SpeedyBeev1](https://img.shields.io/badge/SpeedyBeev1-v1.0-brightgreen)

🌐 **Sitio web:** https://speedy-bee.github.io/SpeedyBeev1/

**SpeedyBeev1** es una placa de control versátil diseñada para proyectos de robótica compacta, incluyendo:
- 🤖 Robots minisumo autónomos
- 🎮 Robots minisumo RC (control remoto)
- ⚽ Robots futbolistas RC
- 📍 Robots seguidores de línea
- 📱 Control desde el celular con la app SpeedyBee (BLE) o con mando de PS4

## 📋 Características Principales

- **Microcontrolador**: Compatible con Arduino
- **Motores**: 2 motores DC con control PWM (pines 5,6 y 10,11)
- **Entradas Digitales**: 2 pulsadores (pines 12,13)
- **Comunicación**: UART a 115200 baud
- **Alimentación**: 11.1V - 1000 mAh máximo
- **Conexiones**: SDA/SCL para I2C, RX/TX para serial

## 🎯 Pines de Uso

### Motores
| Motor | Pin A | Pin B | Tipo     |
|-------|-------|-------|----------|
| M1    | 5     | 6     | PWM      |
| M2    | 10    | 11    | PWM      |

### Entradas
| Pulsador | Pin | Configuración |
|----------|-----|---------------|
| K1       | 13  | INPUT + Pulldown externo |
| K2       | 12  | INPUT + Pulldown externo |

### Comunicación
| Función | Pines |
|---------|-------|
| I2C     | SDA/SCL |
| Serial  | RX/TX (115200 baud) |

## 📁 Estructura del Repositorio

```
SpeedyBeev1/
├── README.md
├── HARDWARE.md
├── 01_Motor_Control/
│   ├── MOTORES.ino
│   └── motor_library.h
├── 02_Button_Input/
│   ├── PULSADORES.ino
│   └── button_handler.h
├── 03_Minisumo_Autonomo/
│   ├── minisumo_autonomo.ino
│   ├── sensor_config.h
│   └── strategy.h
├── 04_Minisumo_RC/
│   ├── minisumo_rc.ino
│   ├── serial_protocol.h
│   └── README.md
├── 05_Robot_Futbolista/
│   ├── futbolista_rc.ino
│   ├── ball_tracking.h
│   └── README.md
├── 06_Seguidor_Linea/
│   ├── seguidor_linea.ino
│   ├── line_sensors.h
│   └── README.md
├── 07_Librerías/
│   ├── SpeedyBeev1.h
│   └── examples/
└── 08_App_Control_BLE/
    ├── SpeedyBee.apk
    ├── firmware/
    ├── app/
    └── README.md
```

## 🚀 Inicio Rápido

### 1. Motor Control Básico
```cpp
#include "01_Motor_Control/motor_library.h"

MotorController motor;

void setup() {
  motor.begin();
}

void loop() {
  motor.setSpeed(M1, 180);  // 0-255
  motor.setSpeed(M2, 180);
  delay(3000);
  motor.stop();
}
```

### 2. Lectura de Pulsadores
```cpp
#include "02_Button_Input/button_handler.h"

ButtonHandler buttons;

void setup() {
  buttons.begin();
}

void loop() {
  if (buttons.isPressed(K1)) {
    Serial.println("K1 PRESIONADO");
  }
}
```

## 📚 Documentación Completa

- [Guía de Hardware](./HARDWARE.md)
- [Motor Control](./01_Motor_Control/README.md)
- [Minisumo Autónomo](./03_Minisumo_Autonomo/README.md)
- [Control RC](./04_Minisumo_RC/README.md)
- [Robot Futbolista](./05_Robot_Futbolista/README.md)
- [Seguidor de Línea](./06_Seguidor_Linea/README.md)
- [App de control BLE + mando PS4](./08_App_Control_BLE/README.md)

## 🔌 Requisitos de Hardware

- Placa SpeedyBeev1
- Arduino IDE
- 2x Motores DC 3V-5V
- 2x Pulsadores (opcional)
- Sensores según aplicación (IR, línea, etc.)
- Batería 11.1V (3S LiPo recomendado)

## ⚡ Versiones de Firmware

- **v1.0**: Control básico de motores y pulsadores
- **v1.1**: (En desarrollo) Librerías de sensores
- **v2.0**: (En desarrollo) Soporte Bluetooth/WiFi
  - ✅ App Android SpeedyBee por BLE para ESP32-C3 ([08_App_Control_BLE](./08_App_Control_BLE/README.md))

## 📝 Licencia

MIT License - Libre para usar en proyectos educativos y comerciales.

## 🤝 Contribuciones

Las contribuciones son bienvenidas. Por favor:
1. Fork el proyecto
2. Crea una rama para tu feature
3. Commit tus cambios
4. Push a la rama
5. Abre un Pull Request

## 📧 Contacto

**SpeedyBee Robotics** - Robots Autónomos Compactos

---

**Última actualización**: Diciembre 2026
