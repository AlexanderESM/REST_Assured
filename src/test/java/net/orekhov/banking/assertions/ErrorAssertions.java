package net.orekhov.banking.assertions;

import io.qameta.allure.Step;
import net.orekhov.banking.model.response.ErrorResponse;
import org.assertj.core.api.SoftAssertions;

public final class ErrorAssertions {

    private final ErrorResponse error;

    private ErrorAssertions(ErrorResponse error) {
        this.error = error;
    }

    public static ErrorAssertions assertError(ErrorResponse error) {
        return new ErrorAssertions(error);
    }

    @Step("Validate error contract: status={expectedStatus}, error={expectedError}")
    public ErrorAssertions hasStatus(int expectedStatus) {
        SoftAssertions.assertSoftly(soft -> {
            soft.assertThat(error.getStatus()).as("HTTP status").isEqualTo(expectedStatus);
            soft.assertThat(error.getPath()).as("Error path").isNotBlank();
            soft.assertThat(error.getTimestamp()).as("Error timestamp").isNotBlank();
        });
        return this;
    }

    public ErrorAssertions hasError(String expectedError) {
        org.assertj.core.api.Assertions.assertThat(error.getError())
                .as("Error type").isEqualTo(expectedError);
        return this;
    }

    public ErrorAssertions messageContains(String substring) {
        org.assertj.core.api.Assertions.assertThat(error.getMessage())
                .as("Error message").contains(substring);
        return this;
    }

    @Step("Validate full error: status={status}, error={errorType}, message contains '{messageSubstring}'")
    public ErrorAssertions hasFullContract(int status, String errorType, String messageSubstring) {
        return hasStatus(status).hasError(errorType).messageContains(messageSubstring);
    }
}
