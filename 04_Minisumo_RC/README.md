# Robot Minisumo RC (Control Remoto)

## 🎮 Descripción

Robot minisumo controlado por serial/Bluetooth que permite:
- Control en tiempo real vía protocolo serial
- Conectar con Bluetooth HC-05 opcional
- Modo teleoperation completo
- Feedback de sensores en tiempo real

## 🔌 Protocolo de Comunicación

### Comandos UART (115200 baud)

```
F    - Adelante (Forward)
B    - Atrás (Backward)
L    - Girar Izquierda (Left)
R    - Girar Derecha (Right)
S    - Parar (Stop)
H    - Home (motor center)
T    - Test motores

Ejemplo: Enviar 'F' para ir adelante
```

### Velocidad Variable
```
+ (plus)  - Aumentar velocidad
- (minus) - Disminuir velocidad

Rango: 0-255 (representado como 1-9)
```

### Lectura de Sensores
```
?    - Solicitar estado de sensores
Respuesta: "IR_L:xxx IR_R:xxx EDGE_L:xxx EDGE_R:xxx"
```

## 📡 Opcional: Bluetooth HC-05

### Conexión
```
VCC   ─── 5V
GND   ─── GND
TX    ─── RX (Pin 0)
RX    ─── TX (Pin 1)
```

### Configuración
1. Conectar HC-05 a los pines serie
2. Emparejar: PIN 1234 (por defecto)
3. Usar App Android o iOS para control

## 💻 Cliente PC Recomendado

Puedes usar Python para controlar:

```python
import serial

port = serial.Serial('COM3', 115200)

# Enviar comando
port.write(b'F')  # Adelante
port.write(b'R')  # Girar derecha
port.write(b'S')  # Parar

# Leer respuesta
response = port.readline().decode()
print(response)
```

## 📝 Código Base

Ver archivo `minisumo_rc.ino`

---

**Última actualización**: Junio 2026
