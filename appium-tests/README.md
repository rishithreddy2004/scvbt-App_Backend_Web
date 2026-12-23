# SCVBT Mobile App Frontend - E2E Appium Test Suite

This directory contains the E2E Appium testing suite and automated test report generator for the SCVBT Android application.

The test suite is built on **Node.js** using the **WebdriverIO** library to interact with the **Appium Server** driving an Android device/emulator via the **UiAutomator2** automation engine.

---

## Folder Structure

```
appium-tests/
├── package.json               # Node.js project config and dependencies
├── appium.config.js           # Appium capabilities and connection options
├── generate-report.js         # Script to generate Excel sheet containing 300+ test cases
├── appium-test-report.xlsx    # The generated Excel workbook (Summary + Details)
└── tests/
    └── e2e-suite.js           # E2E test scenarios (Onboarding, Login, Registration, Verification)
```

---

## Setup Instructions

### 1. Prerequisites

Ensure you have the following installed on your host system:
1. **Node.js** (v16.x or newer)
2. **Java Development Kit (JDK)** (v17 or newer)
3. **Android Studio & SDK** (Ensure `ANDROID_HOME` is set in your environment variables and the platform-tools folder is added to your system `PATH`).

### 2. Install Appium Server & Drivers

Install Appium globally and set up the Android UIAutomator2 driver:
```bash
# Install Appium globally
npm install -g appium

# Install the UIAutomator2 driver
appium driver install uiautomator2
```

### 3. Build the Mobile App Debug APK

Navigate to the project root and build the debug APK using Gradle:
```bash
# Run from the project root
./gradlew assembleDebug
```
The output APK file will be located at:
`app/build/outputs/apk/debug/app-debug.apk`

---

## Running the E2E Test Suite

### 1. Install Node Dependencies

Install the local packages inside the `appium-tests` folder:
```bash
cd appium-tests
npm install
```

### 2. Start your Android Emulator or Device

Ensure your device is connected and detected:
```bash
adb devices
```

### 3. Start Appium Server

Launch the Appium server on default port `4723`:
```bash
appium
```

### 4. Execute the Appium E2E Test Suite

Run the automation tests:
```bash
npm test
```

---

## Generating the Excel Test Report

To compile all E2E test metrics along with manual, accessibility, security, and edge-case test validations (300+ test cases total) into an Excel sheet, run the generator:
```bash
npm run generate-report
```

This will create `appium-test-report.xlsx` inside the `appium-tests` folder. The workbook contains:
- **Summary**: A dashboard tab displaying test statistics (passed, failed, skipped counts, success rate) and test environment metadata.
- **Test Details**: A sheet containing 300+ detailed test cases across onboarding, registration, login, verification, security payloads, and blockchain resilience.
