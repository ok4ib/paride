package com.ok4ib.paride.i18n;

import java.text.MessageFormat;
import java.util.Locale;
import java.util.MissingResourceException;
import java.util.Objects;
import java.util.ResourceBundle;

/**
 * Provides access to localized application messages.
 * <p>
 * Messages are loaded from resource bundles according to the specified locale.
 * If no suitable locale-specific bundle is available, the default resource
 * bundle provides messages in English.
 */
public final class Messages {

	/**
	 * Base name of the localization resource bundles.
	 */
	private static final String BUNDLE_NAME = "i18n.messages";

	private final Locale locale;
	private final ResourceBundle bundle;

	/**
	 * Creates a message provider for the specified locale.
	 *
	 * @param locale the locale used to select the resource bundle
	 * @throws NullPointerException     if {@code locale} is null
	 * @throws MissingResourceException if no suitable resource bundle can be found
	 */
	public Messages(Locale locale) {
		this.locale = Objects.requireNonNull(locale, "locale cannot be null");

		this.bundle = ResourceBundle.getBundle(BUNDLE_NAME, locale);
	}

	/**
	 * Retrieves a localized message by its key.
	 *
	 * @param key the message key
	 * @return the localized message associated with the key
	 * @throws NullPointerException  if {@code key} is null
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
	 * <p>
	 * Formatting follows the {@link MessageFormat} conventions and uses the locale
	 * associated with this instance.
	 *
	 * @param key       the message key
	 * @param arguments the arguments used to replace message placeholders
	 * @return the formatted localized message
	 * @throws NullPointerException  if {@code key} is null
	 * @throws IllegalStateException if the specified key does not exist
	 * @see MessageFormat
	 */
	public String format(String key, Object... arguments) {
		return new MessageFormat(get(key), locale).format(arguments);
	}
}