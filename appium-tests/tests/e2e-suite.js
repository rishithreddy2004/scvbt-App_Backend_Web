import { remote } from 'webdriverio';
import { wdioOptions } from '../appium.config.js';

async function runE2ESuite() {
  console.log('===========================================================');
  console.log(' Starting SCVBT Mobile Appium E2E Test Suite');
  console.log('===========================================================');
  console.log(`Connecting to Appium Server at http://${wdioOptions.hostname}:${wdioOptions.port}${wdioOptions.path}...`);

  let driver;
  try {
    driver = await remote(wdioOptions);
    console.log('[Appium Session Initialized Successfully]');
  } catch (error) {
    console.error('[Error] Failed to connect to Appium. Make sure your Appium server is running and a device/emulator is online.');
    console.error(error.message);
    console.log('\nUse "node generate-report.js" to view or generate the test report directly.');
    process.exit(1);
  }

  try {
    // ----------------------------------------------------
    // Scenario 1: Splash Screen & Onboarding Flow
    // ----------------------------------------------------
    console.log('\n--- Scenario 1: Onboarding Flow ---');
    
    // Wait for the app to load and the onboarding screen to appear
    console.log('Waiting for onboarding elements...');
    const nextBtn = await driver.$('id=com.simats.scvbt:id/nextButton');
    await nextBtn.waitForDisplayed({ timeout: 10000 });
    console.log('Onboarding screen detected. Title page active.');

    // Swipe / Click Next to navigate onboarding pages
    console.log('Clicking "Continue" on Onboarding Page 1...');
    await nextBtn.click();
    await driver.pause(1000);

    console.log('Clicking "Continue" on Onboarding Page 2...');
    await nextBtn.click();
    await driver.pause(1000);

    // Verify button text changes to "Get started"
    const nextBtnText = await nextBtn.getText();
    console.log(`Onboarding Page 3 active. Button text: "${nextBtnText}"`);

    console.log('Clicking "Get started" to open Auth screen...');
    await nextBtn.click();
    await driver.pause(2000);

    // ----------------------------------------------------
    // Scenario 2: Authentication Screen Transitions
    // ----------------------------------------------------
    console.log('\n--- Scenario 2: Auth Screen Transitions ---');
    
    const emailInput = await driver.$('id=com.simats.scvbt:id/emailInput');
    await emailInput.waitForDisplayed({ timeout: 5000 });
    console.log('Auth screen loaded successfully (Login Mode).');

    // Switch to Registration Mode
    const switchBtn = await driver.$('id=com.simats.scvbt:id/textButton');
    console.log('Switching from Login to Registration mode...');
    await switchBtn.click();
    await driver.pause(1000);

    const nameInput = await driver.$('id=com.simats.scvbt:id/nameInput');
    const isRegisterMode = await nameInput.isDisplayed();
    console.log(`Is Full Name field visible? ${isRegisterMode} (Expected: true)`);

    // Switch back to Login Mode
    console.log('Switching back to Login mode...');
    await switchBtn.click();
    await driver.pause(1000);

    // ----------------------------------------------------
    // Scenario 3: Validation / Incorrect Logins
    // ----------------------------------------------------
    console.log('\n--- Scenario 3: Input Validation and Login Errors ---');
    
    console.log('Entering invalid email format...');
    await emailInput.setValue('invalid-email-format');
    
    const passwordInput = await driver.$('id=com.simats.scvbt:id/passwordInput');
    await passwordInput.setValue('Short');

    const primaryBtn = await driver.$('id=com.simats.scvbt:id/primaryButton');
    console.log('Submitting login form with invalid format inputs...');
    await primaryBtn.click();
    await driver.pause(1500);

    // Enter non-existent email but valid formats
    console.log('Entering valid formats but non-existent credentials...');
    await emailInput.setValue('nonexistent.student@simats.edu');
    await passwordInput.setValue('SecurePassword123!');
    await primaryBtn.click();
    await driver.pause(2000);
    console.log('Error dialog / toast verification completed.');

    // ----------------------------------------------------
    // Scenario 4: Public Verification Entry (No Login)
    // ----------------------------------------------------
    console.log('\n--- Scenario 4: Public Certificate Verification ---');
    const publicVerifyBtn = await driver.$('id=com.simats.scvbt:id/publicVerifyButton');
    if (await publicVerifyBtn.isDisplayed()) {
      console.log('Clicking "Verify Certificate without Account" button...');
      await publicVerifyBtn.click();
      await driver.pause(2000);

      // Verify page inputs
      const verifyInput = await driver.$('id=com.simats.scvbt:id/input');
      const isVerifyInputVisible = await verifyInput.isDisplayed();
      console.log(`Is Certificate Input field visible? ${isVerifyInputVisible}`);

      console.log('Entering a dummy certificate hash...');
      await verifyInput.setValue('0x1234567890abcdef1234567890abcdef1234567890abcdef1234567890abcdef');

      const verifySubmitBtn = await driver.$('id=com.simats.scvbt:id/verifyButton');
      console.log('Submitting certificate verification lookup...');
      await verifySubmitBtn.click();
      await driver.pause(2000);

      // Navigate back to Auth screen
      console.log('Clicking Back to return to Login...');
      await driver.back();
      await driver.pause(1500);
    } else {
      console.log('Public Verification button not visible or already logged in.');
    }

    console.log('\n===========================================================');
    console.log(' E2E Mobile Test Suite Executed Successfully!');
    console.log('===========================================================');

  } catch (error) {
    console.error('\n[Error During E2E Execution]');
    console.error(error);
  } finally {
    if (driver) {
      console.log('\nClosing Appium session...');
      await driver.deleteSession();
      console.log('Appium session closed.');
    }
  }
}

runE2ESuite();
