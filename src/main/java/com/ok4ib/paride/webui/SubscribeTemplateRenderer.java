package com.ok4ib.paride.webui;

import java.util.Locale;
import java.util.Objects;
import java.util.Optional;

import com.ok4ib.paride.i18n.Messages;
import com.ok4ib.paride.mapper.model.MappedFeed;
import com.ok4ib.paride.model.PullAttempt;
import com.ok4ib.paride.model.http.HttpReport;
import com.ok4ib.paride.service.SubscriptionService.ValidationPreview;

public class SubscribeTemplateRenderer {

    private final String template;
    private final Messages messages;
    
    public SubscribeTemplateRenderer(String template, Locale locale) {
        this.template = Objects.requireNonNull(template);
        this.messages = new Messages(Objects.requireNonNull(locale));
    }

    public String renderInitial() {
        return render("", "", "", "", "", "", "", "",
                messages.get("subscribe.action.analyze"));
    }

    public String renderPreview(
            String name,
            String website,
            String uri,
            ValidationPreview preview) {

        Objects.requireNonNull(preview, "preview cannot be null");
        String hiddenInputs = """
                <input type="hidden" name="action" value="confirm">
                <input type="hidden" name="token" value="%s">
                """.formatted(BaseHandler.escapeHtml(
                        toBlankIfNull(preview != null ? preview.token() : null)));

        String cancelAction = """
                <a href="/subscribe" class="btn-secondary">%s</a>
                """.formatted(BaseHandler.escapeHtml(
                        messages.get("subscribe.action.cancel")));

        PullAttempt attempt = preview.pullAttempt();
        MappedFeed mappedFeed = preview.mappedFeed();

        String reportHtml = buildReportSection(attempt);

        String effectiveName = hasText(name)
                ? name.trim()
                : defaultTitleFromFeed(mappedFeed);

        String effectiveWebsite = hasText(website)
                ? website.trim()
                : defaultWebsiteFromFeed(mappedFeed);

        return render(
                "",
                reportHtml,
                hiddenInputs,
                cancelAction,
                "readOnly",
                effectiveName,
                effectiveWebsite,
                uri,
                messages.get("subscribe.action.confirm")
        );
    }
    
    
    public String renderError(String name, String website, String uri, String errorMessage) {
        String errorHtml = """
                <div class="error-alert">%s</div>
                """.formatted(BaseHandler.escapeHtml(toBlankIfNull(errorMessage)));

        return render(errorHtml, "", "", "", "",name, website, uri, messages.get("subscribe.action.analyze"));
    }

    public String renderConfirmed(String name, String website, String uri, PullAttempt attempt) {
        String resolvedName = hasText(name) ? name.trim() : toBlankIfNull(uri);
        String successHtml = """
                <div class="alert alert-success" role="status">
                    Iscrizione completata per <strong>%s</strong> (%s).
                </div>
                """.formatted(
                BaseHandler.escapeHtml(resolvedName),
                BaseHandler.escapeHtml(toBlankIfNull(uri))
        );

        String reportHtml = buildReportSection(attempt);
        return render(
                successHtml,
                reportHtml,
                "",
                "",
                "",
                "",
                "",
                "",
                "Analizza feed"
        );
    }

    private String render(
            String errorMessageSection,
            String reportSection,
            String hiddenInputs,
            String cancelAction,
            String uriReadonlyAttr,
            String inputValueName,
            String inputValueWebsite,
            String inputValueUri,
            String buttonText
    ) {
    	return template
    	        .replace("{{pageTitle}}", BaseHandler.escapeHtml(messages.get("subscribe.title")))
    	        .replace("{{pageHeading}}", BaseHandler.escapeHtml(messages.get("subscribe.heading")))
    	        .replace("{{errorMessageSection}}", toBlankIfNull(errorMessageSection))
    	        .replace("{{subscribeFormSource}}",
    	                BaseHandler.escapeHtml(messages.get("subscribe.form.source")))
    	        .replace("{{subscribeFormName}}",
    	                BaseHandler.escapeHtml(messages.get("subscribe.form.name")))
    	        .replace("{{subscribeFormWebsite}}",
    	                BaseHandler.escapeHtml(messages.get("subscribe.form.website")))
    	        .replace("{{subscribeFormNamePlaceholder}}",
    	                BaseHandler.escapeHtml(messages.get("subscribe.form.name.placeholder")))
                .replace("{{reportSection}}", toBlankIfNull(reportSection))
                .replace("{{hiddenInputs}}", toBlankIfNull(hiddenInputs))
                .replace("{{cancelAction}}", toBlankIfNull(cancelAction))
                .replace("{{uriReadonlyAttr}}", toBlankIfNull(uriReadonlyAttr))
                .replace("{{inputValueName}}", BaseHandler.escapeHtml(toBlankIfNull(inputValueName)))
                .replace("{{inputValueWebsite}}", BaseHandler.escapeHtml(toBlankIfNull(inputValueWebsite)))
                .replace("{{inputValueUri}}", BaseHandler.escapeHtml(toBlankIfNull(inputValueUri)))
                .replace("{{buttonText}}", BaseHandler.escapeHtml(toBlankIfNull(buttonText)));
    }

    private String defaultTitleFromFeed(MappedFeed mappedFeed) {
        if (mappedFeed == null) {
            return "";
        }

        return toBlankIfNull(mappedFeed.title());
    }

    private String defaultWebsiteFromFeed(MappedFeed mappedFeed) {
        if (mappedFeed == null) {
            return "";
        }

        return toBlankIfNull(mappedFeed.websiteUrl());
    }
    
    private String buildReportSection(PullAttempt attempt) {
        if (attempt == null) {
            return "";
        }
        HttpReport report = attempt.httpReport();
        if (report == null) {
            return "";
        }
        StringBuilder sb = new StringBuilder();
        sb.append("<div class=\"report-box\">")
          .append("<table>")
          .append("<tbody>")
          .append("<tr><th>Stato HTTP:</th><td>").append(report.statusCode()).append("</td></tr>");

        appendOptionalRow(sb, "Reindirizzato a:", report.redirectedUrl());
        if (report.etag() != null && report.etag().filter(s -> !s.isBlank()).isPresent()) {
            sb.append("<tr><th>ETag:</th><td>Presente</td></tr>");
        }
        appendOptionalRow(sb, "Last-Modified:", report.lastModified());
        appendOptionalRow(sb, "Cache-Control:", report.cacheControl());
        appendOptionalRow(sb, "Expires:", report.expires());
        appendOptionalRow(sb, "Retry-After:", report.retryAfter());

        sb.append("</tbody>")
          .append("</table>")
          .append("</div>");

        return sb.toString();
    }


    private <T> void appendOptionalRow(
            StringBuilder sb,
            String label,
            Optional<T> value) {

        value.ifPresent(v -> {
            String text = v.toString();

            if (!text.isBlank()) {
                sb.append("<tr><th>")
                  .append(BaseHandler.escapeHtml(label))
                  .append("</th><td>")
                  .append(BaseHandler.escapeHtml(text))
                  .append("</td></tr>");
            }
        });
    }
    private boolean hasText(String value) {
        return value != null && !value.isBlank();
    }

    private String toBlankIfNull(String value) {
        return value != null ? value : "";
    }
}