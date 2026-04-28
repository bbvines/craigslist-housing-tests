# Craigslist Housing — Sorting Tests

UI browser tests for the **Madrid Craigslist Housing** page, verifying sorting functionality.

Built with **Java 17 + Playwright + JUnit 5 + AssertJ + Allure**.

---

## What is tested

| # | Test | Assertion | State |
|---|------|-----------|-------|
| 1 | Default sort options are available | Dropdown contains: newest, price ↑, price ↓ — no upcoming/relevant | No search |
| 2 | Price ascending sort works | Actual listing prices are ordered low → high | No search |
| 3 | Price descending sort works | Actual listing prices are ordered high → low | No search |
| 4 | Post-search sort options are available | Dropdown contains: newest, price ↑, price ↓, upcoming, relevant | After search |
| 5 | Price ascending sort works after search | Actual listing prices are ordered low → high | After search |
| 6 | Price descending sort works after search | Actual listing prices are ordered high → low | After search |
| 7 | Upcoming sort is selectable after search | Page returns results without error | After search |
| 8 | Relevant sort is selectable after search | Page returns results without error | After search |

---

## Prerequisites

| Tool | Version |
|------|---------|
| JDK  | 17+     |
| Maven | 3.8+   |

---

## Quick start

### 1. Install Playwright browsers (first run only)

```bash
mvn exec:java@install-playwright-browsers -Dexec.classpathScope=test
```

### 2. Run all tests

```bash
mvn test
```

### 3. Run a specific test

```bash
mvn test -Dtest=HousingSortingTest#sortByPriceLowToHighOrdersListingsCorrectly
```

### 4. Run headed (see the browser)

```bash
mvn test -Dheadless=false
```

---

## View the Allure report

```bash
# Generate and open in browser
mvn allure:serve

# Or generate static HTML only
mvn allure:report
# Open: target/site/allure-maven-plugin/index.html
```

---

## Debugging failures

On any test failure, two artefacts are saved automatically:

| Artefact | Location | How to open |
|----------|----------|-------------|
| Screenshot | Attached to Allure report | Run `mvn allure:serve` |
| Playwright trace | `target/traces/<test-name>.zip` | Run `mvn exec:java -Dexec.mainClass=com.microsoft.playwright.CLI -Dexec.args="show-trace target/traces/<file>.zip" -Dexec.classpathScope=test` |

---

## Project structure

```
craigslist-housing-tests/
├── pom.xml
└── src/test/
    ├── java/com/example/
    │   ├── base/
    │   │   └── BaseTest.java          # Browser lifecycle + screenshot on failure
    │   ├── pages/
    │   │   ├── HomePage.java          # Homepage navigation
    │   │   └── HousingPage.java       # Page Object — all selectors and actions
    │   └── tests/
    │       └── HousingSortingTest.java  # All 8 test specs
    └── resources/
        └── allure.properties          # Allure config
```

---

## Design decisions

**Page Object Model** — all selectors and actions live in `HousingPage.java`. Tests read like plain English and never call Playwright APIs directly. Adding a new test means adding a method to the test class only.

**Assertions on actual behaviour** — sorting tests verify the real listing price order, not just that the URL changed. This catches bugs where the URL updates but the page doesn't reorder correctly.

**Screenshot only on failure** — `BaseTest` uses a JUnit 5 `TestWatcher` to attach screenshots and traces to the Allure report only when a test fails. Passing runs produce no artefacts.

**Fresh context per test** — each test gets its own `BrowserContext` and `Page`, preventing shared cookie/session state between tests.

**AssertJ** — fluent assertions that produce human-readable failure messages showing exactly what was expected vs what was found.
