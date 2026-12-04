package com.ok4ib.paride.model.subscription;

import com.ok4ib.paride.model.WebSourceUri;

public record SubscriptionOptions(
        String customTitle,
        WebSourceUri customWebsite
) {

    public static final SubscriptionOptions EMPTY = builder().build();

    public SubscriptionOptions {
    	customTitle = blankToNull(customTitle);
    }

    public static Builder builder() {
        return new Builder();
    }

    public static final class Builder {

        private String customTitle;
        private WebSourceUri customWebsite;

        private Builder() {
        }

        public Builder customTitle(String customTitle) {
            this.customTitle = customTitle;
            return this;
        }

        public Builder customWebsite(WebSourceUri customWebsite) {
            this.customWebsite = customWebsite;
            return this;
        }

        public SubscriptionOptions build() {
            return new SubscriptionOptions(customTitle, customWebsite);
        }
    }
    public static SubscriptionOptions emptyIfNull(SubscriptionOptions options) {
        return (options != null) ? options : EMPTY;
    }
    
    private static String blankToNull(String value) {
        return (value == null || value.isBlank()) ? null : value.trim();
    }
}