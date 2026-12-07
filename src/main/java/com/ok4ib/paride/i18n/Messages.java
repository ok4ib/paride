package com.ok4ib.paride.i18n;

import java.text.MessageFormat;
import java.util.Locale;
import java.util.MissingResourceException;
import java.util.Objects;
import java.util.ResourceBundle;

/**
 * Provides access to localized application messages.
 *
 * <p>
 * Messages are loaded from resource bundles according to the specified locale.
 * If no matching locale-specific bundle is available, the default resource
 * bundle provides messages in English. The JVM default locale is not used
 * as a fallback.
 * </p>
 */
public final class Messages {

	/**
	 * Base name of the localization resource bundles.
	 */
	private static final String BUNDLE_NAME = "i18n.messages";

	private final Locale locale;
	private final ResourceBundle bundle;

	/**
	 * Creates a message provider for the application's default resource bundle
	 * and the specified locale.
	 *
	 * @param locale the locale used to select the resource bundle
	 * @throws NullPointerException if {@code locale} is null
	 * @throws MissingResourceException if the default resource bundle cannot be found
	 */
	public Messages(Locale locale) {
	    this(BUNDLE_NAME, locale);
	}
	
	/**
	 * Creates a message provider using the specified resource bundle and locale.
	 *
	 * <p>
	 * The JVM default locale is not used as a fallback.
	 * </p>
	 *
	 * @param bundleName the base name of the resource bundle
	 * @param locale the locale used to select the resource bundle
	 * @throws NullPointerException if {@code bundleName} or {@code locale} is null
	 * @throws MissingResourceException if the resource bundle cannot be found
	 */
	Messages(String bundleName, Locale locale) {
	    this.locale = Objects.requireNonNull(locale, "locale cannot be null");

	    this.bundle = ResourceBundle.getBundle(
	            Objects.requireNonNull(bundleName, "bundleName cannot be null"),
	            locale,
	            ResourceBundle.Control.getNoFallbackControl(
	                    ResourceBundle.Control.FORMAT_DEFAULT
	            )
	    );
	}

	/**
	 * Retrieves a localized message by its key.
	 *
	 * @param key the key identifying the message
	 * @return the message associated with the specified key
	 * @throws NullPointerException if {@code key} is null
	 * @throws IllegalStateException if the specified key does not exist
	 */
	public String get(String key) {
		Objects.requireNonNull(key, "key cannot be null");

		try {
			return bundle.getString(key);
		} catch (MissingResourceException e) {
			throw new IllegalStateException("Missing localization key: " + key, e);
		}
	}

	/**
	 * Retrieves and formats a localized message using the specified arguments.
	 *
	 * <p>
	 * Formatting follows the {@link MessageFormat} conventions and uses the locale
	 * associated with this instance.
	 * </p>
	 *
	 * @param key the key identifying the message
	 * @param arguments the arguments used to replace message placeholders
	 * @return the formatted message
	 * @throws NullPointerException if {@code key} is null
	 * @throws IllegalStateException if the specified key does not exist
	 * @see MessageFormat
	 */
	public String format(String key, Object... arguments) {
		return new MessageFormat(get(key), locale).format(arguments);
	}
}