package com.jwebmp.plugins.weathericons.test;

import com.jwebmp.core.Page;
import com.jwebmp.core.base.angular.client.annotations.angularconfig.NgStyleSheet;
import com.jwebmp.core.base.angular.client.annotations.typescript.TsDependency;
import com.jwebmp.core.base.html.DivSimple;
import com.jwebmp.plugins.weathericons.WeatherIcon;
import com.jwebmp.plugins.weathericons.WeatherIcons;
import com.jwebmp.plugins.weathericons.WeatherIconsPageConfigurator;
import com.jwebmp.testing.BrowserFixture;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.Arrays;
import java.util.Map;
import java.util.TreeMap;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Writes the pages the headless-browser specs in {@code src/test/browser} drive in Chrome (run them with
 * {@code node ../../testlib/browser/run.mjs .} after this test). The head links the stylesheets the configurator declares
 * with {@code @NgStyleSheet} and the npm dependencies are the configurator's {@code @TsDependency} packages, so a wrong
 * package, version or stylesheet path is what the browser catches.
 */
class WeatherIconsBrowserFixtureTest {

    /** The page, rendered by the plugin, with the declared stylesheets linked in the head. */
    static String page(Page<?> page) {
        StringBuilder head = new StringBuilder();
        for (NgStyleSheet sheet : WeatherIconsPageConfigurator.class.getAnnotationsByType(NgStyleSheet.class)) {
            assertTrue(sheet.value().startsWith("node_modules/"), sheet.value());
            head.append("<link rel=\"stylesheet\" href=\"/").append(sheet.value()).append("\">\n");
        }
        return page.toString(true).replace("</head>", head + "</head>");
    }

    static Map<String, String> declaredDependencies() {
        Map<String, String> deps = new TreeMap<>();
        for (TsDependency d : WeatherIconsPageConfigurator.class.getAnnotationsByType(TsDependency.class)) {
            deps.put(d.value(), d.version());
        }
        assertFalse(deps.isEmpty(), "the configurator declares no npm package");
        return deps;
    }

    private static Page<?> newPage() {
        Page<?> page = new Page<>();
        page.getOptions().setDynamicRender(false);
        return page;
    }

    @Test
    @DisplayName("Every WeatherIcon constant on one page")
    void everyConstant() {
        Page<?> page = newPage();
        DivSimple<?> all = new DivSimple<>();
        all.setID("all");
        for (WeatherIcon icon : WeatherIcon.values()) {
            WeatherIcons<?> i = new WeatherIcons<>(icon);
            i.addAttribute("data-icon", icon.name());
            all.add(i);
        }
        page.getBody().add(all);
        BrowserFixture.write("weather-icons-all", page(page), declaredDependencies());
    }

    @Test
    @DisplayName("Variants: size, colour, accessibility attributes, fallback and re-selection")
    void variants() {
        Page<?> page = newPage();
        DivSimple<?> div = new DivSimple<>();
        div.setID("variants");

        WeatherIcons<?> plain = new WeatherIcons<>(WeatherIcon.day_sunny);
        plain.addAttribute("data-case", "plain");
        WeatherIcons<?> big = new WeatherIcons<>(WeatherIcon.day_sunny);
        big.addAttribute("data-case", "big");
        big.addStyle("font-size", "64px");
        WeatherIcons<?> red = new WeatherIcons<>(WeatherIcon.rain);
        red.addAttribute("data-case", "red");
        red.addStyle("color", "rgb(255, 0, 0)");
        WeatherIcons<?> decorative = new WeatherIcons<>(WeatherIcon.snow);
        decorative.addAttribute("data-case", "decorative");
        decorative.addAttribute("aria-hidden", "true");
        WeatherIcons<?> labelled = new WeatherIcons<>(WeatherIcon.thunderstorm);
        labelled.addAttribute("data-case", "labelled");
        labelled.addAttribute("role", "img");
        labelled.addAttribute("aria-label", "Thunderstorm");
        labelled.addAttribute("title", "Thunderstorm");
        WeatherIcons<?> none = new WeatherIcons<>();
        none.addAttribute("data-case", "none");
        WeatherIcons<?> cleared = new WeatherIcons<>(WeatherIcon.rain);
        cleared.addAttribute("data-case", "cleared");
        cleared.setIcon(null);
        WeatherIcons<?> swapped = new WeatherIcons<>(WeatherIcon.rain);
        swapped.addAttribute("data-case", "swapped");
        swapped.setIcon(WeatherIcon.night_clear);
        WeatherIcons<?> wind = new WeatherIcons<>(WeatherIcon.towards_e);
        wind.addAttribute("data-case", "wind");
        WeatherIcons<?> windDeg = new WeatherIcons<>(WeatherIcon.from_45_deg);
        windDeg.addAttribute("data-case", "windDeg");

        for (WeatherIcons<?> i : java.util.List.of(plain, big, red, decorative, labelled, none, cleared, swapped, wind, windDeg)) {
            div.add(i);
        }
        page.getBody().add(div);
        BrowserFixture.write("weather-icons-variants", page(page), declaredDependencies());
        assertTrue(Arrays.stream(WeatherIcon.values()).count() > 250);
    }
}
