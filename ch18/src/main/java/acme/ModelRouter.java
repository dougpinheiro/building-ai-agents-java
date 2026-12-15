package acme;

import java.util.regex.Pattern;

/** Picks the cheapest way to answer that is good enough. */
class ModelRouter {

    enum Route { CACHE, SMALL, LARGE, PERSON }

    private static final Pattern ORDER_NUMBER =
            Pattern.compile("\\b\\d{4}\\b");

    private final Spending spending;

    ModelRouter(Spending spending) {
        this.spending = spending;
    }

    Route route(String request, boolean cached) {
        if (spending.overHardLimit()) {
            return Route.PERSON;     // out of money for today
        }
        if (cached) {
            return Route.CACHE;
        }
        boolean needsTools = ORDER_NUMBER.matcher(request).find();
        if (!needsTools || spending.overSoftLimit()) {
            return Route.SMALL;      // handbook questions
        }
        return Route.LARGE;          // tools and several steps
    }
}
