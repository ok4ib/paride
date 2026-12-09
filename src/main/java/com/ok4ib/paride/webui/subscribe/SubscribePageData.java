package com.ok4ib.paride.webui.subscribe;

import java.util.Objects;

record SubscribePageData(
        String errorMessageHtml,
        String httpReportHtml,
        String hiddenInputsHtml,
        String cancelActionHtml,
        boolean uriReadOnly,
        String name,
        String website,
        String uri,
        String buttonText
) {
	SubscribePageData {
	    Objects.requireNonNull(errorMessageHtml);
	    Objects.requireNonNull(httpReportHtml);
	    Objects.requireNonNull(hiddenInputsHtml);
	    Objects.requireNonNull(cancelActionHtml);
	    Objects.requireNonNull(name);
	    Objects.requireNonNull(website);
	    Objects.requireNonNull(uri);
	    Objects.requireNonNull(buttonText);
	}
	
	static SubscribePageData initial(String buttonText) {
        return new SubscribePageData(
                "", "", "", "", false,
                "", "", "", buttonText
        );
    }

    static SubscribePageData preview(
            String reportHtml,
            String hiddenInputsHtml,
            String cancelActionHtml,
            String name,
            String website,
            String uri,
            String buttonText
    ) {
        return new SubscribePageData(
                "",
                reportHtml,
                hiddenInputsHtml,
                cancelActionHtml,
                true,
                name,
                website,
                uri,
                buttonText
        );
    }

    static SubscribePageData error(
            String errorMessageHtml,
            String name,
            String website,
            String uri,
            String buttonText
    ) {
        return new SubscribePageData(
                errorMessageHtml,
                "", "", "", false,
                name,
                website,
                uri,
                buttonText
        );
    }
}

