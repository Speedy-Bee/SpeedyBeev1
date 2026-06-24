// SpeedyBeev1 - Button Input Basic Example
// Lectura de 2 pulsadores digitales
// Pines: K1(13), K2(12) con Pulldown externo

const int K1 = 13;  // Pulsador 1
const int K2 = 12;  // Pulsador 2

void setup() {
  // Configurar pines como entradas
  pinMode(K1, INPUT);  // Pulldown externo
  pinMode(K2, INPUT);  // Pulldown externo

  Serial.begin(115200);
  Serial.println("Button Input Initialized");
}

void loop() {
  // Leer pulsador K1
  if (digitalRead(K1) == HIGH) {
    Serial.println("K1 PRESIONADO");
  }

  // Leer pulsador K2
  if (digitalRead(K2) == HIGH) {
    Serial.println("K2 PRESIONADO");
  }

  delay(100);  // Debounce
}
