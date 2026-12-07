package org.neidas.triage.reliability;

import com.github.tomakehurst.wiremock.WireMockServer;
import com.github.tomakehurst.wiremock.client.ResponseDefinitionBuilder;
import com.jayway.jsonpath.JsonPath;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.neidas.triage.repository.TicketRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;

import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.*;
import java.util.function.Function;
import java.util.stream.Collectors;

import static com.github.tomakehurst.wiremock.client.WireMock.*;
import static com.github.tomakehurst.wiremock.core.WireMockConfiguration.options;
import static org.assertj.core.api.Assertions.assertThat;

/**
 * Quality attribute from the design document, section 4: reliability when the external AI service fails.
 * <p>
 * The real application runs on a random port with the real AI client (Hugging Face settings), but the AI service is replaced by
 * WireMock. For each failure mode 10 comments are submitted at the same time over HTTP. Success criteria:
 * <ol>
 *   <li>every submission is saved and answered within 500 ms,</li>
 *   <li>within 90 s every comment reaches the final status FAILED (none stays PENDING),</li>
 *   <li>no ticket is created,</li>
 *   <li>after the AI service works again, the next comment is triaged normally without restarting the system.</li>
 * </ol>
 * Run with: {@code ./mvnw test -Preliability}. Results are printed and written to target/reliability-report.md.
 */
@Tag("reliability")
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT, properties = {
        "security.jwt.secret=reliability-test-secret-reliability-test-secret",
        "ai.provider=huggingface",
        "ai.providers.huggingface.api-key=test-key"})
class AiOutageReliabilityTest {

    private static final int COMMENTS_PER_MODE = 10;
    private static final Duration MAX_SUBMIT_TIME = Duration.ofMillis(500);
    private static final Duration MAX_TIME_TO_FINAL_STATUS = Duration.ofSeconds(90);
    private static final Duration HANG_DELAY = Duration.ofSeconds(40);
    private static final String DECISION_PROMPT_MARKER = "TICKET or NO_TICKET";

    private static final WireMockServer aiService = new WireMockServer(options().dynamicPort().containerThreads(50));

    static {
        aiService.start();
    }

    @DynamicPropertySource
    static void pointClientAtFakeAiService(DynamicPropertyRegistry registry) {
        registry.add("ai.providers.huggingface.url", () -> aiService.baseUrl() + "/v1/chat/completions");
    }

    @AfterAll
    static void stopFakeAiService() {
        aiService.stop();
    }

    @LocalServerPort int port;
    @Autowired TicketRepository ticketRepository;
    @Value("${triage.executor.threads}") int triageThreads;

    private final HttpClient http = HttpClient.newHttpClient();
    private final List<String> reportRows = new ArrayList<>();

    @Test
    void commentsAreKeptAndFailCleanlyWhileAiServiceIsDownAndSystemRecovers() throws Exception {
        String token = login("agent@acme.test");

        // Warm-up: the first request after start-up loads classes; it is not part of the measurement.
        failWith(serviceUnavailable());
        waitForFinalStatuses(token, List.of(submit(token, "Warm-up comment").id()), Duration.ofSeconds(10));

        long ticketsBefore = ticketRepository.count();

        runMode(token, "HTTP 503 (service unavailable)", serviceUnavailable());
        runMode(token, "Nonsense answer (HTTP 200)", okJson(chatAnswer("Lorem ipsum banana keyboard purple.")));
        runMode(token, "No answer for 40 s", okJson(chatAnswer("TICKET")).withFixedDelay((int) HANG_DELAY.toMillis()));

        long ticketsCreated = ticketRepository.count() - ticketsBefore;
        assertThat(ticketsCreated).as("tickets created during the outage").isZero();

        // Recovery: the AI service works again, nothing is restarted.
        aiService.resetAll();
        aiService.stubFor(post(anyUrl()).withRequestBody(containing(DECISION_PROMPT_MARKER))
                .willReturn(okJson(chatAnswer("TICKET"))));
        aiService.stubFor(post(anyUrl()).withRequestBody(notContaining(DECISION_PROMPT_MARKER))
                .willReturn(okJson(chatAnswer("TITLE: Login crash\nCATEGORY: bug\nPRIORITY: high\nSUMMARY: App crashes after login."))));
        long recoveryId = submit(token, "The app crashes after login.").id();
        String recoveryStatus = waitForFinalStatuses(token, List.of(recoveryId), Duration.ofSeconds(10)).get(recoveryId);
        reportRows.add("| Recovery (service works again) | – | – | " + recoveryStatus + " | "
                + (ticketRepository.count() - ticketsBefore) + " |");

        writeReport(ticketsCreated);
        assertThat(recoveryStatus).isEqualTo("TICKET_CREATED");
    }

    private void runMode(String token, String mode, ResponseDefinitionBuilder aiResponse) throws Exception {
        failWith(aiResponse);
        long ticketsBefore = ticketRepository.count();
        long start = System.nanoTime();

        List<Submission> submissions = submitAtTheSameTime(token, COMMENTS_PER_MODE);
        Map<Long, String> statuses = waitForFinalStatuses(token,
                submissions.stream().map(Submission::id).toList(), MAX_TIME_TO_FINAL_STATUS);
        Duration timeToFinal = Duration.ofNanos(System.nanoTime() - start);

        long maxSubmitMs = submissions.stream().mapToLong(Submission::millis).max().orElseThrow();
        String statusSummary = statuses.values().stream()
                .collect(Collectors.groupingBy(Function.identity(), Collectors.counting())).toString();
        long ticketsCreated = ticketRepository.count() - ticketsBefore;
        reportRows.add("| %s | %d | %.1f | %s | %d |".formatted(
                mode, maxSubmitMs, timeToFinal.toMillis() / 1000.0, statusSummary, ticketsCreated));

        assertThat(submissions).as(mode + ": every comment saved and answered with PENDING")
                .allSatisfy(s -> assertThat(s.status()).isEqualTo("PENDING"));
        assertThat(maxSubmitMs).as(mode + ": slowest submission (ms)").isLessThan(MAX_SUBMIT_TIME.toMillis());
        assertThat(statuses.values()).as(mode + ": final statuses").containsOnly("FAILED").hasSize(COMMENTS_PER_MODE);
        assertThat(timeToFinal).as(mode + ": time until all comments are final").isLessThan(MAX_TIME_TO_FINAL_STATUS);
        assertThat(ticketsCreated).as(mode + ": tickets created").isZero();
    }

    private void failWith(ResponseDefinitionBuilder aiResponse) {
        aiService.resetAll();
        aiService.stubFor(post(anyUrl()).willReturn(aiResponse));
    }

    private List<Submission> submitAtTheSameTime(String token, int count) throws Exception {
        ExecutorService pool = Executors.newFixedThreadPool(count);
        try {
            CountDownLatch start = new CountDownLatch(1);
            List<Future<Submission>> futures = new ArrayList<>();
            for (int i = 1; i <= count; i++) {
                String text = "Cannot reset my password, attempt " + i;
                futures.add(pool.submit(() -> {
                    start.await();
                    return submit(token, text);
                }));
            }
            start.countDown();
            List<Submission> result = new ArrayList<>();
            for (Future<Submission> future : futures) {
                result.add(future.get(30, TimeUnit.SECONDS));
            }
            return result;
        } finally {
            pool.shutdownNow();
        }
    }

    private Submission submit(String token, String text) throws IOException, InterruptedException {
        long start = System.nanoTime();
        HttpResponse<String> response = http.send(HttpRequest.newBuilder(url("/comments"))
                        .header("Authorization", "Bearer " + token)
                        .header("Content-Type", "application/json")
                        .POST(HttpRequest.BodyPublishers.ofString("{\"text\": \"" + text + "\"}"))
                        .build(),
                HttpResponse.BodyHandlers.ofString());
        long millis = Duration.ofNanos(System.nanoTime() - start).toMillis();
        assertThat(response.statusCode()).isEqualTo(202);
        return new Submission(((Number) JsonPath.read(response.body(), "$.id")).longValue(),
                JsonPath.read(response.body(), "$.triageStatus"), millis);
    }

    /** Polls the comments until none is PENDING or the time limit is reached. Returns the last seen statuses. */
    private Map<Long, String> waitForFinalStatuses(String token, List<Long> ids, Duration limit) throws Exception {
        long deadline = System.nanoTime() + limit.toNanos();
        Map<Long, String> statuses = new ConcurrentHashMap<>();
        while (true) {
            for (Long id : ids) {
                HttpResponse<String> response = http.send(HttpRequest.newBuilder(url("/comments/" + id))
                        .header("Authorization", "Bearer " + token).GET().build(), HttpResponse.BodyHandlers.ofString());
                statuses.put(id, JsonPath.read(response.body(), "$.triageStatus"));
            }
            if (!statuses.containsValue("PENDING")) {
                return statuses;
            }
            if (System.nanoTime() > deadline) {
                printTriageThreads();
                return statuses;
            }
            Thread.sleep(250);
        }
    }

    /** Diagnostics when comments stay PENDING: where are the triage threads waiting? */
    private static void printTriageThreads() {
        Thread.getAllStackTraces().forEach((thread, stack) -> {
            if (thread.getName().startsWith("triage-")) {
                System.out.println("THREAD " + thread.getName() + " " + thread.getState());
                for (int i = 0; i < Math.min(stack.length, 25); i++) {
                    System.out.println("    at " + stack[i]);
                }
            }
        });
    }

    private String login(String email) throws IOException, InterruptedException {
        HttpResponse<String> response = http.send(HttpRequest.newBuilder(url("/auth/login"))
                        .header("Content-Type", "application/json")
                        .POST(HttpRequest.BodyPublishers.ofString(
                                "{\"email\": \"" + email + "\", \"password\": \"demo1234\"}"))
                        .build(),
                HttpResponse.BodyHandlers.ofString());
        return JsonPath.read(response.body(), "$.accessToken");
    }

    private URI url(String path) {
        return URI.create("http://localhost:" + port + path);
    }

    private static String chatAnswer(String content) {
        String escaped = content.replace("\\", "\\\\").replace("\"", "\\\"").replace("\n", "\\n");
        return "{\"choices\": [{\"message\": {\"role\": \"assistant\", \"content\": \"" + escaped + "\"}}]}";
    }

    private void writeReport(long ticketsCreatedDuringOutage) throws IOException {
        String report = """
                # Reliability test results

                Conditions: %d comments submitted at the same time per mode, AI client timeouts 5 s (connect) / 30 s (read),
                triage thread pool of %d threads. Targets: each submission < %d ms, all comments final within %d s,
                no tickets during the outage, recovery without restart.

                | Mode | Slowest submission (ms) | Time until all final (s) | Final statuses | Tickets created |
                |---|---|---|---|---|
                %s

                Tickets created during the outage: %d
                """.formatted(COMMENTS_PER_MODE, triageThreads,
                MAX_SUBMIT_TIME.toMillis(), MAX_TIME_TO_FINAL_STATUS.toSeconds(),
                String.join("\n", reportRows), ticketsCreatedDuringOutage);
        Path file = Path.of("target", "reliability-report.md");
        Files.createDirectories(file.getParent());
        Files.writeString(file, report);
        System.out.println(report);
    }

    private record Submission(long id, String status, long millis) {
    }
}
