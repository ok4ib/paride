package com.ok4ib.paride.parser.support;

import java.util.Map;
import java.util.function.BiConsumer;

import com.ok4ib.paride.parser.xml.vocabulary.XmlElement;

public final class ElementSupport {

  /**
   * Applies the registered applier to the builder if both the builder and applier are available.
   *
   * @param appliers mapping of XML elements to builder appliers
   * @param builder target builder
   * @param element XML vocabulary element
   * @param value text value associated with the element
   */
  public static <B> void applyIfPresent(
      Map<XmlElement, BiConsumer<B, String>> appliers,
      B builder,
      XmlElement element,
      String value) {

    if (builder == null || element == null) {
      return;
    }

    BiConsumer<B, String> applier = appliers.get(element);

    if (applier != null) {
      applier.accept(builder, value);
    }
  }

  public static boolean supports(Map<XmlElement, ?> appliers, XmlElement element) {

    return element != null && appliers.containsKey(element);
  }
}
