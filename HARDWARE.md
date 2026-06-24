# Documentación Técnica - SpeedyBeev1

## 📐 Especificaciones de la Placa

### Microcontrolador
- **Plataforma**: Compatible con Arduino
- **Arquitectura**: ATmega compatible
- **Frecuencia**: 16 MHz
- **Memoria**: 32KB Flash, 2KB SRAM

### Sistema de Potencia
- **Entrada**: 11.1V (3S LiPo) - 1000 mAh máximo
- **Regulación**: 5V para lógica, alimentación directa para motores
- **Protección**: Fusible de protección

### Salidas (PWM - Control de Motores)
```
Motor 1 (M1 - Izquierdo):
  └─ Pin 5  : Dirección A (M1_A)
  └─ Pin 6  : Dirección B (M1_B)
  └─ Control: 180 = Adelante, 0 = Parado

Motor 2 (M2 - Derecho):
  └─ Pin 10 : Dirección A (M2_A)
  └─ Pin 11 : Dirección B (M2_B)
  └─ Control: 180 = Adelante, 0 = Parado
```

### Entradas Digitales
```
K1 (Pulsador 1) - Pin 13:
  └─ Función: START/PAUSA típicamente
  └─ Configuración: INPUT con Pulldown externo
  └─ Lógica: HIGH = Presionado

K2 (Pulsador 2) - Pin 12:
  └─ Función: SELECT/MODO típicamente  
  └─ Configuración: INPUT con Pulldown externo
  └─ Lógica: HIGH = Presionado
```

### Comunicación
```
UART Serial:
  └─ Velocidad: 115200 baud
  └─ Pines: RX/TX
  └─ Protocolo: ASCII/Hex personalizable

I2C:
  └─ Pines: SDA/SCL
  └─ Velocidad: 100kHz - 400kHz
  └─ Uso: Sensores opcionales (brújula, IMU, etc.)
```

## 🔄 Tabla de Ciclos PWM

| Valor PWM | % Duty Cycle | Velocidad |
|-----------|--------------|----------|
| 0         | 0%           | Parado   |
| 85        | 33%          | Lenta    |
| 170       | 67%          | Media    |
| 255       | 100%         | Máxima   |
| 180       | 71%          | Estándar |

## 🌡️ Consideraciones Térmicas

- **Rango Operativo**: 0°C - 50°C
- **Corriente Máxima por Motor**: 2A
- **Corriente Máxima Total**: 3.5A
- **Disipación**: Usar disipadores si se requiere PWM > 90% continuo

## 🔧 Configuración Inicial en Arduino IDE

1. **Placa**: Arduino Pro Mini (3.3V, 16MHz)
2. **Programador**: USBtinyISP o FTDI
3. **Puerto**: COM (según tu sistema)
4. **Velocidad**: 115200 baud para debug

## 📊 Diagrama de Pines

```
               +-----+
               | MCU |
      GND ─────┤  1  ├─────── VCC (5V)
      RST ─────┤  2  ├─────── GND
      D0/RX ───┤  3  ├─────── A7
      D1/TX ───┤  4  ├─────── A6
      D2 ──────┤  5  ├─────── A5 (SCL)
      D3 ──────┤  6  ├─────── A4 (SDA)
      D4 ──────┤  7  ├─────── A3
      D5 (M1A)─┤  8  ├─────── A2
      D6 (M1B)─┤  9  ├─────── A1
      D7 ──────┤ 10  ├─────── A0
      D8 ──────┤ 11  ├─────── REF
      D9 ──────┤ 12  ├─────── GND
      D10(M2A)─┤ 13  ├─────── VCC
      D11(M2B)─┤ 14  ├─────── 
      D12(K2)──┤ 15  ├─────── AREF
      D13(K1)──┤ 16  ├─────── 
               +-----+
```

## 🔌 Conexiones Recomendadas

### Motores DC
```
Motor 1 (Izquierdo):
  A+ ─── Pin 5 (PWM M1_A)
  B+ ─── Pin 6 (PWM M1_B)
  GND ── GND

Motor 2 (Derecho):
  A+ ─── Pin 10 (PWM M2_A)
  B+ ─── Pin 11 (PWM M2_B)
  GND ── GND
```

### Sensores de Línea (3x IR)
```
Sensor Izquierdo  ─── A0
Sensor Centro     ─── A1
Sensor Derecho    ─── A2
GND ─── GND
VCC ─── 5V
```

### Sensor de Distancia (HC-SR04 opcional)
```
TRIG ─── A3
ECHO ─── A4
GND  ─── GND
VCC  ─── 5V
```

## ⚠️ Precauciones de Seguridad

1. **Nunca** conectar motores sin protección
2. **Siempre** usar fusible de 3.5A
3. **Verificar** polaridad de alimentación
4. **Usar** conector JST XT60 para batería
5. **Desconectar** batería después de usar
6. **Revisar** cortocircuitos antes de energizar

## 🧪 Test de Funcionamiento

```cpp
void setup() {
  Serial.begin(115200);
  pinMode(5, OUTPUT);   // M1_A
  pinMode(6, OUTPUT);   // M1_B
  pinMode(10, OUTPUT);  // M2_A
  pinMode(11, OUTPUT);  // M2_B
  pinMode(12, INPUT);   // K2
  pinMode(13, INPUT);   // K1
}

void loop() {
  // Test Motor 1
  analogWrite(5, 180);
  analogWrite(6, 0);
  delay(2000);
  
  // Test Motor 2
  analogWrite(10, 180);
  analogWrite(11, 0);
  delay(2000);
  
  // Test Buttons
  Serial.print("K1: ");
  Serial.println(digitalRead(13));
  Serial.print("K2: ");
  Serial.println(digitalRead(12));
  
  delay(500);
}
```

---

**Versión**: 1.0 | **Última actualización**: Junio 2026
