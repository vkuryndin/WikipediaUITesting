package org.wikipedia.testing.api;

import io.qameta.allure.Allure;
import io.restassured.config.RestAssuredConfig;
import io.restassured.response.Response;
import io.restassured.http.ContentType;
import io.restassured.response.ValidatableResponse;
import org.wikipedia.testing.config.TestConfig;

import java.time.Duration;
import java.util.Map;

import static io.restassured.RestAssured.given;
import static io.restassured.config.HttpClientConfig.httpClientConfig;
import static org.hamcrest.Matchers.nullValue;

public final class WikipediaApiClient {

    private static final String API_PATH = "/w/api.php";
    private final String baseUrl = TestConfig.getHttpOrigin("api.base.url");
    private final String userAgent = TestConfig.get("api.user.agent");
    private final Duration timeout = Duration.ofSeconds(
            TestConfig.getPositiveInt("api.timeout.seconds"));

    private final RestAssuredConfig config = RestAssuredConfig.config()
            .httpClient(httpClientConfig()
                    .connectTimeout(timeout)
                    .readTimeout(timeout));

    public ValidatableResponse query(Map<String, ?> parameters) {
        return Allure.step("Query MediaWiki Action API", () -> given()
                .config(config)
                .baseUri(baseUrl)
                .header("User-Agent", userAgent)
                .accept(ContentType.JSON)
                .queryParam("action", "query")
                .queryParam("format", "json")
                .queryParam("formatversion", 2)
                .queryParams(parameters)
                .filter((request, responseSpec, context) -> {
                    Allure.attachment("HTTP request", request.getMethod() + " " + request.getURI());
                    Response response = context.next(request, responseSpec);
                    Allure.attachment("HTTP status", response.getStatusLine());
                    String contentType = response.getContentType();
                    String attachmentType = contentType != null && contentType.contains("application/json")
                            ? "application/json" : "text/plain";
                    Allure.attachment("HTTP response", attachmentType, response.asString());
                    return response;
                })
                .when()
                .get(API_PATH)
                .then()
                .log().ifValidationFails()
                .statusCode(200)
                .contentType(ContentType.JSON)
                .body("error", nullValue()));
    }
}
