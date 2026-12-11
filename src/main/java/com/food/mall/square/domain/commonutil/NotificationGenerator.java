package com.food.mall.square.domain.commonutil;

import com.food.mall.square.domain.exception.InvalidUserException;
import com.food.mall.square.domain.model.UserModel;
import com.food.mall.square.domain.spi.webclient.INotificationWebClientPort;
import com.food.mall.square.domain.spi.webclient.IUserWebClientPort;

import java.security.SecureRandom;

public class NotificationGenerator {

    private static final String CLIENT_NOT_FOUND_MESSAGE = "El cliente del pedido no existe";
    // 4 digits: from 0000 to 9999
    private static final int PIN_BOUND = 10_000;
    private static final String PIN_FORMAT = "%04d";

    private final IUserWebClientPort userClient;
    private final INotificationWebClientPort notificationClient;
    private final SecureRandom random;

    public NotificationGenerator(IUserWebClientPort userClient,
                                 INotificationWebClientPort notificationClient,
                                 SecureRandom random) {
        this.userClient = userClient;
        this.notificationClient = notificationClient;
        this.random = random;
    }

    // Security code the client shows to pick up the order; leading zeros are kept
    public String generatePin() {
        return PIN_FORMAT.formatted(random.nextInt(PIN_BOUND));
    }

    // If the SMS fails the exception propagates, so the caller can stop its flow
    public void sendNotification(Long clientId, String pin) {
        String phoneNumber = getClientPhoneNumber(clientId);
        notificationClient.sendNotification(phoneNumber, pin);
    }

    // The phone number is used as it comes from the users service, without validation
    private String getClientPhoneNumber(Long clientId) {
        return userClient.getUserById(clientId)
                .map(UserModel::getPhoneNumber)
                .orElseThrow(() -> new InvalidUserException(CLIENT_NOT_FOUND_MESSAGE));
    }
}
