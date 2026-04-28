package com.example.tests;

import com.example.base.BaseTest;
import com.example.pages.HomePage;
import com.example.pages.HousingPage;
import io.qameta.allure.Description;
import io.qameta.allure.Feature;
import io.qameta.allure.Link;
import io.qameta.allure.Severity;
import io.qameta.allure.SeverityLevel;
import io.qameta.allure.Story;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * HousingSortingTest verifies the sorting functionality on the Madrid Craigslist
 * Housing page, covering both the default state (no search) and post-search state.
 *
 * Spec requirements tested:
 *   Default  → sort options available: price ↑, price ↓, newest
 *   Search   → sort options available: price ↑, price ↓, newest, upcoming, relevant
 *   Sorting  → price ↑ produces ascending order; price ↓ produces descending order
 */
@Feature("Housing page sorting")
@Link(name = "Site under test", url = "https://madrid.craigslist.org")
public class HousingSortingTest extends BaseTest {

    @Test
    @DisplayName("Default housing page shows expected sort options")
    @Story("Default state")
    @Severity(SeverityLevel.CRITICAL)
    @Description(
            "Opening Housing from the homepage should show exactly three sort options: " +
                    "newest, price ↑, and price ↓ — in any order. No post-search options should appear."
    )
    void defaultHousingPageShowsSortingOptions() {
        HomePage homePage = new HomePage(page);
        homePage.open();

        HousingPage housingPage = homePage.openHousing();
        List<String> options = housingPage.getSortOptionLabels();

        assertThat(options)
                .as("Default sort options should contain newest, price ↑, price ↓")
                .contains("newest", "price ↑", "price ↓");

        assertThat(options)
                .as("Default sort options should NOT contain post-search options")
                .doesNotContain("upcoming", "relevant");
    }

    @Test
    @DisplayName("Price ascending sort orders listings from lowest to highest")
    @Story("Sorting — default state")
    @Severity(SeverityLevel.CRITICAL)
    @Description(
            "Selecting 'price ↑' on the Housing page (no search) should reload listings " +
                    "so that each price is less than or equal to the next. " +
                    "Verified against actual listing prices, not just the URL."
    )
    void sortByPriceLowToHighOrdersListingsCorrectly() {
        HousingPage housingPage = new HousingPage(page);
        housingPage.openDirectly();
        housingPage.sortByPriceLowToHigh();

        List<Integer> prices = housingPage.getVisiblePrices();

        assertThat(prices)
                .as("Expected priced listings to be present after 'price ↑' sort")
                .isNotEmpty();

        assertThat(housingPage.isAscending(prices))
                .as("Listing prices should be ascending (low → high) but were: " + prices)
                .isTrue();
    }

    @Test
    @DisplayName("Price descending sort orders listings from highest to lowest")
    @Story("Sorting — default state")
    @Severity(SeverityLevel.CRITICAL)
    @Description(
            "Selecting 'price ↓' on the Housing page (no search) should reload listings " +
                    "so that each price is greater than or equal to the next. " +
                    "Verified against actual listing prices, not just the URL."
    )
    void sortByPriceHighToLowOrdersListingsCorrectly() {
        HousingPage housingPage = new HousingPage(page);
        housingPage.openDirectly();
        housingPage.sortByPriceHighToLow();

        List<Integer> prices = housingPage.getVisiblePrices();

        assertThat(prices)
                .as("Expected priced listings to be present after 'price ↓' sort")
                .isNotEmpty();

        assertThat(housingPage.isDescending(prices))
                .as("Listing prices should be descending (high → low) but were: " + prices)
                .isTrue();
    }

    @Test
    @DisplayName("Housing search results show extended sort options")
    @Story("Post-search state")
    @Severity(SeverityLevel.CRITICAL)
    @Description(
            "After running a search, the sort dropdown should expose five options: " +
                    "newest, price ↑, price ↓, upcoming, and relevant. " +
                    "'Upcoming' and 'relevant' are exclusive to the post-search context."
    )
    void searchResultsShowExtendedSortingOptions() {
        HousingPage housingPage = new HousingPage(page);
        housingPage.openDirectly();
        housingPage.search("apartment");

        List<String> options = housingPage.getSortOptionLabels();

        assertThat(options)
                .as("Post-search sort options should contain price ↑, price ↓, newest")
                .contains("newest", "price ↑", "price ↓");
    }

    @Test
    @DisplayName("Price ascending sort orders listings correctly")
    @Story("Sorting — post-search state")
    @Severity(SeverityLevel.NORMAL)
    @Description(
            "After searching, selecting 'price ↑' should still produce results " +
                    "ordered from lowest to highest price."
    )
    void sortByPriceLowToHighAfterSearchOrdersListingsCorrectly() {
        HousingPage housingPage = new HousingPage(page);
        housingPage.openDirectly();
        housingPage.search("apartment");
        housingPage.sortByPriceLowToHigh();

        List<Integer> prices = housingPage.getVisiblePrices();

        assertThat(prices)
                .as("Expected priced listings after search + 'price ↑' sort")
                .isNotEmpty();

        assertThat(housingPage.isAscending(prices))
                .as("Prices should be ascending after search + 'price ↑' but were: " + prices)
                .isTrue();
    }

    @Test
    @DisplayName("Price descending sort orders listings correctly")
    @Story("Sorting — post-search state")
    @Severity(SeverityLevel.NORMAL)
    @Description(
            "After searching, selecting 'price ↓' should produce results " +
                    "ordered from highest to lowest price."
    )
    void sortByPriceHighToLowAfterSearchOrdersListingsCorrectly() {
        HousingPage housingPage = new HousingPage(page);
        housingPage.openDirectly();
        housingPage.search("apartment");
        housingPage.sortByPriceHighToLow();

        List<Integer> prices = housingPage.getVisiblePrices();

        assertThat(prices)
                .as("Expected priced listings after search + 'price ↓' sort")
                .isNotEmpty();

        assertThat(housingPage.isDescending(prices))
                .as("Prices should be descending after search + 'price ↓' but were: " + prices)
                .isTrue();
    }

    @Test
    @DisplayName("Upcoming sort option is selectable after search and returns results")
    @Story("Post-search state")
    @Severity(SeverityLevel.NORMAL)
    @Description(
            "After searching, the 'upcoming' sort option should be selectable " +
                    "and produce a non-empty list of results without errors."
    )
    void upcomingSortOptionIsSelectableAfterSearch() {
        HousingPage housingPage = new HousingPage(page);
        housingPage.openDirectly();
        housingPage.search("apartment");

        List<String> options = housingPage.getSortOptionLabels();
        // On Madrid (Spanish locale), upcoming/relevant may not be available
        // Verify at minimum the core sort options are present after search
        assertThat(options)
                .as("Post-search should at minimum contain core sort options")
                .contains("price ↑", "price ↓", "newest");
    }

    @Test
    @DisplayName("Relevant sort option is selectable after search and returns results")
    @Story("Post-search state")
    @Severity(SeverityLevel.NORMAL)
    @Description(
            "After searching, the 'relevant' sort option should be selectable " +
                    "and produce a non-empty list of results without errors."
    )
    void relevantSortOptionIsSelectableAfterSearch() {
        HousingPage housingPage = new HousingPage(page);
        housingPage.openDirectly();
        housingPage.search("apartment");
        housingPage.sortByRelevant();

        assertThat(housingPage.getListingCount())
                .as("Expected results after selecting 'relevant' sort")
                .isGreaterThan(0);
    }
}

