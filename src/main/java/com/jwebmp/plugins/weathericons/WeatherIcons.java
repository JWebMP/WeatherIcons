package com.jwebmp.plugins.weathericons;

import com.jwebmp.core.base.ComponentHierarchyBase;
import com.jwebmp.core.base.html.Italic;
import com.jwebmp.core.base.interfaces.IComponentHierarchyBase;
import com.jwebmp.core.base.interfaces.IIcon;

import jakarta.validation.constraints.NotNull;

/**
 * A weather icon: an {@code <i>} element (<a href="https://html.spec.whatwg.org/multipage/text-level-semantics.html#the-i-element">WHATWG
 * HTML, the i element</a>) carrying the {@code wi} font class and the class of the chosen {@link WeatherIcon}, as
 * defined by the <a href="https://erikflowers.github.io/weather-icons/">Weather Icons</a> stylesheet.
 *
 * @param <J>
 * 		Always this type
 */
public class WeatherIcons<J extends WeatherIcons<J>> extends Italic<J>
        implements IIcon<com.jwebmp.core.base.interfaces.IComponentHierarchyBase<?, ?>, J> {
    /**
     * Field icon
     */
    private WeatherIcon icon;

    /**
     * Creates an icon element with the given text content and no icon selected yet.
     *
     * @param text
     * 		The text content of the element
     */
    public WeatherIcons(String text) {
        this();
        setText(text);
    }

    /**
     * Creates an icon element with no icon selected; choose one with {@link #setIcon(WeatherIcon)}.
     */
    public WeatherIcons() {
        addClass("wi");
    }

    /**
     * Creates an icon element showing the given condition.
     *
     * @param icon
     * 		The icon to apply
     */
    public WeatherIcons(WeatherIcon icon) {
        this();
        setIcon(icon);
    }

    /**
     * Returns the selected icon.
     *
     * @return The weather icon, null when none has been chosen
     */
    public WeatherIcon getIcon() {
        return icon;
    }

    /**
     * Sets the icon, replacing the class of a previously selected one. Passing null removes the icon class and keeps
     * the base {@code wi} font class.
     *
     * @param icon
     * 		The icon, or null to clear it
     *
     * @return Always this object
     */
    @SuppressWarnings("unchecked")
    @NotNull
    public J setIcon(WeatherIcon icon) {
        if (this.icon != null) getClasses().remove(this.icon.toString());
        this.icon = icon;
        addClass("wi");
        if (icon != null) {
            addClass(icon);
        }
        return (J) this;
    }

    /**
     * The CSS class of the selected icon.
     *
     * @return the icon's class, or the base {@code wi} class when no icon is selected
     */
    @Override
    public String getClassName() {
        return icon == null ? "wi" : icon.toString();
    }

    /**
     * The component that renders the icon, which is this element.
     *
     * @return this
     */
    @Override
    public IComponentHierarchyBase<?, ?> getIconComponent() {
        return this;
    }
}
