package com.jwebmp.plugins.weathericons.test;

import com.jwebmp.core.Page;
import com.jwebmp.core.base.angular.client.annotations.angularconfig.NgStyleSheet;
import com.jwebmp.core.base.angular.client.annotations.typescript.TsDependency;
import com.jwebmp.core.base.html.DivSimple;
import com.jwebmp.plugins.weathericons.WeatherIcon;
import com.jwebmp.plugins.weathericons.WeatherIcons;
import com.jwebmp.plugins.weathericons.WeatherIconsPageConfigurator;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Keeps the {@link WeatherIcon} constants in step with the weathericons release the plugin declares. The fixture
 * {@code weather-icons-classes.txt} lists the classes of that release's stylesheets and is produced by
 * {@code src/tools/extract_weather_icon_classes.py}, so a constant that drifts (or a release bump without
 * regenerating the fixture) fails here.
 */
class WeatherIconsCatalogueTest {

    /** Families of the package that map other vendors' condition codes onto glyphs the enum already has. */
    private static final List<String> VENDOR_ALIAS_PREFIXES =
            List.of("wi-wmo4680-", "wi-owm-", "wi-yahoo-", "wi-wu-", "wi-forecast-io-", "wi-moon-");

    private static final Set<String> glyphs = new HashSet<>();
    private static final Set<String> windModifiers = new HashSet<>();
    private static String fixtureVersion;

    @BeforeAll
    static void loadFixture() {
        try (var in = WeatherIconsCatalogueTest.class.getResourceAsStream("/weather-icons-classes.txt")) {
            assertNotNull(in, "weather-icons-classes.txt fixture is missing; run src/tools/extract_weather_icon_classes.py");
            for (String line : new String(in.readAllBytes(), StandardCharsets.UTF_8).split("\\R")) {
                if (line.startsWith("# package weathericons ")) {
                    fixtureVersion = line.substring("# package weathericons ".length()).trim();
                } else if (line.startsWith("wi-wind ")) {
                    windModifiers.add(line.substring("wi-wind ".length()).trim());
                } else if (!line.isBlank() && !line.startsWith("#")) {
                    glyphs.add(line.trim());
                }
            }
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    private static String html(WeatherIcons<?> icon) {
        Page<?> page = new Page<>();
        page.getOptions().setDynamicRender(false);
        page.getBody().add(new DivSimple<>().add(icon));
        return page.toString(true);
    }

    @Test
    void fixtureDescribesTheReleaseAndStylesheetsThePluginDeclares() {
        TsDependency dependency = WeatherIconsPageConfigurator.class.getAnnotation(TsDependency.class);
        assertEquals("weathericons", dependency.value());
        assertEquals("^" + fixtureVersion, dependency.version(),
                "@TsDependency and the fixture must describe the same weathericons release");
        var sheets = java.util.Arrays.stream(WeatherIconsPageConfigurator.class.getAnnotationsByType(NgStyleSheet.class))
                .map(NgStyleSheet::value)
                .toList();
        assertEquals(List.of("node_modules/weathericons/css/weather-icons.min.css",
                "node_modules/weathericons/css/weather-icons-wind.min.css"), sheets);
        assertTrue(glyphs.size() > 500, "fixture should hold the whole stylesheet, found " + glyphs.size());
        assertTrue(windModifiers.size() > 700, "fixture should hold the wind modifiers, found " + windModifiers.size());
    }

    @Test
    void everyConstantRendersAClassThatExistsInTheDeclaredPackage() {
        List<String> missing = new ArrayList<>();
        for (WeatherIcon icon : WeatherIcon.values()) {
            String[] tokens = icon.toString().split(" ");
            boolean exists = tokens.length == 1
                    ? glyphs.contains(tokens[0])
                    : tokens[0].equals("wi-wind") && tokens.length == 2 && windModifiers.contains(tokens[1]);
            if (!exists) {
                missing.add(icon.name() + " -> " + icon);
            }
        }
        assertTrue(missing.isEmpty(), "constants without a class in weathericons " + fixtureVersion + ": " + missing);
    }

    @Test
    void everyGlyphOfThePackageThatIsNotAVendorAliasHasAConstant() {
        Set<String> covered = new HashSet<>();
        for (WeatherIcon icon : WeatherIcon.values()) {
            covered.add(icon.toString());
        }
        Set<String> uncovered = new HashSet<>(glyphs);
        uncovered.removeAll(covered);
        uncovered.removeIf(css -> VENDOR_ALIAS_PREFIXES.stream().anyMatch(css::startsWith));
        assertTrue(uncovered.isEmpty(), "glyphs without a constant: " + uncovered);
    }

    @Test
    void constantsRenderDistinctClasses() {
        Map<String, WeatherIcon> rendered = new HashMap<>();
        for (WeatherIcon icon : WeatherIcon.values()) {
            WeatherIcon other = rendered.put(icon.toString(), icon);
            // compass and degree wind constants for the same bearing are intentionally the same class
            if (other != null) {
                assertTrue(icon.isWindDirection() && other.isWindDirection(), icon + " rendered by " + other + " and " + icon.name());
            }
        }
        assertTrue(rendered.size() > 250);
    }

    @Test
    void windDirectionsRenderTheWindGlyphWithTheirModifierAndCompassPointsUseTheirBearing() {
        assertEquals("wi-wind from-45-deg", WeatherIcon.from_45_deg.toString());
        assertEquals("wi-wind towards-0-deg", WeatherIcon.towards_0_deg.toString());
        assertEquals("wi-wind from-0-deg", WeatherIcon.from_n.toString());
        assertEquals("wi-wind towards-23-deg", WeatherIcon.towards_nne.toString());
        assertEquals("wi-wind from-336-deg", WeatherIcon.from_nnw.toString());
        assertTrue(WeatherIcon.from_s.isWindDirection());
        assertFalse(WeatherIcon.direction_up.isWindDirection());
        assertFalse(WeatherIcon.wind_beaufort_7.isWindDirection());
        assertEquals("wi-wind-beaufort-7", WeatherIcon.wind_beaufort_7.toString());
        assertEquals("wi-day-sunny", WeatherIcon.day_sunny.toString());
    }

    @Test
    void aWindDirectionIconRendersBothClassesThroughAPage() {
        String html = html(new WeatherIcons<>(WeatherIcon.towards_e));
        assertTrue(html.contains("wi-wind"), html);
        assertTrue(html.contains("towards-90-deg"), html);
        assertTrue(html.contains("class=\"wi "), html);
    }

    @Test
    void anIconRendersThroughAPageAndChangingItReplacesTheClass() {
        WeatherIcons<?> icon = new WeatherIcons<>(WeatherIcon.day_sunny);
        String html = html(icon);
        assertTrue(html.contains("<i "), html);
        assertTrue(html.contains("wi-day-sunny"), html);

        icon.setIcon(WeatherIcon.night_clear);
        assertEquals(WeatherIcon.night_clear, icon.getIcon());
        assertTrue(icon.getClasses().contains("wi-night-clear"));
        assertFalse(icon.getClasses().contains("wi-day-sunny"));
        assertEquals("wi-night-clear", icon.getClassName());
    }

    @Test
    void anIconWithoutAnIconKeepsTheBaseClassAndDoesNotFailToRender() {
        WeatherIcons<?> icon = new WeatherIcons<>();
        assertNull(icon.getIcon());
        assertEquals("wi", icon.getClassName());
        String html = html(icon);
        assertTrue(html.contains("wi"), html);

        icon.setIcon(WeatherIcon.rain).setIcon(null);
        assertFalse(icon.getClasses().contains("wi-rain"));
        assertTrue(icon.getClasses().contains("wi"));
        assertSame(icon, icon.getIconComponent());
    }

    @Test
    void setIconReturnsThisForChaining() {
        WeatherIcons<?> icon = new WeatherIcons<>("x");
        assertSame(icon, icon.setIcon(WeatherIcon.snow));
    }
}
