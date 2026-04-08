package net.orekhov.banking.tests.positive;

import io.qameta.allure.Epic;
import io.qameta.allure.Feature;
import net.orekhov.banking.base.BaseTest;
import net.orekhov.banking.client.UserClient;
import net.orekhov.banking.model.response.UserResponse;
import net.orekhov.banking.utils.TestDataGenerator;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import static io.restassured.module.jsv.JsonSchemaValidator.matchesJsonSchemaInClasspath;
import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.*;

@Tag("positive")
@Epic("Banking API")
@Feature("Users")
@DisplayName("User API — Positive")
class UserApiTest extends BaseTest {

    @Test
    @DisplayName("POST /users — create user, validate schema and fields")
    void shouldCreateUser() {
        var request = TestDataGenerator.randomUser();

        UserClient.create(request)
                .statusCode(201)
                .body(matchesJsonSchemaInClasspath("schemas/user-schema.json"))
                .body("name", equalTo(request.getName()))
                .body("email", equalTo(request.getEmail()))
                .body("id", notNullValue());
    }

    @Test
    @DisplayName("GET /users/{id} — get existing user")
    void shouldGetUserById() {
        UserResponse created = UserClient.createAndExtract(TestDataGenerator.randomUser());

        UserResponse fetched = UserClient.getById(created.getId())
                .statusCode(200)
                .extract().as(UserResponse.class);

        assertThat(fetched)
                .usingRecursiveComparison()
                .isEqualTo(created);
    }
}
