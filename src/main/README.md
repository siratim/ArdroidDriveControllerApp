# Android Bluetooth Car Controller

A comprehensive Android application for controlling Arduino-based vehicles via Bluetooth connection. Features multiple control modes including D-Pad, Joystick, Gyroscope, Gesture, and Voice control.

## 🚗 Features

### 🎮 Multiple Control Modes
- **Button/D-Pad Mode**: Traditional directional buttons with customizable layout
- **Joystick Mode**: Virtual analog joystick with adjustable sensitivity
- **Gyroscope Mode**: Tilt-to-steer control using device accelerometer
- **Swipe/Gesture Mode**: Touch gestures for intuitive control
- **Voice Control Mode**: Speech recognition for hands-free operation

### 📡 Bluetooth Connectivity
- Auto-discovery of Bluetooth devices (HC-05/HC-06 modules)
- Auto-reconnect to last connected device
- Real-time connection status monitoring
- Paired device management

### ⚙️ Customization Options
- **Command Mapping**: Customize which characters are sent for each action
- **Button Visibility**: Show/hide buttons as needed
- **Sensitivity Controls**: Adjust joystick and gyroscope sensitivity
- **Theme Support**: Light, Dark, and Auto themes
- **Button Sizing**: Adjustable button sizes for accessibility

### 🔧 Advanced Features
- Continuous command sending with configurable intervals
- Haptic feedback and sound effects
- Settings export/import capability
- Multi-language support ready
- Comprehensive error handling and user feedback

## 🔌 Hardware Compatibility

### Supported Bluetooth Modules
- **HC-05** (Master/Slave)
- **HC-06** (Slave only)
- **ESP32** with Bluetooth Classic
- Any SPP (Serial Port Profile) compatible module

### Default Command Protocol
```
'F' = Forward
'B' = Backward
'L' = Left
'R' = Right
'S' = Stop
'H' = Horn
'G' = Light (customizable to 'L' if preferred)
```

## 📱 Requirements

### Android Device
- **Minimum SDK**: Android 5.0 (API 21)
- **Target SDK**: Android 14 (API 34)
- **Required Permissions**:
    - Bluetooth (BLUETOOTH_CONNECT, BLUETOOTH_SCAN)
    - Location (for device discovery)
    - Microphone (for voice control)
    - Vibration (for haptic feedback)

### Optional Hardware Features
- Accelerometer/Gyroscope (for tilt control)
- Microphone (for voice control)
- Vibration motor (for haptic feedback)

## 🛠️ Installation & Setup

### 1. Clone the Repository
```bash
git clone https://github.com/yourusername/bluetooth-car-controller.git
cd bluetooth-car-controller
```

### 2. Open in Android Studio
1. Open Android Studio
2. Select "Open an Existing Project"
3. Navigate to the cloned directory
4. Wait for Gradle sync to complete

### 3. Build and Install
```bash
./gradlew assembleDebug
./gradlew installDebug
```

Or use Android Studio's build and run buttons.

### 4. Arduino Setup
Upload the following basic code to your Arduino with HC-05/HC-06:

```cpp
char command;
int motorPin1 = 2;  // Motor driver pins
int motorPin2 = 3;
int motorPin3 = 4;
int motorPin4 = 5;
int hornPin = 8;
int lightPin = 9;

void setup() {
  Serial.begin(9600);  // HC-05 default baud rate
  pinMode(motorPin1, OUTPUT);
  pinMode(motorPin2, OUTPUT);
  pinMode(motorPin3, OUTPUT);
  pinMode(motorPin4, OUTPUT);
  pinMode(hornPin, OUTPUT);
  pinMode(lightPin, OUTPUT);
}

void loop() {
  if (Serial.available() > 0) {
    command = Serial.read();
    
    switch(command) {
      case 'F':  // Forward
        digitalWrite(motorPin1, HIGH);
        digitalWrite(motorPin2, LOW);
        digitalWrite(motorPin3, HIGH);
        digitalWrite(motorPin4, LOW);
        break;
        
      case 'B':  // Backward
        digitalWrite(motorPin1, LOW);
        digitalWrite(motorPin2, HIGH);
        digitalWrite(motorPin3, LOW);
        digitalWrite(motorPin4, HIGH);
        break;
        
      case 'L':  // Left
        digitalWrite(motorPin1, LOW);
        digitalWrite(motorPin2, HIGH);
        digitalWrite(motorPin3, HIGH);
        digitalWrite(motorPin4, LOW);
        break;
        
      case 'R':  // Right
        digitalWrite(motorPin1, HIGH);
        digitalWrite(motorPin2, LOW);
        digitalWrite(motorPin3, LOW);
        digitalWrite(motorPin4, HIGH);
        break;
        
      case 'S':  // Stop
        digitalWrite(motorPin1, LOW);
        digitalWrite(motorPin2, LOW);
        digitalWrite(motorPin3, LOW);
        digitalWrite(motorPin4, LOW);
        break;
        
      case 'H':  // Horn
        digitalWrite(hornPin, HIGH);
        delay(200);
        digitalWrite(hornPin, LOW);
        break;
        
      case 'G':  // Light (or use 'L' if preferred)
        digitalWrite(lightPin, !digitalRead(lightPin));
        break;
    }
  }
}
```

## 🎯 Usage Guide

### First Time Setup
1. **Enable Bluetooth** on your Android device
2. **Pair your HC-05/HC-06** module (usually PIN: 1234 or 0000)
3. **Open the app** and go to Bluetooth connection screen
4. **Select your device** from the paired devices list
5. **Choose your preferred control mode**

### Control Modes

#### 📱 D-Pad Mode
- Forward/Backward buttons on the right side
- Left/Right buttons on the left side
- Central Stop button
- Horn and Light buttons at bottom

#### 🕹️ Joystick Mode
- Virtual joystick in center
- Drag to control direction
- Adjustable sensitivity slider
- Action buttons at bottom

#### 📱 Gyroscope Mode
- **Hybrid Control**: Forward/Backward buttons + Tilt steering
- Tilt device left/right to steer
- Calibrate button for zero position
- Adjustable tilt sensitivity

#### 👆 Gesture Mode
- **Swipe Up**: Forward
- **Swipe Down**: Backward
- **Swipe Left**: Turn Left
- **Swipe Right**: Turn Right
- **Tap**: Stop
- **Long Press**: Horn

#### 🎤 Voice Control Mode
- Tap "Start Listening"
- Say commands like:
    - "forward", "go forward", "ahead"
    - "backward", "back", "reverse"
    - "left", "turn left"
    - "right", "turn right"
    - "stop", "halt", "brake"
    - "horn", "honk"
    - "light", "lights"

## ⚙️ Configuration

### Settings Menu
Access via the settings icon in the toolbar:

#### General Settings
- **Default Control Mode**: Set which mode opens by default
- **Continuous Stop**: Send 'S' command continuously when idle
- **Vibration Feedback**: Enable/disable haptic feedback
- **Sound Feedback**: Enable/disable audio feedback

#### Control Settings
- **Joystick Sensitivity**: 1-100% (default: 50%)
- **Gyroscope Sensitivity**: 1-100% (default: 50%)
- **Button Size**: 25-200% (default: 100%)

#### Command Mapping
Customize which characters are sent for each action:
- Forward: F (default)
- Backward: B (default)
- Left: L (default)
- Right: R (default)
- Stop: S (default)
- Horn: H (default)
- Light: G (default)

#### Button Visibility
Show/hide individual buttons:
- Forward, Backward, Left, Right
- Stop, Horn, Light buttons
- Useful for simplified interfaces

#### Appearance
- **Theme**: Light, Dark, or Auto (system)
- **Button Colors**: Customizable color schemes

## 🔧 Advanced Features

### Auto-Reconnection
- App automatically reconnects to the last connected device
- Configurable reconnection attempts and intervals
- Connection status indicators

### Custom Commands
- Add custom buttons with user-defined commands
- Assign custom icons and colors
- Drag-and-drop button reordering

### Settings Backup
- Export settings to file
- Import settings from backup
- Reset to factory defaults

### Accessibility
- Large button mode
- High contrast themes
- Voice feedback options
- Single-touch operation modes

## 🐛 Troubleshooting

### Connection Issues
- **Can't find device**: Ensure HC-05/HC-06 is in pairing mode
- **Connection fails**: Check if device is already connected elsewhere
- **Frequent disconnections**: Reduce distance, check power supply

### Control Issues
- **No response**: Verify Arduino code matches command protocol
- **Delayed response**: Check baud rate (9600 default)
- **Wrong movements**: Verify motor wiring and command mapping

### Permission Issues
- **Can't scan devices**: Enable location permission
- **Voice control fails**: Enable microphone permission
- **No vibration**: Enable vibration permission in settings

### Performance Issues
- **App crashes**: Check Android version compatibility
- **Slow response**: Reduce command sending frequency
- **High battery usage**: Disable unnecessary features like continuous stop

## 🤝 Contributing

### Development Setup
1. Fork the repository
2. Create a feature branch
3. Make your changes
4. Add tests if applicable
5. Submit a pull request

### Code Style
- Follow Kotlin coding conventions
- Use meaningful variable names
- Add comments for complex logic
- Follow MVVM architecture pattern

### Testing
```bash
# Run unit tests
./gradlew test

# Run instrumented tests
./gradlew connectedAndroidTest

# Generate test coverage report
./gradlew jacocoTestReport
```

## 📄 License

This project is licensed under the MIT License - see the [LICENSE](LICENSE) file for details.

## 🙏 Acknowledgments

- Android Bluetooth documentation and examples
- Material Design guidelines
- Open source Bluetooth communication libraries
- Arduino community for hardware integration examples

## 📞 Support

### Issues and Bugs
- Create an issue on GitHub with:
    - Device model and Android version
    - Steps to reproduce the problem
    - Expected vs actual behavior
    - Relevant logs if available

### Feature Requests
- Use GitHub Issues with "enhancement" label
- Describe the use case and expected functionality
- Include mockups or examples if helpful

### Community
- Join our Discord server: [Link]
- Follow updates on Twitter: [@BluetoothCarController]
- Check the Wiki for additional documentation

## 🚀 Roadmap

### Version 2.0 (Planned)
- [ ] Bluetooth Low Energy (BLE) support
- [ ] Multiple device connections
- [ ] Custom gesture creation
- [ ] Advanced voice commands with AI
- [ ] Remote camera streaming
- [ ] GPS integration and waypoint navigation

### Version 1.1 (In Progress)
- [ ] Widget support for quick control
- [ ] Tasker integration
- [ ] Custom color themes
- [ ] Advanced button layouts
- [ ] Performance optimizations

---

**Made with ❤️ for the Arduino and Android communities**