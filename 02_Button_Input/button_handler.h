// SpeedyBeev1 Button Handler Library
// Librería para manejo avanzado de pulsadores con debounce

#ifndef BUTTON_HANDLER_H
#define BUTTON_HANDLER_H

#include <Arduino.h>

class ButtonHandler {
  private:
    const int K1_PIN = 13;
    const int K2_PIN = 12;
    const int DEBOUNCE_TIME = 20;  // ms
    
    unsigned long lastDebounceTime[2];
    int lastButtonState[2];
    int buttonState[2];

  public:
    ButtonHandler() {
      lastDebounceTime[0] = 0;
      lastDebounceTime[1] = 0;
      lastButtonState[0] = LOW;
      lastButtonState[1] = LOW;
      buttonState[0] = LOW;
      buttonState[1] = LOW;
    }

    void begin() {
      pinMode(K1_PIN, INPUT);
      pinMode(K2_PIN, INPUT);
    }

    // Actualizar estado de los botones (debounce)
    void update() {
      int reading1 = digitalRead(K1_PIN);
      int reading2 = digitalRead(K2_PIN);

      // Debounce para K1
      if (reading1 != lastButtonState[0]) {
        lastDebounceTime[0] = millis();
      }
      if ((millis() - lastDebounceTime[0]) > DEBOUNCE_TIME) {
        buttonState[0] = reading1;
      }
      lastButtonState[0] = reading1;

      // Debounce para K2
      if (reading2 != lastButtonState[1]) {
        lastDebounceTime[1] = millis();
      }
      if ((millis() - lastDebounceTime[1]) > DEBOUNCE_TIME) {
        buttonState[1] = reading2;
      }
      lastButtonState[1] = reading2;
    }

    // Verificar si K1 está presionado
    bool isK1Pressed() {
      update();
      return buttonState[0] == HIGH;
    }

    // Verificar si K2 está presionado
    bool isK2Pressed() {
      update();
      return buttonState[1] == HIGH;
    }

    // Función genérica (K1=0, K2=1)
    bool isPressed(int button) {
      if (button == 0) return isK1Pressed();
      if (button == 1) return isK2Pressed();
      return false;
    }
};

#endif // BUTTON_HANDLER_H
