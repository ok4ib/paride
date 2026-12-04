package com.ok4ib.paride.webui.cache;

import java.util.Objects;

public final class TemplatePageCache {

	private static final String TEMPLATES_DIR = "/templates/";
	private static final String TOPBAR_TEMPLATE = "topbar.html";
	private static final String TOPBAR_PLACEHOLDER = "{{topbar}}";

	private TemplatePageCache() {
	}

	public static String getPage(String pageName) {
		String cleanFileName = validateTemplateFileName(pageName);
		String pageHtml = ResourceCache.getString(TEMPLATES_DIR + cleanFileName);
		String topbarHtml = ResourceCache.getString(TEMPLATES_DIR + TOPBAR_TEMPLATE);
		return pageHtml.replace(TOPBAR_PLACEHOLDER, topbarHtml);
	}

	private static String validateTemplateFileName(String fileName) {
		Objects.requireNonNull(fileName, "fileName cannot be null");
		String trimmed = fileName.trim();
		if (trimmed.isEmpty() || trimmed.contains("..") || trimmed.contains("/") || trimmed.contains("\\")) {
			throw new IllegalArgumentException("Invalid template file name: " + fileName);
		}
		return trimmed;
	}
}