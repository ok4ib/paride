package com.ok4ib.paride.parser.handlers;

import java.util.Map;
import java.util.function.BiConsumer;

import com.ok4ib.paride.parser.model.atom.AtomEntryBuilder;
import com.ok4ib.paride.parser.model.atom.AtomFeedBuilder;
import com.ok4ib.paride.parser.vocabulary.AtomElement;
import com.ok4ib.paride.parser.vocabulary.XmlElement;

final class AtomSupportedElements {

  static final Map<XmlElement, BiConsumer<AtomFeedBuilder, String>> FEED_APPLIERS =
      Map.ofEntries(Map.entry(AtomElement.TITLE, AtomFeedBuilder::title));

  static final Map<XmlElement, BiConsumer<AtomEntryBuilder, String>> ENTRY_APPLIERS =
      Map.ofEntries(
          Map.entry(AtomElement.TITLE, AtomEntryBuilder::title),
          Map.entry(AtomElement.PUBLISHED, AtomEntryBuilder::published),
          Map.entry(AtomElement.SUMMARY, AtomEntryBuilder::summary));
}
