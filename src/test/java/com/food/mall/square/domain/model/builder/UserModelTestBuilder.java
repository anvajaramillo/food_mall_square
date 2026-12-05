package com.food.mall.square.domain.model.builder;

import com.food.mall.square.domain.model.Role;
import com.food.mall.square.domain.model.UserModel;

import java.time.LocalDate;

public class UserModelTestBuilder {

    private Long id = 2L;
    private String name = "Ana";
    private String lastName = "Gómez";
    private String documentId = "1036654321";
    private String phoneNumber = "+573005698325";
    private LocalDate birthday = LocalDate.of(1995, 8, 20);
    private String email = "ana.gomez@mail.com";
    private Role role = Role.OWNER;

    private UserModelTestBuilder() {
    }

    public static UserModelTestBuilder aUser() {
        return new UserModelTestBuilder();
    }

    public static UserModelTestBuilder anOwner() {
        return aUser();
    }

    public static UserModelTestBuilder anEmployee() {
        return aUser()
                .withRole(Role.EMPLOYEE);
    }

    public static UserModelTestBuilder aClient() {
        return aUser()
                .withRole(Role.CLIENT);
    }

    public static UserModelTestBuilder anAdministrator() {
        return aUser()
                .withRole(Role.ADMINISTRATOR);
    }

    public UserModelTestBuilder withId(Long id) {
        this.id = id;
        return this;
    }

    public UserModelTestBuilder withName(String name) {
        this.name = name;
        return this;
    }

    public UserModelTestBuilder withLastName(String lastName) {
        this.lastName = lastName;
        return this;
    }

    public UserModelTestBuilder withDocumentId(String documentId) {
        this.documentId = documentId;
        return this;
    }

    public UserModelTestBuilder withPhoneNumber(String phoneNumber) {
        this.phoneNumber = phoneNumber;
        return this;
    }

    public UserModelTestBuilder withBirthday(LocalDate birthday) {
        this.birthday = birthday;
        return this;
    }

    public UserModelTestBuilder withEmail(String email) {
        this.email = email;
        return this;
    }

    public UserModelTestBuilder withRole(Role role) {
        this.role = role;
        return this;
    }

    public UserModel build() {
        return UserModel.builder()
                .id(id)
                .name(name)
                .lastName(lastName)
                .documentId(documentId)
                .phoneNumber(phoneNumber)
                .birthday(birthday)
                .email(email)
                .role(role)
                .build();
    }
}
