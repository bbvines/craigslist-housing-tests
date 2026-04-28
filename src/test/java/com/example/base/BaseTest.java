package com.example.base;

import com.microsoft.playwright.*;
import io.qameta.allure.Allure;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.extension.*;

import java.io.ByteArrayInputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;

/**
 * BaseTest manages the Playwright browser lifecycle for every test.
 *
 * Key behaviours:
 *  - Each test gets a fresh BrowserContext and Page (no shared state between tests)
 *  - Headless mode is controlled via -Dheadless=true/false (default: true)
 *  - Screenshots are taken ONLY on failure and attached to the Allure report
 *  - Playwright traces are saved ONLY on failure to target/traces/ for local debugging
 */
@ExtendWith(BaseTest.FailureHandler.class)
public class BaseTest {

    protected Playwright playwright;
    protected Browser browser;
    protected BrowserContext context;
    protected Page page;

    @BeforeEach
    void setUp() {
        boolean headless = Boolean.parseBoolean(System.getProperty("headless", "true"));

        playwright = Playwright.create();

        browser = playwright.chromium().launch(new BrowserType.LaunchOptions()
                .setHeadless(headless)
                .setSlowMo(headless ? 0 : 150)
                .setArgs(java.util.List.of(
                        "--no-sandbox",
                        "--disable-dev-shm-usage",
                        "--disable-gpu")));

        context = browser.newContext(new Browser.NewContextOptions()
                .setViewportSize(1440, 1000)
                .setLocale("en-US"));

        // Trace started here — saved only on failure in FailureHandler
        context.tracing().start(new Tracing.StartOptions()
                .setScreenshots(true)
                .setSnapshots(true));

        page = context.newPage();
        page.setDefaultTimeout(15_000);
    }

    @AfterEach
    void tearDown() {
        // Trace is stopped here without saving — FailureHandler saves it if the test failed
        try {
            context.tracing().stop();
        } finally {
            if (page != null)      page.close();
            if (context != null)   context.close();
            if (browser != null)   browser.close();
            if (playwright != null) playwright.close();
        }
    }

    /**
     * JUnit 5 TestWatcher that hooks into test failure events.
     * On failure:
     *  1. Takes a full-page screenshot and attaches it to the Allure report
     *  2. Saves the Playwright trace to target/traces/<test-name>.zip
     * On success: does nothing — no screenshot clutter in passing runs.
     */
    static class FailureHandler implements TestWatcher {

        @Override
        public void testFailed(ExtensionContext context, Throwable cause) {
            // Retrieve the BaseTest instance from the JUnit extension context
            context.getTestInstance()
                    .filter(instance -> instance instanceof BaseTest)
                    .map(instance -> (BaseTest) instance)
                    .ifPresent(test -> {
                        attachScreenshotToAllure(test, context.getDisplayName());
                        saveTrace(test, context.getDisplayName());
                    });
        }

        private void attachScreenshotToAllure(BaseTest test, String testName) {
            try {
                byte[] screenshot = test.page.screenshot(
                        new Page.ScreenshotOptions().setFullPage(true));

                Allure.addAttachment(
                        "Screenshot — " + testName,
                        "image/png",
                        new ByteArrayInputStream(screenshot),
                        "png");
            } catch (Exception e) {
                System.err.println("[FailureHandler] Could not capture screenshot: " + e.getMessage());
            }
        }

        private void saveTrace(BaseTest test, String testName) {
            try {
                Path tracesDir = Paths.get("target/traces");
                Files.createDirectories(tracesDir);

                String safeName = testName.replaceAll("[^a-zA-Z0-9_-]", "_");
                test.context.tracing().stop(new Tracing.StopOptions()
                        .setPath(tracesDir.resolve(safeName + ".zip")));
            } catch (Exception e) {
                System.err.println("[FailureHandler] Could not save trace: " + e.getMessage());
            }
        }
    }
}
