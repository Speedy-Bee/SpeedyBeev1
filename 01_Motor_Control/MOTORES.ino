// SpeedyBeev1 - Motor Control Basic Example
// Control de 2 motores DC con PWM
// Pines: M1(5,6), M2(10,11)

const int M1_A = 5;   // Motor 1 - Dirección A
const int M1_B = 6;   // Motor 1 - Dirección B
const int M2_A = 10;  // Motor 2 - Dirección A
const int M2_B = 11;  // Motor 2 - Dirección B

void setup() {
  // Configurar pines como salidas
  pinMode(M1_A, OUTPUT);
  pinMode(M1_B, OUTPUT);
  pinMode(M2_A, OUTPUT);
  pinMode(M2_B, OUTPUT);
  
  Serial.begin(115200);
  Serial.println("Motor Control Initialized");
}

void loop() {
  // Motor 1 - Adelante durante 3 segundos
  Serial.println("Motor 1: Adelante");
  analogWrite(M1_A, 180);  // 180/255 = 71% PWM
  analogWrite(M1_B, 0);
  delay(3000);

  // Motor 1 - Parado durante 1 segundo
  Serial.println("Motor 1: Parado");
  analogWrite(M1_A, 0);
  analogWrite(M1_B, 0);
  delay(1000);

  // Motor 2 - Adelante durante 3 segundos
  Serial.println("Motor 2: Adelante");
  analogWrite(M2_A, 180);
  analogWrite(M2_B, 0);
  delay(3000);

  // Motor 2 - Parado durante 1 segundo
  Serial.println("Motor 2: Parado");
  analogWrite(M2_A, 0);
  analogWrite(M2_B, 0);
  delay(1000);
}
