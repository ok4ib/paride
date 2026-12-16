package com.ok4ib.paride.webui.subscribe;

import java.util.Locale;
import java.util.Objects;
import java.util.Optional;

import com.ok4ib.paride.i18n.Messages;
import com.ok4ib.paride.mapper.model.MappedFeed;
import com.ok4ib.paride.model.PullAttempt;
import com.ok4ib.paride.model.http.HttpReport;
import com.ok4ib.paride.model.parsing.NamespaceDeclaration;
import com.ok4ib.paride.model.parsing.ParsingReport;
import com.ok4ib.paride.service.SubscriptionService.ValidationPreview;
import com.ok4ib.paride.util.HtmlUtils;

public class SubscribeTemplateRenderer {

  private final String template;
  private final Messages messages;

  public SubscribeTemplateRenderer(String template, Locale locale) {
    this.template = Objects.requireNonNull(template);
    this.messages = new Messages(Objects.requireNonNull(locale));
  }

  public String renderInitial() {
    return render(SubscribePageData.initial(messages.get("subscribe.action.analyze")));
  }

  public String renderPreview(String name, String website, String uri, ValidationPreview preview) {

    Objects.requireNonNull(preview, "preview cannot be null");
    String hiddenInputs =
        """
        <input type="hidden" name="action" value="confirm">
        <input type="hidden" name="token" value="%s">
        """
            .formatted(HtmlUtils.escape(toBlankIfNull(preview.token())));

    String cancelAction =
        """
        <a href="/subscribe" class="btn-secondary">%s</a>
        """
            .formatted(HtmlUtils.escape(messages.get("subscribe.action.cancel")));

    PullAttempt attempt = preview.pullAttempt();
    MappedFeed mappedFeed = preview.mappedFeed();

    String reportHtml = buildReportSection(attempt);

    String effectiveName = hasText(name) ? name.trim() : defaultTitleFromFeed(mappedFeed);

    String effectiveWebsite =
        hasText(website) ? website.trim() : defaultWebsiteFromFeed(mappedFeed);

    return render(
        SubscribePageData.preview(
            reportHtml,
            hiddenInputs,
            cancelAction,
            effectiveName,
            effectiveWebsite,
            uri,
            messages.get("subscribe.action.confirm")));
  }

  public String renderError(String name, String website, String uri, String errorMessage) {
    String errorHtml =
        """
        <div class="error-alert">%s</div>
        """
            .formatted(HtmlUtils.escape(toBlankIfNull(errorMessage)));

    return render(
        SubscribePageData.error(
            errorHtml,
            toBlankIfNull(name),
            toBlankIfNull(website),
            toBlankIfNull(uri),
            messages.get("subscribe.action.analyze")));
  }

  private String render(SubscribePageData data) {
    return template
        .replace("{{pageTitle}}", HtmlUtils.escape(messages.get("subscribe.title")))
        .replace("{{pageHeading}}", HtmlUtils.escape(messages.get("subscribe.heading")))
        .replace("{{errorMessageSection}}", toBlankIfNull(data.errorMessageHtml()))
        .replace("{{subscribeFormSource}}", HtmlUtils.escape(messages.get("subscribe.form.source")))
        .replace("{{subscribeFormName}}", HtmlUtils.escape(messages.get("subscribe.form.name")))
        .replace(
            "{{subscribeFormWebsite}}", HtmlUtils.escape(messages.get("subscribe.form.website")))
        .replace(
            "{{subscribeFormNamePlaceholder}}",
            HtmlUtils.escape(messages.get("subscribe.form.name.placeholder")))
        .replace("{{reportSection}}", toBlankIfNull(data.httpReportHtml()))
        .replace("{{hiddenInputs}}", toBlankIfNull(data.hiddenInputsHtml()))
        .replace("{{cancelAction}}", toBlankIfNull(data.cancelActionHtml()))
        .replace("{{uriReadonlyAttr}}", data.uriReadOnly() ? "readonly" : "")
        .replace("{{inputValueName}}", HtmlUtils.escape(toBlankIfNull(data.name())))
        .replace("{{inputValueWebsite}}", HtmlUtils.escape(toBlankIfNull(data.website())))
        .replace("{{inputValueUri}}", HtmlUtils.escape(toBlankIfNull(data.uri())))
        .replace("{{buttonText}}", HtmlUtils.escape(toBlankIfNull(data.buttonText())));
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

    return buildHttpReport(attempt.httpReport())
        + buildParsingReport(attempt.parsingAttempt().parsingReport());
  }

  private String buildParsingReport(ParsingReport report) {
    StringBuilder sb = new StringBuilder();

    sb.append("<div class=\"parsing-report\">")
        .append("<h3>")
        .append(HtmlUtils.escape(messages.get("subscribe.parsing-report.title")))
        .append("</h3>")
        .append("<table><tbody>");

    appendRow(
        sb,
        messages.get("subscribe.parsing-report.detected-protocol"),
        report.detectedMethod().toString());

    appendRow(
        sb,
        messages.get("subscribe.parsing-report.incomplete-document"),
        Boolean.toString(report.incompleteDocument()));

    appendRow(
        sb,
        messages.get("subscribe.parsing-report.number-of-entries"),
        Integer.toString(report.numberOfEntries()));

    sb.append("</tbody></table>");

    if (!report.declaredNamespaces().isEmpty()) {
      sb.append("<h4>")
          .append(HtmlUtils.escape(messages.get("subscribe.parsing-report.namespaces.title")))
          .append("</h4>")
          .append("<table><thead><tr><th>")
          .append(HtmlUtils.escape(messages.get("subscribe.parsing-report.namespaces.prefix")))
          .append("</th><th>")
          .append(HtmlUtils.escape(messages.get("subscribe.parsing-report.namespaces.uri")))
          .append("</th></tr></thead><tbody>");

      for (NamespaceDeclaration namespace : report.declaredNamespaces()) {
        String prefix =
            namespace.prefix().isEmpty()
                ? messages.get("subscribe.parsing-report.namespaces.default")
                : namespace.prefix();

        String uri = namespace.uri().isEmpty() ? "\"\"" : namespace.uri();

        sb.append("<tr><td>")
            .append(HtmlUtils.escape(prefix))
            .append("</td><td>")
            .append(HtmlUtils.escape(uri))
            .append("</td></tr>");
      }

      sb.append("</tbody></table>");
    }

    sb.append("</div>");

    return sb.toString();
  }

  private String buildHttpReport(HttpReport httpReport) {
    if (httpReport == null) {
      return "";
    }
    StringBuilder sb = new StringBuilder();
    sb.append("<div class=\"http-report\">")
        .append("<table>")
        .append("<tbody>")
        .append("<tr><th>")
        .append(HtmlUtils.escape(messages.get("subscribe.http-report.status")))
        .append("</th><td>")
        .append(httpReport.statusCode())
        .append("</td></tr>");

    appendOptionalRow(
        sb, messages.get("subscribe.http-report.redirected-to"), httpReport.redirectedUrl());
    if (httpReport.etag().filter(s -> !s.isBlank()).isPresent()) {
      sb.append("<tr><th>")
          .append(HtmlUtils.escape(messages.get("subscribe.http-report.etag")))
          .append("</th><td>")
          .append(HtmlUtils.escape(messages.get("subscribe.http-report.present")))
          .append("</td></tr>");
    }

    appendOptionalRow(
        sb, messages.get("subscribe.http-report.last-modified"), httpReport.lastModified());

    appendOptionalRow(
        sb, messages.get("subscribe.http-report.cache-control"), httpReport.cacheControl());

    appendOptionalRow(sb, messages.get("subscribe.http-report.expires"), httpReport.expires());

    appendOptionalRow(
        sb, messages.get("subscribe.http-report.retry-after"), httpReport.retryAfter());

    sb.append("</tbody>").append("</table>").append("</div>");

    return sb.toString();
  }

  private void appendRow(StringBuilder sb, String label, String value) {
    sb.append("<tr><th>")
        .append(HtmlUtils.escape(label))
        .append("</th><td>")
        .append(HtmlUtils.escape(value))
        .append("</td></tr>");
  }

  private <T> void appendOptionalRow(StringBuilder sb, String label, Optional<T> value) {

    value.ifPresent(v -> {
      String text = v.toString();

      if (!text.isBlank()) {
        sb.append("<tr><th>")
            .append(HtmlUtils.escape(label))
            .append("</th><td>")
            .append(HtmlUtils.escape(text))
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
