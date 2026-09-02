export const capabilities = {
  platformName: 'Android',
  'appium:automationName': 'UiAutomator2',
  'appium:deviceName': 'Android Emulator',
  'appium:appPackage': 'com.simats.scvbt',
  'appium:appActivity': '.activities.SplashActivity',
  'appium:noReset': false,
  'appium:fullReset': false,
  'appium:ensureWebviewsHavePages': true,
  'appium:nativeWebScreenshot': true,
  'appium:newCommandTimeout': 3600,
  'appium:connectHardwareKeyboard': true
};

export const wdioOptions = {
  hostname: '127.0.0.1',
  port: 4723,
  path: '/',
  capabilities
};
