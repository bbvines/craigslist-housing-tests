package com.example.pages;

import com.microsoft.playwright.Page;
import com.microsoft.playwright.options.LoadState;

/**
 * HomePage represents the Madrid Craigslist landing page.
 *
 * Used as the entry point when testing navigation flows that start
 * from the homepage (e.g. verifying that the Housing link is reachable).
 * Tests that go directly to Housing use HousingPage.openDirectly() instead.
 */
public class HomePage {

    private static final String BASE_URL = "https://madrid.craigslist.org/";
    private final Page page;

    public HomePage(Page page) {
        this.page = page;
    }

    /**
     * Navigate to the Craigslist Madrid homepage.
     */
    public void open() {
        page.navigate(BASE_URL);
        page.waitForLoadState(LoadState.DOMCONTENTLOADED);
    }

    /**
     * Click the Housing (vivienda/apartamentos) link on the homepage
     * and return a HousingPage object for further interaction.
     */
    public HousingPage openHousing() {
        page.locator("a[href*='/search/apa']").first().click();
        page.waitForLoadState(LoadState.DOMCONTENTLOADED);
        return new HousingPage(page);
    }
}
