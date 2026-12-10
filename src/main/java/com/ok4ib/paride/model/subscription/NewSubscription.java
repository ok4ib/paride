package com.ok4ib.paride.model.subscription;

import java.util.Objects;

import com.ok4ib.paride.model.ParsingMethod;
import com.ok4ib.paride.model.WebSourceUri;

public record NewSubscription(
		WebSourceUri sourceUri,
		ParsingMethod parsingMethod,
		String title,
		WebSourceUri websiteUrl
		) {
	public NewSubscription {
		Objects.requireNonNull(sourceUri, "sourceUri cannot be null");
		Objects.requireNonNull(parsingMethod, "parsingMethod cannot be null");
	}
	
	public SavedSubscription toSaved(long id) {
	    return new SavedSubscription(id, sourceUri, parsingMethod, title, websiteUrl, null);
	}

}
