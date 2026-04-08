package net.orekhov.banking.utils.builder;

import net.orekhov.banking.model.request.CreateUserRequest;

import java.util.UUID;

public final class UserRequestBuilder {

    private String name = "user_" + UUID.randomUUID().toString().substring(0, 8);
    private String email = name + "@test.com";

    private UserRequestBuilder() {}

    public static UserRequestBuilder aUser() {
        return new UserRequestBuilder();
    }

    public UserRequestBuilder withName(String name) {
        this.name = name;
        this.email = name + "@test.com";
        return this;
    }

    public UserRequestBuilder withEmail(String email) {
        this.email = email;
        return this;
    }

    public CreateUserRequest build() {
        return CreateUserRequest.builder().name(name).email(email).build();
    }
}
