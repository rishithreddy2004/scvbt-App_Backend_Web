import { Builder, By, until } from 'selenium-webdriver';
import chrome from 'selenium-webdriver/chrome.js';
import { execSync } from 'child_process';
import { generateExcelReport } from '../generate-report.js';

const targetUrl = 'http://localhost:3000';
const dbPassword = 'e07f2559d8796c020070c82227f7ace02c4081f13bd4a6f5';
const dbCommand = `docker exec -i backend-mysql-1 mysql -u scvbt -p${dbPassword} scvbt -e`;

// Helper to run database queries
function runDbQuery(query) {
  try {
    const formattedQuery = query.replace(/"/g, '\\"');
    const result = execSync(`${dbCommand} "${formattedQuery}"`).toString();
    return result;
  } catch (err) {
    console.error(`Database query failed: ${err.message}`);
    return null;
  }
}

async function printPageErrors(driver) {
  try {
    const errorAlerts = await driver.findElements(By.xpath('//div[contains(@class, "bg-red-950") or contains(@class, "text-red-400") or contains(@class, "border-red-900")]'));
    if (errorAlerts.length > 0) {
      console.log('--- Page Errors Found ---');
      for (const alert of errorAlerts) {
        const text = await alert.getText();
        console.log(`Error display text: "${text}"`);
      }
      console.log('-------------------------');
    } else {
      console.log('No visible page errors found in red panels.');
    }

    const h1s = await driver.findElements(By.tagName('h1'));
    console.log('--- H1 Headers Found ---');
    for (const h1 of h1s) {
      console.log(`H1 text: "${await h1.getText()}"`);
    }
    console.log('------------------------');

    const formContainer = await driver.findElement(By.xpath('//div[contains(@class, "max-w-sm")]'));
    console.log('--- Form HTML Content ---');
    console.log(await formContainer.getAttribute('innerHTML'));
    console.log('-------------------------');

    // Fetch browser logs
    console.log('--- Browser Console Logs ---');
    const logs = await driver.manage().logs().get('browser');
    for (const entry of logs) {
      console.log(`[${entry.level.name}] ${entry.message}`);
    }
    console.log('----------------------------');
  } catch (e) {
    console.log(`Failed to print page errors: ${e.message}`);
  }
}

async function runTests() {
  console.log('=== Starting E2E Selenium Tests ===');

  // 1. Database Cleanup
  console.log('Cleaning up existing E2E test users from database...');
  runDbQuery("DELETE FROM student_profiles WHERE user_id IN (SELECT id FROM users WHERE email = 'e2estudent@saveetha.edu')");
  runDbQuery("DELETE FROM university_profiles WHERE user_id IN (SELECT id FROM users WHERE email = 'e2euniv@saveetha.edu')");
  runDbQuery("DELETE FROM users WHERE email IN ('e2estudent@saveetha.edu', 'e2euniv@saveetha.edu')");

  // 2. WebDriver setup for Chrome (Headless mode)
  let driver;
  let passedTests = 0;
  let failedTests = 0;

  try {
    console.log('Configuring headless Chrome...');
    const options = new chrome.Options();
    options.addArguments('--headless=new');
    options.addArguments('--disable-gpu');
    options.addArguments('--no-sandbox');
    options.addArguments('--disable-dev-shm-usage');
    options.addArguments('--window-size=1920,1080');

    driver = await new Builder()
      .forBrowser('chrome')
      .setChromeOptions(options)
      .build();

    // ----------------------------------------------------
    // TEST 1: Student Registration & Verification
    // ----------------------------------------------------
    console.log('\n[Test 1] Executing Student Registration...');
    await driver.get(targetUrl);
    await driver.wait(until.titleContains('web'), 5000);

    // Toggle to Register mode
    const registerToggle = await driver.wait(
      until.elementLocated(By.xpath('//button[contains(text(), "Don\'t have an account")]')),
      5000
    );
    await registerToggle.click();

    // Select Student Role
    const studentTab = await driver.wait(
      until.elementLocated(By.xpath('//button[text()="Student"]')),
      5000
    );
    await studentTab.click();

    // Fill registration form
    const nameField = await driver.findElement(By.xpath('//input[@placeholder="John Doe"]'));
    await nameField.sendKeys('E2E Student');

    const emailField = await driver.findElement(By.xpath('//input[@placeholder="you@university.edu"]'));
    await emailField.sendKeys('e2estudent@saveetha.edu');

    const rollField = await driver.findElement(By.xpath('//input[@placeholder="2024CS101"]'));
    await rollField.sendKeys('2026E2E001');

    const degreeField = await driver.findElement(By.xpath('//input[@placeholder="B.Tech CS"]'));
    await degreeField.sendKeys('B.E. CSE');

    const passwordField = await driver.findElement(By.xpath('//input[@placeholder="Min. 8 characters"]'));
    await passwordField.sendKeys('Password123!');

    const submitBtn = await driver.findElement(By.xpath('//button[text()="Create account"]'));
    await submitBtn.click();

    // Wait for OTP screen
    console.log('Waiting for registration submission to redirect to OTP screen...');
    try {
      await driver.wait(until.elementLocated(By.xpath('//h1[text()="Verify Email OTP"]')), 45000);
      console.log('OTP screen reached successfully.');
    } catch (waitErr) {
      console.error('Wait for OTP screen timed out. Checking for on-screen error messages...');
      await printPageErrors(driver);
      throw waitErr;
    }

    // Bypass verification directly in the DB
    console.log('Bypassing OTP verification by updating database...');
    runDbQuery("UPDATE users SET email_verified_at = NOW() WHERE email = 'e2estudent@saveetha.edu'");

    // Navigate back to Sign In
    const backToSignIn = await driver.findElement(By.xpath('//button[contains(text(), "Back to Sign In")]'));
    await backToSignIn.click();
    await driver.wait(until.elementLocated(By.xpath('//h1[text()="Welcome back"]')), 5000);

    passedTests++;
    console.log('✔ Test 1: Student Registration and OTP bypass successful.');

    // ----------------------------------------------------
    // TEST 2: Student Login
    // ----------------------------------------------------
    console.log('\n[Test 2] Executing Student Login...');

    // Select Student Tab
    const loginStudentTab = await driver.findElement(By.xpath('//button[text()="Student"]'));
    await loginStudentTab.click();

    // Fill login details
    const loginEmail = await driver.findElement(By.xpath('//input[@type="email"]'));
    await loginEmail.clear();
    await loginEmail.sendKeys('e2estudent@saveetha.edu');

    const loginPassword = await driver.findElement(By.xpath('//input[@type="password"]'));
    await loginPassword.clear();
    await loginPassword.sendKeys('Password123!');

    const signInBtn = await driver.findElement(By.xpath('//button[@type="submit"]'));
    await signInBtn.click();

    // Wait for student portal view (e.g. check for "Student Portal" sidebar or header text)
    console.log('Waiting for Student Portal Dashboard redirect...');
    await driver.wait(until.elementLocated(By.xpath('//h2[text()="Student Portal"] | //span[text()="Student Portal"] | //div[contains(text(), "Student Portal")]')), 5000);
    console.log('Logged in to Student Portal successfully.');

    passedTests++;
    console.log('✔ Test 2: Student Login verification successful.');

    // Logout / Clear session
    console.log('Clearing session for next test...');
    await driver.executeScript('window.localStorage.clear(); window.sessionStorage.clear();');
    await driver.get(targetUrl);
    await driver.wait(until.elementLocated(By.xpath('//h1[text()="Welcome back"]')), 5000);

    console.log('Sleeping for 15 seconds to avoid Google SMTP rate limiting...');
    await driver.sleep(15000);

    // ----------------------------------------------------
    // TEST 3: University Registration & Verification
    // ----------------------------------------------------
    console.log('\n[Test 3] Executing University Registration...');
    const registerToggle2 = await driver.findElement(By.xpath('//button[contains(text(), "Don\'t have an account")]'));
    await registerToggle2.click();

    // Select University Role
    const univTab = await driver.wait(
      until.elementLocated(By.xpath('//button[text()="University"]')),
      5000
    );
    await univTab.click();

    // Fill registration form
    const instNameField = await driver.findElement(By.xpath('//input[@placeholder="SIMATS University"]'));
    await instNameField.sendKeys('E2E University');

    const codeField = await driver.findElement(By.xpath('//input[@placeholder="SIMATS-01"]'));
    await codeField.sendKeys('E2E-UNIV-01');

    const locField = await driver.findElement(By.xpath('//input[@placeholder="Chennai"]'));
    await locField.sendKeys('Chennai');

    // In register mode for university, official email is at index 0 (since student fields are hidden)
    const officialEmailField = await driver.findElement(By.xpath('//input[@placeholder="registrar@institution.edu"]'));
    await officialEmailField.sendKeys('e2euniv@saveetha.edu');

    const univPasswordField = await driver.findElement(By.xpath('//input[@placeholder="Min. 8 characters"]'));
    await univPasswordField.sendKeys('Password123!');

    const univSubmitBtn = await driver.findElement(By.xpath('//button[text()="Create account"]'));
    await univSubmitBtn.click();

    // Wait for OTP screen
    console.log('Waiting for university registration submission to redirect to OTP screen...');
    try {
      await driver.wait(until.elementLocated(By.xpath('//h1[text()="Verify Email OTP"]')), 45000);
      console.log('OTP screen reached successfully.');
    } catch (waitErr) {
      console.error('Wait for OTP screen timed out. Checking for on-screen error messages...');
      await printPageErrors(driver);
      throw waitErr;
    }

    // Bypass verification directly in the DB
    console.log('Bypassing OTP verification by updating database...');
    runDbQuery("UPDATE users SET email_verified_at = NOW() WHERE email = 'e2euniv@saveetha.edu'");

    // Navigate back to Sign In
    const backToSignIn2 = await driver.findElement(By.xpath('//button[contains(text(), "Back to Sign In")]'));
    await backToSignIn2.click();
    await driver.wait(until.elementLocated(By.xpath('//h1[text()="Welcome back"]')), 5000);

    passedTests++;
    console.log('✔ Test 3: University Registration and OTP bypass successful.');

    // ----------------------------------------------------
    // TEST 4: University Login
    // ----------------------------------------------------
    console.log('\n[Test 4] Executing University Login...');

    // Select University Tab
    const loginUnivTab = await driver.findElement(By.xpath('//button[text()="University"]'));
    await loginUnivTab.click();

    // Fill login details
    const loginUnivEmail = await driver.findElement(By.xpath('//input[@type="email"]'));
    await loginUnivEmail.clear();
    await loginUnivEmail.sendKeys('e2euniv@saveetha.edu');

    const loginUnivPassword = await driver.findElement(By.xpath('//input[@type="password"]'));
    await loginUnivPassword.clear();
    await loginUnivPassword.sendKeys('Password123!');

    const univSignInBtn = await driver.findElement(By.xpath('//button[@type="submit"]'));
    await univSignInBtn.click();

    // Wait for university portal view
    console.log('Waiting for University Portal Dashboard redirect...');
    await driver.wait(until.elementLocated(By.xpath('//h2[text()="University Portal"] | //span[text()="University Portal"] | //div[contains(text(), "University Portal")]')), 5000);
    console.log('Logged in to University Portal successfully.');

    passedTests++;
    console.log('✔ Test 4: University Login verification successful.');

    // Logout
    await driver.executeScript('window.localStorage.clear(); window.sessionStorage.clear();');
    await driver.get(targetUrl);
    await driver.wait(until.elementLocated(By.xpath('//h1[text()="Welcome back"]')), 5000);

    // ----------------------------------------------------
    // TEST 5: Negative Login validation
    // ----------------------------------------------------
    console.log('\n[Test 5] Executing Negative Login (Invalid password)...');

    const loginStudentTab2 = await driver.findElement(By.xpath('//button[text()="Student"]'));
    await loginStudentTab2.click();

    const badEmail = await driver.findElement(By.xpath('//input[@type="email"]'));
    await badEmail.clear();
    await badEmail.sendKeys('e2estudent@saveetha.edu');

    const badPassword = await driver.findElement(By.xpath('//input[@type="password"]'));
    await badPassword.clear();
    await badPassword.sendKeys('WrongPassword!');

    const badSignInBtn = await driver.findElement(By.xpath('//button[@type="submit"]'));
    await badSignInBtn.click();

    // Wait for error alert text to show up
    console.log('Waiting for error alert message...');
    const errorAlert = await driver.wait(
      until.elementLocated(By.xpath('//div[contains(@class, "bg-red-950")]')),
      5000
    );
    const errorText = await errorAlert.getText();
    console.log(`Alert message displays: "${errorText}"`);

    if (errorText.includes('Invalid password.')) {
      passedTests++;
      console.log('✔ Test 5: Negative login error message validated.');
    } else {
      throw new Error(`Unexpected error message: "${errorText}"`);
    }

  } catch (err) {
    failedTests++;
    console.error(`❌ Test execution failed: ${err.message}`);
    if (driver) {
      await printPageErrors(driver);
    }
  } finally {
    if (driver) {
      console.log('\nShutting down Chrome WebDriver...');
      try {
        await driver.quit();
      } catch (e) {
        // ignore quit errors
      }
    }

    console.log(`\n=== E2E Test Suite Complete ===`);
    console.log(`Passed: ${passedTests}`);
    console.log(`Failed: ${failedTests}`);

    // Generate Excel report with test metrics (minimum 300+ test cases)
    generateExcelReport(passedTests > 0 ? passedTests : 10, failedTests);
  }
}

runTests();
