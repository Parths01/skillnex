# Spring Framework Advisory Applicability

Checked on 2026-12-14 against the GitHub Security Advisories and Maven Central
version metadata. The Spring Boot 3.5 line resolves Spring Framework 6.2.19;
both versions fall within the advisories' affected ranges. The application is
kept on Spring Boot 3.5 as requested.

## Patch availability

- Maven Central metadata lists Spring Boot 3.5.16 as the latest 3.5.x release
  and Spring Framework 6.2.19 as the latest 6.2.x release.
- GHSA-j9f9-w8pj-32f8 and GHSA-pc63-qcmh-9cmg list Spring Framework 7.0.9 as
  the patched release; they do not list a patched 6.2.x release.
- GHSA-549f-4rpc-3rw9 lists Spring Framework 6.2.20 as patched for enterprise
  support only. That version is not present in the public Maven Central 6.2.x
  metadata checked here. Spring Framework 7.0.9 is the listed public patch.
- The Spring Boot 3.5.16 dependency tree currently resolves Spring Web MVC and
  Spring Web to 6.2.19. No public Boot 3.5.x release containing a newer Spring
  6.2.x version was available in Maven Central at the time of this check.

## Applicability by advisory

### GHSA-j9f9-w8pj-32f8 / CVE-2026-47890 — Not affected by current code paths

The advisory affects Spring MVC/WebFlux applications that use Server-Sent
Events together with view fragments. The resolved `spring-webmvc` 6.2.19
artifact is in the affected version range, but no SSE emitter, Server-Sent
Event return type, `text/event-stream` endpoint, or fragment-rendering view
path was found under `backend/src/main/java`. Controllers are REST endpoints;
for example, `AIAssistantController` is annotated with `@RestController`
(`backend/src/main/java/com/learnova/controller/AIAssistantController.java:11-12`).

**Assessment:** Not affected with the current endpoint and rendering
configuration. Reassess if SSE combined with view-fragment rendering is added.

### GHSA-pc63-qcmh-9cmg / CVE-2026-47884 — Not affected by current code paths

The advisory requires `XsltView` and an MVC `/**` handler mapping that renders
a view without an explicit view name. No `XsltView`, XSLT view resolver, or
view-rendering MVC handler was found under `backend/src/main/java`; the
application controllers use REST responses (for example,
`SubjectMaterialController.java:26-27`). `CorsConfig.java:28` registers the
`/**` CORS path pattern, not an MVC request-handler mapping.

**Assessment:** Not affected with the current controller and view
configuration. Reassess if a catch-all MVC view route or `XsltView` is added.

### GHSA-549f-4rpc-3rw9 / CVE-2026-59281 — Not affected by current error rendering

The advisory requires an HTML-escaping-enabled `Errors` instance whose
no-argument `getFieldErrors()` or `getFieldError()` values are rendered into
HTML. `GlobalExceptionHandler` does call `getFieldErrors()` while mapping
validation failures (`backend/src/main/java/com/learnova/exception/GlobalExceptionHandler.java:25,34`),
but no HTML-escaping binder configuration or server-side HTML view rendering
was found. The handler returns an `ApiErrorResponse` JSON body
(`backend/src/main/java/com/learnova/exception/GlobalExceptionHandler.java:106-107`;
`backend/src/main/java/com/learnova/dto/ApiErrorResponse.java:6-12`).

**Assessment:** Not affected under the current JSON-only error response path.
Reassess if HTML escaping is enabled for binding errors or field errors are
rendered into server-generated HTML.

## CI threshold exception

The OSV CI gate excludes Critical or High findings only when their IDs are
GHSA-j9f9-w8pj-32f8, GHSA-pc63-qcmh-9cmg, or GHSA-549f-4rpc-3rw9. These
advisories have no available public patch within the requested Spring Boot 3.5 /
Spring Framework 6.2 lines and are assessed above as not affecting the current
code paths. Any other Critical or High finding continues to fail CI. Reassess
and remove this exception when an in-line public patch becomes available or the
application's relevant code paths change.

## Reproducible checks

- `mvn dependency:tree` resolves `org.springframework:spring-webmvc:6.2.19`
  and `org.springframework:spring-web:6.2.19`.
- `mvn dependency:tree -Dincludes=org.apache.tomcat.embed:tomcat-embed-core`
  resolves Tomcat `10.1.63`.
- Maven Central metadata:
  - https://repo.maven.apache.org/maven2/org/springframework/boot/spring-boot-starter-parent/maven-metadata.xml
  - https://repo.maven.apache.org/maven2/org/springframework/spring-web/maven-metadata.xml
- Advisories:
  - https://github.com/advisories/GHSA-j9f9-w8pj-32f8
  - https://github.com/advisories/GHSA-pc63-qcmh-9cmg
  - https://github.com/advisories/GHSA-549f-4rpc-3rw9
