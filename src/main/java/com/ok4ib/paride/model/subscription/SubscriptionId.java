package com.ok4ib.paride.model.subscription;

public record SubscriptionId(
		long value
) {
	public SubscriptionId {
	    if (value <= 0) {
	        throw new IllegalArgumentException(
	            "SubscriptionId must be positive"
	        );
	    }
	}
}

