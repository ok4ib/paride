# Paride — Development Roadmap

This document tracks planned features, architectural improvements, maintenance tasks and long-term goals for Paride.

Items are grouped by development area. Their order does not necessarily represent implementation priority.


## 1. Project Foundations

### Project management
- [ ] Choose an open-source license.
- [ ] Write a comprehensive README covering:
  - Project purpose and features.
  - Requirements and installation.
  - Build and execution instructions.
  - Configuration and data storage.
  - Supported feed formats and extensions.
  - Contribution guidelines.
- [ ] Establish `main` as the stable development branch.
- [ ] Develop new features in dedicated feature branches.
- [ ] Define a versioning and release policy.

### Distribution
- [ ] Define supported distribution methods.
- [ ] Provide multiple ways to install and run Paride.
- [ ] Document installation, upgrades and removal for each distribution method.
- [ ] Ensure application configuration and database locations are handled consistently.

## 2. Architecture and Domain Model

### Exception handling
- [ ] Review exception handling across the application.
- [ ] Introduce domain-specific exceptions where they improve error handling and express domain failures.
- [ ] Establish a coherent exception hierarchy.
- [ ] Review message fetching and namespace handling for missing domain exceptions.

### Logging
- [ ] Implement a consistent logging strategy.
- [ ] Define appropriate logging levels.

## 3. Database and Persistence

### Schema versioning and migrations
- [ ] Introduce database schema versioning using SQLite `PRAGMA user_version`.
- [ ] Implement a database migration mechanism.
- [ ] Define an initial schema migration.
- [ ] Support migration from older database schemas.
- [ ] Ensure migrations are transactional whenever possible.
- [ ] Handle migration failures without leaving the database in an inconsistent state.
- [ ] Test migrations against databases from previous schema versions.
- [ ] Consider database backup and recovery before potentially destructive migrations.

### Pull report persistence
- [ ] Persist HTTP and XML parsing reports for every pull attempt.
- [ ] Preserve the history of pull attempts for each subscription.
- [ ] Store the information required to inspect HTTP caching, redirects, parsing results and document health.
- [ ] Define a retention policy for historical pull reports.

## 4. Feed Processing and Standards Support
- [ ] Add granualar support for incomplete items during parsing, not only incomplete documents
### XML parsing and namespace architecture
- [ ] Declare supported extensions and their corresponding XML elements.
- [ ] Make the namespaceRegistry history aware of actually used declared namespaces
- [ ] Document most common namespaces and show the user their meaning in the subscription analysis tab

Add support for the following namespaces and tags to support in RSS handler:
- [ ] atom="http://www.w3.org/2005/Atom"
- [ ] content="http://purl.org/rss/1.0/modules/content/"
- [ ] dc="http://purl.org/dc/elements/1.1/"
- [ ] dcterms="http://purl.org/dc/terms/"
- [ ] add support only for "new-feed-url" googleplay="http://www.google.com/schemas/play-podcasts/1.0"
- [ ] sy="http://purl.org/rss/1.0/modules/syndication/"
- [ ] xhtml="http://www.w3.org/1999/xhtml"


#### Unit tests for RssParsingHandler:

- [ ] `ignoresNamespacedRssElements()`
  - Verify that RSS elements using an unsupported namespace are not interpreted as standard RSS elements.

- [ ] `ignoresElementsWithSameLocalNameFromDifferentNamespaces()`
  - Verify that elements sharing the same local name but belonging to different namespaces are distinguished correctly.

- [ ] `handlesRepeatedTitleElements()`
  - Verify the expected behaviour when an `item` contains multiple `title` elements.

- [ ] `handlesRepeatedLinkElements()`
  - Verify the expected behaviour when an `item` contains multiple `link` elements.

- [ ] `handlesRepeatedDescriptionElements()`
  - Verify the expected behaviour when an `item` contains multiple `description` elements.

- [ ] `trimsSurroundingWhitespace()`
  - Verify that leading and trailing whitespace is removed from parsed text values.

- [ ] `preservesWhitespaceInsideContent()`
  - Verify that whitespace within the content is preserved.

- [ ] `reportsCorrectEntryCount()`
  - Verify that the parsing report contains the correct number of parsed entries.

- [ ] `reportsIncompleteDocumentWhenRssRootIsNotClosed()`
  - Verify that the parsing report marks the document as incomplete when the RSS root element is not properly closed.

- [ ] `reportsCompleteDocumentWhenRssRootIsClosed()`
  - Verify that the parsing report marks the document as complete after the RSS root element is properly closed.

- [ ] `returnsEmptyWhenRssRootIsMissing`
- [ ] `preservesParsedItemsWhenDocumentIsIncomplete`

- [ ] Test feeds containing declared but unused namespaces.
- [ ] Test different prefixes referring to the same namespace.
- [ ] Test locally declared namespaces.
- [ ] Refactor the Atom parser to use the same resolution model.
- [ ] Test RSS feeds containing multiple namespaces.
- [ ] Test Atom feeds.
- [ ] Test unknown namespaces.
- [ ] Test arbitrary namespace prefixes.
- [ ] Test default namespaces.
- [ ] Test local namespace declarations and redefinitions.
- [ ] Test elements with identical local names belonging to different namespaces.
- [ ] Test extensions with missing or malformed elements.
- [ ] Verify that one extension cannot interfere with the processing of others.
- [ ] Verify compatibility with partial recovery from malformed XML documents.

### Feed extension support
- [ ] Evaluate and progressively implement commonly used RSS extensions.
- [ ] Support scheduling-related information provided by the `sy` namespace.
- [ ] Evaluate additional extensions according to their usefulness and adoption.

### Article change detection
- [ ] Detect changes to previously acquired articles.
- [ ] Implement a content comparison mechanism to identify modified articles.
- [ ] Define which article fields contribute to modification detection.
- [ ] Distinguish meaningful content changes from irrelevant formatting differences.
- [ ] Persist modification events and the information required to inspect them.

## 5. Subscription Management

### OPML
- [ ] Implement OPML import.
- [ ] Implement OPML export.
- [ ] Preserve subscription information when importing and exporting.
- [ ] Handle invalid or partially supported OPML documents gracefully.

### Subscription validation
- [ ] Allow users to restore a validation after accidentally navigating away from the subscription page.
- [ ] Add an action to restore a cached validation.
- [ ] Provide a list of active cached validations from which users can select one.
- [ ] Define cache expiration and cleanup behavior.

## 6. Background Feed Fetching

Implement a background pulling service that operates only while Paride is running.

### Scheduler
- [ ] Implement a periodic scheduler with a default polling interval of 5 minutes.
- [ ] At each polling cycle, determine which subscriptions are eligible for fetching.
- [ ] Keep scheduler polling independent from individual feed update frequencies.
- [ ] Avoid fetching subscriptions before their next scheduled update.

### Feed update frequency
- [ ] Read and interpret update frequency information provided by feed extensions.
- [ ] Support `sy:updatePeriod` and `sy:updateFrequency`.
- [ ] Calculate the recommended update interval for each subscription.
- [ ] Define fallback behavior when a feed does not provide scheduling information.
- [ ] Handle invalid or unreasonable scheduling values.

### HTTP caching and server directives
- [ ] Respect HTTP caching information, including:
  - `ETag`
  - `Last-Modified`
  - `Cache-Control`
  - `Retry-After`
  - `Expires`
- [ ] Use conditional HTTP requests when appropriate.
- [ ] Handle HTTP responses that indicate no changes.
- [ ] Respect server-provided retry instructions.

### Scheduling and error handling
- [ ] Distribute requests to subscriptions belonging to the same domain over time.
- [ ] Avoid unnecessary request bursts against individual domains.
- [ ] Implement exponential backoff after repeated failures.
- [ ] Define retry policies for different classes of HTTP and network errors.
- [ ] Integrate exponential backoff with `Retry-After`.
- [ ] Prevent repeated failures from causing excessive network traffic.
- [ ] Ensure scheduling state is updated consistently after each pull attempt.

## 7. Web UI

### General interface
- [ ] Choose a distinctive and consistent UI/UX style.
- [ ] Define reusable interface components and visual conventions.
- [ ] Keep essential navigation elements fixed on screen while the user scrolls.
- [ ] Ensure the interface remains usable on different screen sizes.
- [ ] Review keyboard navigation and accessibility.

### Subscribe page
- [ ] Show the destination URL only when an actual redirect occurred.
- [ ] Display the `Last-Modified` value using relative time descriptions (e.g. "2 hours ago").
- [ ] Add a title to the HTTP report, consistent with the parsing report.
- [ ] Show `Document health: broken` only when the XML document is actually truncated or incomplete.
- [ ] Avoid displaying document health information when the document is complete.
- [ ] Show the supported XML extensions and explain the elements used by the feed.
- [ ] Display the URI of namespaces that Paride does not support.
- [ ] Provide clear explanations of parsing and HTTP results.
- [ ] Make persisted pull reports accessible where useful.

### Home page
- [ ] Implement a unified chronological event timeline.
- [ ] Include subscription events.
- [ ] Include new article events.
- [ ] Include modified article events.
- [ ] Display event timestamps using relative time descriptions (e.g. "30 minutes ago").
- [ ] Define how events are ordered when they have identical timestamps.
- [ ] Provide a consistent presentation for different event types.

## 8. Security and Privacy

### Web UI security
- [ ] Prevent cross-site scripting (XSS).
- [ ] Implement appropriate output encoding and HTML sanitization.
- [ ] Evaluate cross-site request forgery (CSRF) protections.
- [ ] Validate and normalize user inputs.
- [ ] Review session management and session security.
- [ ] Review security boundaries between local application components and browser requests.

### Filesystem security
- [ ] Define secure locations for application data and configuration.
- [ ] Set appropriate filesystem permissions for databases and configuration files.
- [ ] Avoid unnecessarily exposing application data to other local users.
- [ ] Handle file creation and replacement safely.

### Dependency security
- [ ] Establish a process for reviewing and updating dependencies.
- [ ] Evaluate the security implications of dependency updates.

## 9. Testing and Quality Assurance

- [ ] Identify untested application components and critical execution paths.
- [ ] Define testing requirements for each major subsystem.
- [ ] Add tests for database migrations and schema compatibility.
- [ ] Add tests for XML parsing and namespace handling.
- [ ] Add tests for supported RSS and Atom extensions.
- [ ] Add tests for HTTP caching and conditional requests.
- [ ] Add tests for scheduler behavior and feed update frequencies.
- [ ] Add tests for retry policies and exponential backoff.
- [ ] Add tests for article modification detection.
- [ ] Add tests for OPML import and export.
- [ ] Add tests for validation cache restoration.

## 10. CI/CD and Release Automation

- [ ] Set up a CI pipeline.
- [ ] Run automated tests on every relevant change.
- [ ] Run Maven build and packaging checks in CI.
- [ ] Verify generated artifacts and their manifests.
- [ ] Automate release builds.
- [ ] Generate release artifacts for supported distribution methods.
- [ ] Automate release notes or changelog generation.
- [ ] Define a repeatable release process.
- [ ] Verify that release artifacts can be installed and executed successfully.


