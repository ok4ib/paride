package com.ok4ib.paride.mapper;

import com.ok4ib.paride.mapper.model.MappedFeed;
import com.ok4ib.paride.parser.ParsedXml;

public interface FeedMapper<T extends ParsedXml> {
	MappedFeed map(T parsedXml);

}
