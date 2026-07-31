package com.example.libraryhtn;

import com.example.libraryhtn.support.PostgresTestcontainersConfiguration;
import com.jayway.jsonpath.JsonPath;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.TestPropertySource;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.HttpServerErrorException;
import org.springframework.web.client.RestClient;

import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/**
 * Characterization tests for current book API behaviour (issue #9).
 * Asserts behaviour as-is, including HTTP 500 for domain exceptions (no ControllerAdvice yet).
 */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@Import(PostgresTestcontainersConfiguration.class)
@TestPropertySource(properties = "spring.docker.compose.enabled=false")
class BookApiCharacterizationIT {

    @LocalServerPort
    private int port;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    private RestClient client;

    @BeforeEach
    void setUp() {
        client = RestClient.builder()
                .baseUrl("http://localhost:" + port)
                .build();
        jdbcTemplate.update("delete from book");
    }

    @Test
    void createGetAllAndGetById_roundTripTagsAsCommaSeparatedString() {
        ResponseEntity<String> created = client.post()
                .uri("/api/v1/book")
                .contentType(MediaType.APPLICATION_JSON)
                .body("""
                        {
                          "id": null,
                          "title": "Мастер и Маргарита",
                          "creator": "Булгаков",
                          "tags": "классика, роман",
                          "isRead": false,
                          "format": "physical",
                          "impressions": null
                        }
                        """)
                .retrieve()
                .toEntity(String.class);

        assertThat(created.getStatusCode().value()).isEqualTo(200);
        String id = JsonPath.read(created.getBody(), "$.id");
        assertThat(JsonPath.<String>read(created.getBody(), "$.tags")).isEqualTo("классика, роман");
        assertThat(JsonPath.<String>read(created.getBody(), "$.format")).isEqualTo("physical");

        String byId = client.get()
                .uri("/api/v1/book/{id}", id)
                .retrieve()
                .body(String.class);
        assertThat(JsonPath.<String>read(byId, "$.tags")).isEqualTo("классика, роман");

        String all = client.get()
                .uri("/api/v1/book/all")
                .retrieve()
                .body(String.class);
        assertThat(JsonPath.<List<?>>read(all, "$")).hasSize(1);
        assertThat(JsonPath.<String>read(all, "$[0].tags")).isEqualTo("классика, роман");
    }

    @Test
    void create_allowsNullAndEmptyTags() {
        String nullTags = client.post()
                .uri("/api/v1/book")
                .contentType(MediaType.APPLICATION_JSON)
                .body("""
                        {
                          "title": "Book null tags",
                          "creator": "Author",
                          "tags": null,
                          "isRead": true,
                          "format": "ebook"
                        }
                        """)
                .retrieve()
                .body(String.class);
        assertThat(JsonPath.<Object>read(nullTags, "$.tags")).isNull();

        String emptyTags = client.post()
                .uri("/api/v1/book")
                .contentType(MediaType.APPLICATION_JSON)
                .body("""
                        {
                          "title": "Book empty tags",
                          "creator": "Author",
                          "tags": "",
                          "isRead": false,
                          "format": "audio"
                        }
                        """)
                .retrieve()
                .body(String.class);
        assertThat(JsonPath.<String>read(emptyTags, "$.tags")).isEmpty();
    }

    @Test
    void patch_updatesOnlyTagsWhenOtherFieldsNull() {
        String id = createBook("Title", "Creator", "old-tag", false, "physical");

        String patched = client.patch()
                .uri("/api/v1/book")
                .contentType(MediaType.APPLICATION_JSON)
                .body("""
                        {
                          "id": "%s",
                          "title": null,
                          "creator": null,
                          "tags": "new-tag",
                          "isRead": null,
                          "format": null,
                          "impressions": null
                        }
                        """.formatted(id))
                .retrieve()
                .body(String.class);

        assertThat(JsonPath.<String>read(patched, "$.title")).isEqualTo("Title");
        assertThat(JsonPath.<String>read(patched, "$.creator")).isEqualTo("Creator");
        assertThat(JsonPath.<String>read(patched, "$.tags")).isEqualTo("new-tag");
        assertThat(JsonPath.<Boolean>read(patched, "$.isRead")).isFalse();
        assertThat(JsonPath.<String>read(patched, "$.format")).isEqualTo("physical");
    }

    @Test
    void delete_removesBook_andSubsequentGetReturns500() {
        String id = createBook("To delete", "Author", "tag", true, "borrowed");

        ResponseEntity<Void> deleted = client.delete()
                .uri("/api/v1/book/{id}", id)
                .retrieve()
                .toBodilessEntity();
        assertThat(deleted.getStatusCode().value()).isEqualTo(200);

        assertThatThrownBy(() -> client.get()
                .uri("/api/v1/book/{id}", id)
                .retrieve()
                .toBodilessEntity())
                .isInstanceOf(HttpServerErrorException.InternalServerError.class);
    }

    @Test
    void hardFilter_byTagsSubstring() {
        createBook("A", "X", "классика, роман", false, "physical");
        createBook("B", "Y", "фантастика", true, "ebook");

        String filtered = client.post()
                .uri("/api/v1/book/filter")
                .contentType(MediaType.APPLICATION_JSON)
                .body("""
                        {
                          "bookFilter": {
                            "title": null,
                            "creator": null,
                            "tags": "роман",
                            "isRead": null,
                            "format": null,
                            "impressions": null
                          }
                        }
                        """)
                .retrieve()
                .body(String.class);

        assertThat(JsonPath.<List<?>>read(filtered, "$")).hasSize(1);
        assertThat(JsonPath.<String>read(filtered, "$[0].title")).isEqualTo("A");
        assertThat(JsonPath.<String>read(filtered, "$[0].tags")).isEqualTo("классика, роман");
    }

    @Test
    void softFilter_matchesSubstringInTags() {
        createBook("A", "X", "классика, роман", false, "physical");
        createBook("B", "Y", "другое", true, "ebook");

        String filtered = client.get()
                .uri(uriBuilder -> uriBuilder.path("/api/v1/book/filter")
                        .queryParam("request", "роман")
                        .build())
                .retrieve()
                .body(String.class);

        assertThat(JsonPath.<List<?>>read(filtered, "$")).hasSize(1);
        assertThat(JsonPath.<String>read(filtered, "$[0].title")).isEqualTo("A");
    }

    @Test
    void getById_nonexistentUuid_returns500() {
        assertThatThrownBy(() -> client.get()
                .uri("/api/v1/book/{id}", UUID.randomUUID())
                .retrieve()
                .toBodilessEntity())
                .isInstanceOf(HttpServerErrorException.InternalServerError.class);
    }

    @Test
    void getById_invalidUuid_returns500() {
        assertThatThrownBy(() -> client.get()
                .uri("/api/v1/book/{id}", "not-a-uuid")
                .retrieve()
                .toBodilessEntity())
                .isInstanceOf(HttpServerErrorException.InternalServerError.class);
    }

    @Test
    void delete_nonexistentUuid_returns500() {
        assertThatThrownBy(() -> client.delete()
                .uri("/api/v1/book/{id}", UUID.randomUUID())
                .retrieve()
                .toBodilessEntity())
                .isInstanceOf(HttpServerErrorException.InternalServerError.class);
    }

    @Test
    void create_missingTitle_returns500() {
        assertThatThrownBy(() -> client.post()
                .uri("/api/v1/book")
                .contentType(MediaType.APPLICATION_JSON)
                .body("""
                        {
                          "title": null,
                          "creator": "Author",
                          "tags": "t",
                          "isRead": false,
                          "format": "physical"
                        }
                        """)
                .retrieve()
                .toBodilessEntity())
                .isInstanceOf(HttpServerErrorException.InternalServerError.class);
    }

    @Test
    void patch_allFieldsEmpty_returns500() {
        String id = createBook("T", "C", "tag", false, "physical");

        assertThatThrownBy(() -> client.patch()
                .uri("/api/v1/book")
                .contentType(MediaType.APPLICATION_JSON)
                .body("""
                        {
                          "id": "%s",
                          "title": null,
                          "creator": null,
                          "tags": null,
                          "isRead": null,
                          "format": null,
                          "impressions": null
                        }
                        """.formatted(id))
                .retrieve()
                .toBodilessEntity())
                .isInstanceOf(HttpServerErrorException.InternalServerError.class);
    }

    @Test
    void hardFilter_blankFilter_returns500() {
        assertThatThrownBy(() -> client.post()
                .uri("/api/v1/book/filter")
                .contentType(MediaType.APPLICATION_JSON)
                .body("""
                        {
                          "bookFilter": {
                            "title": null,
                            "creator": null,
                            "tags": null,
                            "isRead": null,
                            "format": null,
                            "impressions": null
                          }
                        }
                        """)
                .retrieve()
                .toBodilessEntity())
                .isInstanceOf(HttpServerErrorException.InternalServerError.class);
    }

    @Test
    void softFilter_missingRequestParam_returns400() {
        assertThatThrownBy(() -> client.get()
                .uri("/api/v1/book/filter")
                .retrieve()
                .toBodilessEntity())
                .isInstanceOf(HttpClientErrorException.BadRequest.class);
    }

    private String createBook(String title, String creator, String tags, boolean isRead, String format) {
        String body = """
                {
                  "title": "%s",
                  "creator": "%s",
                  "tags": "%s",
                  "isRead": %s,
                  "format": "%s"
                }
                """.formatted(title, creator, tags, isRead, format);

        String response = client.post()
                .uri("/api/v1/book")
                .contentType(MediaType.APPLICATION_JSON)
                .body(body)
                .retrieve()
                .body(String.class);

        return JsonPath.read(response, "$.id");
    }
}
