package com.food.mall.square.infrastructure.out.webclient.dto.builder;

import com.food.mall.square.domain.model.Role;
import com.food.mall.square.infrastructure.out.webclient.dto.UserClientResponseDto;

import java.time.LocalDate;

public class UserClientResponseDtoTestBuilder {

    private Long id = 2L;
    private String name = "Ana";
    private String lastName = "Gómez";
    private String documentId = "1036654321";
    private String phoneNumber = "+573005698325";
    private LocalDate birthday = LocalDate.of(1995, 8, 20);
    private String email = "ana.gomez@mail.com";
    private String role = Role.OWNER.getKey();

    private UserClientResponseDtoTestBuilder() {
    }

    public static UserClientResponseDtoTestBuilder aUser() {
        return new UserClientResponseDtoTestBuilder();
    }

    public static UserClientResponseDtoTestBuilder anOwner() {
        return aUser();
    }

    public static UserClientResponseDtoTestBuilder anEmployee() {
        return aUser()
                .withRole(Role.EMPLOYEE.getKey());
    }

    public static UserClientResponseDtoTestBuilder aClient() {
        return aUser()
                .withRole(Role.CLIENT.getKey());
    }

    public static UserClientResponseDtoTestBuilder anAdministrator() {
        return aUser()
                .withRole(Role.ADMINISTRATOR.getKey());
    }

    public UserClientResponseDtoTestBuilder withId(Long id) {
        this.id = id;
        return this;
    }

    public UserClientResponseDtoTestBuilder withName(String name) {
        this.name = name;
        return this;
    }

    public UserClientResponseDtoTestBuilder withLastName(String lastName) {
        this.lastName = lastName;
        return this;
    }

    public UserClientResponseDtoTestBuilder withDocumentId(String documentId) {
        this.documentId = documentId;
        return this;
    }

    public UserClientResponseDtoTestBuilder withPhoneNumber(String phoneNumber) {
        this.phoneNumber = phoneNumber;
        return this;
    }

    public UserClientResponseDtoTestBuilder withBirthday(LocalDate birthday) {
        this.birthday = birthday;
        return this;
    }

    public UserClientResponseDtoTestBuilder withEmail(String email) {
        this.email = email;
        return this;
    }

    public UserClientResponseDtoTestBuilder withRole(String role) {
        this.role = role;
        return this;
    }

    public UserClientResponseDto build() {
        return new UserClientResponseDto(
                id,
                name,
                lastName,
                documentId,
                phoneNumber,
                birthday,
                email,
                role
        );
    }
}
