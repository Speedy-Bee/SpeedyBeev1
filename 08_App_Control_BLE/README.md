# 📱 App SpeedyBee – Control por Bluetooth BLE

App Android propia para manejar el robot desde el celular, sin depender de RemoteXY.
Funciona con la placa **SpeedyBee con ESP32-C3 Super Mini** y también acepta un
**mando de PS4** conectado al celular.

<p align="center"><img src="docs/icono.png" width="140" alt="Icono SpeedyBee"></p>

## 📦 Contenido

```
08_App_Control_BLE/
├── SpeedyBee.apk                     ← app lista para instalar (v1.6)
├── firmware/
│   └── SpeedBee_App_Firmware/
│       └── SpeedBee_App_Firmware.ino ← código para el robot (ESP32-C3)
├── app/                              ← código fuente de la app
│   ├── AndroidManifest.xml
│   ├── src/com/speedbee/control/
│   │   ├── MainActivity.java
│   │   └── ControlButton.java
│   ├── res/values/styles.xml
│   ├── make_icon.py / logo_src.png   ← genera iconos y logo
│   └── build.sh                      ← compila el APK sin Android Studio
└── docs/icono.png
```

## 🚀 Inicio rápido

### 1. Cargar el firmware al robot
1. Instalar **Arduino IDE** y en *Gestor de placas* agregar **esp32 by Espressif**.
2. Abrir `firmware/SpeedBee_App_Firmware/SpeedBee_App_Firmware.ino`.
3. En *Herramientas*: placa **ESP32C3 Dev Module**, *USB CDC On Boot*: **Enabled**.
4. Conectar por USB-C y presionar **Subir**.
   Si no conecta: mantener **BOOT**, tocar **RESET**, soltar BOOT y subir de nuevo.

No necesita librerías extra. El robot aparece por Bluetooth como **SpeedBee**.

### 2. Instalar la app
1. Pasar `SpeedyBee.apk` al celular y abrirlo.
2. Permitir **"instalar apps de origen desconocido"**. Si aparece Play Protect,
   tocar **Instalar de todos modos**.
3. Requiere Android 5.0 o superior con Bluetooth BLE.

### 3. Conectar y manejar
1. Abrir SpeedyBee y tocar **Conectar** (aceptar el permiso de *Dispositivos cercanos*;
   en Android 11 o anterior, activar también la Ubicación).
2. Elegir el robot en la lista (los SpeedyBee aparecen primero con 🐝).
3. Manejar con los botones:

| Botón | Acción |
|-------|--------|
| ▲ / ▼ (izquierda) | Avanzar / retroceder |
| ◀ / ▶ (derecha) | Girar |
| ▲ + ▶ a la vez | Avanzar en curva (multitouch) |
| Barra superior | Velocidad máxima 20 %–100 % |

Al soltar los botones el robot frena en seco.

## 🎮 Mando de PS4

El ESP32-C3 solo tiene **BLE** y el mando de PS4 usa **Bluetooth clásico**, por eso
el mando se conecta **al celular** y la app reenvía los comandos al robot.

1. Con el mando apagado, mantener **PS + Share** hasta que la luz parpadee rápido.
2. En el celular: *Ajustes → Bluetooth → Vincular* → **Wireless Controller**.
3. Abrir SpeedyBee y conectar el robot. Arriba aparece **🎮 Mando**.

| Mando | Acción |
|-------|--------|
| R2 | Acelerar (analógico) |
| L2 | Reversa (analógico) |
| Palanca izquierda | Dirección (sin gatillos también avanza/retrocede) |
| Cruceta | Movimiento a velocidad fija |
| Círculo ○ | STOP (freno mientras se mantiene) |
| L1 / R1 | Velocidad máxima −10 % / +10 % |
| Options | Conectar / desconectar |

## 🔌 Pines (ESP32-C3 Super Mini)

| Función | Pin A | Pin B |
|---------|-------|-------|
| Motor 1 (izquierdo) | 7 | 10 |
| Motor 2 (derecho)   | 2 | 8 |
| LED                 | 20 | – |

LED: apagado = sin conexión · fijo = conectado y quieto · parpadea = en movimiento.

## ⚙️ Ajustes del firmware

| Constante | Para qué sirve |
|-----------|----------------|
| `INVERTIR_M1` / `INVERTIR_M2` | `true` si un motor gira al revés |
| `INTERCAMBIAR_MOTORES` | `true` si izquierda y derecha están cruzados |
| `PWM_MINIMO` (90) | Subir a 110–130 si el motor tarda en arrancar o zumba |
| `TIEMPO_ACELERACION_MS` (60) | `0` = respuesta instantánea |
| `FRENO_ACTIVO` (true) | `false` para que ruede libre al soltar |

**Seguridad:** si se corta el Bluetooth, se sale de la app o no llegan órdenes
durante 500 ms, el robot se detiene solo.

## 📡 Protocolo BLE

Servicio tipo UART `6E400001-B5A3-F393-E0A9-E50E24DCCA9E`, la app escribe en la
característica `6E400002-…` paquetes de 5 bytes:

| Byte | Contenido |
|------|-----------|
| 0 | `0x53` ('S') cabecera |
| 1 | X (giro) `int8` −100…100 |
| 2 | Y (avance) `int8` −100…100 |
| 3 | Velocidad máx. 0…100 · bit 7 (`0x80`) = STOP |
| 4 | Checksum = b0 ^ b1 ^ b2 ^ b3 |

La app envía cada cambio al instante y repite el estado cada 200 ms como
señal de vida.

## 🛠️ Compilar la app

`app/build.sh` compila el APK en Linux sin Android Studio. Necesita Java (JDK 17+),
Python 3 con Pillow y, en la carpeta `$ANDROID_TOOLS` (por defecto `~/tools`):

- `aaptjs3-2.0.2/` (aapt2, paquete npm `aaptjs3`)
- `aosp/android-34/android.jar`
- `d2j/*/lib/dx-30.0.2.jar` (dex-tools de dex2jar 2.4)
- `uber-apk-signer.jar` (1.3.0)

```bash
cd app
ANDROID_TOOLS=~/tools ./build.sh   # genera app/SpeedBee.apk
```

También se puede importar `app/` en Android Studio como proyecto nuevo
(paquete `com.speedbee.control`, minSdk 21, targetSdk 34).
