package net.mavenmc.perspective.view;

import java.util.function.Predicate;

/** Order of the views on F5. */
public final class ViewCycle {
    private ViewCycle() {
    }

    /** The next enabled view after {@code current}; first person is always enabled. */
    public static View next(View current, Predicate<View> enabled) {
        View[] views = View.values();
        for (int step = 1; step <= views.length; step++) {
            View candidate = views[(current.ordinal() + step) % views.length];
            if (candidate == View.FIRST_PERSON || enabled.test(candidate)) {
                return candidate;
            }
        }
        return View.FIRST_PERSON;
    }
}
