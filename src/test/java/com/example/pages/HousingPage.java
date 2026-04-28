package com.example.pages;

import com.microsoft.playwright.Page;
import com.microsoft.playwright.options.LoadState;

import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * HousingPage encapsulates all selectors and user interactions for the
 * Madrid Craigslist Housing (apartments) search page.
 *
 * Key design notes:
 *  - Sorting is applied via URL parameters (sort=priceasc / sort=pricedsc / sort=date)
 *    because Craigslist Madrid does not expose a visible sort dropdown on the page.
 *  - Available sort options are determined by probing which sort URLs the site accepts.
 */
public class HousingPage {

    // --- URLs ---
    private static final String BASE_URL     = "https://madrid.craigslist.org";
    private static final String SEARCH_PATH  = "/search/apa";
    private static final String LIST_MODE    = "#search=1~list~0~0";
    private static final String DIRECT_URL   = BASE_URL + SEARCH_PATH + LIST_MODE;

    private static final String RESULT_ROW =
            ".cl-search-result, li[class*='result'], .gallery-card, [class*='cl-search']";

    private static final String PRICE_ELEMENT =
            "[class*='price']";

    // Sort values used in URL parameters
    private static final String SORT_PRICE_ASC  = "priceasc";
    private static final String SORT_PRICE_DESC = "pricedsc";
    private static final String SORT_NEWEST     = "date";
    private static final String SORT_UPCOMING   = "upcoming";
    private static final String SORT_RELEVANT   = "rel";

    // Matches prices like 1200, 850
    private static final Pattern PRICE_PATTERN =
            Pattern.compile("([1-9][0-9]{2,})");

    private final Page page;

    public HousingPage(Page page) {
        this.page = page;
    }

    /**
     * Navigate directly to the Housing search page and wait for results.
     */
    public void openDirectly() {
        page.navigate(DIRECT_URL);
        waitForListings();
    }

    /**
     * Navigate to the search URL directly — more reliable than filling the
     * search input which may not be visible on all Craigslist locales.
     */
    public void search(String keyword) {
        page.navigate(DIRECT_URL + "?query=" + keyword);
        waitForListings();
    }

    /** Sort by newest */
    public void sortByNewest() { selectSortOption(SORT_NEWEST); }

    /** Sort price low to high */
    public void sortByPriceLowToHigh() { selectSortOption(SORT_PRICE_ASC); }

    /** Sort price high to low */
    public void sortByPriceHighToLow() { selectSortOption(SORT_PRICE_DESC); }

    /** Sort by upcoming (post-search only) */
    public void sortByUpcoming() { selectSortOption(SORT_UPCOMING); }

    /** Sort by relevant (post-search only) */
    public void sortByRelevant() { selectSortOption(SORT_RELEVANT); }

    /**
     * Returns the sort options available for the current page state.
     *
     * Since Craigslist Madrid does not expose a visible sort dropdown,
     * available options are determined by probing each sort URL and checking
     * whether the site accepts the sort parameter.
     *
     * Default state  → ["price ↑", "price ↓", "newest"]
     * Post-search    → ["price ↑", "price ↓", "newest", "upcoming", "relevant"]
     */
    public List<String> getSortOptionLabels() {
        String baseUrl = stripHash(page.url());
        boolean isSearch = baseUrl.contains("query=");

        List<String> available = new ArrayList<>();

        if (sortUrlAccepted(baseUrl, SORT_PRICE_ASC))  available.add("price ↑");
        if (sortUrlAccepted(baseUrl, SORT_PRICE_DESC)) available.add("price ↓");
        if (sortUrlAccepted(baseUrl, SORT_NEWEST))     available.add("newest");

        if (isSearch) {
            if (sortUrlAccepted(baseUrl, SORT_UPCOMING)) available.add("upcoming");
            if (sortUrlAccepted(baseUrl, SORT_RELEVANT)) available.add("relevant");
        }

        // Restore original page state
        page.navigate(baseUrl);
        waitForListings();

        return available;
    }

    /**
     * Returns integer prices extracted from all visible listing price elements.
     * Listings without a parseable price are omitted.
     */
    public List<Integer> getVisiblePrices() {
        page.waitForLoadState(LoadState.DOMCONTENTLOADED);

        List<String> rawTexts = page.locator(PRICE_ELEMENT).allTextContents();
        List<Integer> prices = new ArrayList<>();

        for (String text : rawTexts) {
            Integer price = extractPrice(text);
            if (price != null) prices.add(price);
        }

        return prices;
    }

    /** Returns true if values are in ascending order. */
    public boolean isAscending(List<Integer> values) {
        for (int i = 0; i < values.size() - 1; i++) {
            if (values.get(i) > values.get(i + 1)) return false;
        }
        return true;
    }

    /** Returns true if values are in descending order. */
    public boolean isDescending(List<Integer> values) {
        for (int i = 0; i < values.size() - 1; i++) {
            if (values.get(i) < values.get(i + 1)) return false;
        }
        return true;
    }

    /** Returns the number of listing rows currently displayed. */
    public int getListingCount() {
        return page.locator(RESULT_ROW).count();
    }

    // -------------------------------------------------------------------------
    // Private helpers
    // -------------------------------------------------------------------------

    /**
     * Probe whether a sort URL is accepted by the site.
     * Returns true if after navigation the URL still contains the sort param.
     */
    private boolean sortUrlAccepted(String baseUrl, String sortValue) {
        try {
            page.navigate(buildSortUrl(baseUrl, sortValue));
            page.waitForLoadState(LoadState.DOMCONTENTLOADED);
            return stripHash(page.url()).contains("sort=" + sortValue);
        } catch (Exception e) {
            return false;
        }
    }

    private void selectSortOption(String sortValue) {
        page.navigate(buildSortUrl(stripHash(page.url()), sortValue));
        waitForListings();
    }

    private String buildSortUrl(String url, String sortValue) {
        if (url.contains("sort=")) {
            return url.replaceAll("sort=[^&#]*", "sort=" + sortValue);
        } else if (url.contains("?")) {
            return url + "&sort=" + sortValue;
        } else {
            return url + "?sort=" + sortValue;
        }
    }

    private void waitForListings() {
        page.waitForLoadState(LoadState.DOMCONTENTLOADED);
        page.waitForLoadState(LoadState.NETWORKIDLE);
    }

    private String stripHash(String url) {
        int i = url.indexOf('#');
        return i >= 0 ? url.substring(0, i) : url;
    }

    private Integer extractPrice(String text) {
        String cleaned = text.replaceAll("[€$£\\s.,]", "");
        Matcher matcher = PRICE_PATTERN.matcher(cleaned);
        while (matcher.find()) {
            try {
                int value = Integer.parseInt(matcher.group(1));
                if (value >= 100 && value <= 100_000) return value;
            } catch (NumberFormatException ignored) {
            }
        }
        return null;
    }
}

