package com.ok4ib.paride.parser.atom.mapping;

import java.util.Map;
import java.util.function.BiConsumer;

import com.ok4ib.paride.parser.atom.model.AtomEntryBuilder;
import com.ok4ib.paride.parser.atom.model.AtomFeedBuilder;
import com.ok4ib.paride.parser.xml.vocabulary.AtomElement;
import com.ok4ib.paride.parser.xml.vocabulary.XmlElement;

final class AtomElementAppliers {

  static final Map<XmlElement, BiConsumer<AtomFeedBuilder, String>> FEED_APPLIERS =
      Map.ofEntries(Map.entry(AtomElement.TITLE, AtomFeedBuilder::title));

  static final Map<XmlElement, BiConsumer<AtomEntryBuilder, String>> ENTRY_APPLIERS =
      Map.ofEntries(
          Map.entry(AtomElement.TITLE, AtomEntryBuilder::title),
          Map.entry(AtomElement.PUBLISHED, AtomEntryBuilder::published),
          Map.entry(AtomElement.SUMMARY, AtomEntryBuilder::summary));
}
