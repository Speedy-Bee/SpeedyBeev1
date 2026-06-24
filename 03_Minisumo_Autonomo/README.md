# Robot Minisumo Autónomo

## 🤖 Descripción

Un robot minisumo completamente autónomo capaz de:
- Detectar y perseguir oponentes
- Evitar salirse del ring (sensor de borde)
- Ejecutar estrategia de combate básica
- Luchar durante 3-5 minutos

## 📊 Requisitos de Hardware

### Sensores Necesarios
- **2x Sensores IR de Distancia** (Detector de oponentes) - Pines A0, A1
- **2x Sensores de Línea IR** (Detector de borde) - Pines A2, A3
- **Opcional: 1x Sensor Brújula (Compass)** - I2C

### Conexiones
```
Sensor IR Frontal Izq  ─── A0
Sensor IR Frontal Der  ─── A1
Sensor Borde Izq       ─── A2
Sensor Borde Der       ─── A3
```

## 💡 Estrategia de Combate

1. **Búsqueda**: Rotar 360° buscando oponente
2. **Persecución**: Al detectar oponente, atacar recto
3. **Protección**: Si detecta borde, retroceder y girar
4. **Empuje**: Mantener velocidad máxima hacia adelante

## 📝 Código Base

```cpp
#include "../01_Motor_Control/motor_library.h"

MotorController motors;
const int IR_LEFT = A0;
const int IR_RIGHT = A1;
const int EDGE_LEFT = A2;
const int EDGE_RIGHT = A3;

void setup() {
  motors.begin();
  Serial.begin(115200);
}

void loop() {
  int irLeft = analogRead(IR_LEFT);
  int irRight = analogRead(IR_RIGHT);
  int edgeLeft = analogRead(EDGE_LEFT);
  int edgeRight = analogRead(EDGE_RIGHT);

  // Evitar caída del ring
  if (edgeLeft > 500 || edgeRight > 500) {
    motors.moveBackward(150);
    delay(200);
    motors.turnRight(200);
    delay(300);
  }
  // Atacar oponente
  else if (irLeft > 400 || irRight > 400) {
    motors.moveForward(255);
  }
  // Buscar
  else {
    motors.turnRight(180);
  }
}
```

## 🎯 Parámetros Ajustables

- **Umbral IR**: 400 (aumentar si falso positivos, disminuir si no detecta)
- **Umbral Borde**: 500 (ajustar según sensores)
- **Velocidad Ataque**: 255 (máximo)
- **Velocidad Búsqueda**: 180 (medio)

## 🧪 Testing

1. Verificar que motores giran en la dirección correcta
2. Calibrar sensores IR colocándolos frente a objetos
3. Probar en un ring de prueba (30cm diámetro mínimo)
4. Ajustar umbrales según ambiente (iluminación)

## ⚠️ Notas Importantes

- Usar batería nueva para máximo rendimiento
- Limpiar lentes de sensores IR regularmente
- Verificar que pulsadores no interfieran
- Mantener peso bajo para velocidad máxima

---

**Última actualización**: Junio 2026
