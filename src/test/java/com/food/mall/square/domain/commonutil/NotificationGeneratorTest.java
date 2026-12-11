package com.food.mall.square.domain.commonutil;

import com.food.mall.square.domain.exception.InvalidUserException;
import com.food.mall.square.domain.model.UserModel;
import com.food.mall.square.domain.model.builder.UserModelTestBuilder;
import com.food.mall.square.domain.spi.webclient.INotificationWebClientPort;
import com.food.mall.square.domain.spi.webclient.IUserWebClientPort;
import org.junit.jupiter.api.RepeatedTest;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.mockito.ArgumentCaptor;
import org.mockito.Captor;
import org.mockito.InOrder;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.security.SecureRandom;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.inOrder;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class NotificationGeneratorTest {

    private static final Long CLIENT_ID = 3L;
    private static final String PIN = "0427";
    private static final String PHONE_NUMBER = "+573005698325";
    private static final String CLIENT_NOT_FOUND_MESSAGE = "El cliente del pedido no existe";
    // the PIN is a random number from 0 to 9999
    private static final int PIN_BOUND = 10_000;
    private static final String FOUR_DIGITS = "\\d{4}";

    @Mock
    private IUserWebClientPort userClient;
    @Mock
    private INotificationWebClientPort notificationClient;
    @Mock
    private SecureRandom random;
    @InjectMocks
    private NotificationGenerator notificationGenerator;

    @Captor
    private ArgumentCaptor<String> phoneNumberCaptor;
    @Captor
    private ArgumentCaptor<String> pinCaptor;

    // ---------- Generate PIN ----------

    @ParameterizedTest
    @CsvSource({
            "0, 0000",
            "5, 0005",
            "427, 0427",
            "9999, 9999"
    })
    void generatePinShouldReturnFourDigitsKeepingLeadingZeros(int randomNumber, String expectedPin) {
        when(random.nextInt(PIN_BOUND)).thenReturn(randomNumber);

        assertEquals(expectedPin, notificationGenerator.generatePin());
    }

    @RepeatedTest(5)
    void generatePinWithARealSecureRandomShouldAlwaysReturnFourDigits() {
        NotificationGenerator realGenerator = new NotificationGenerator(userClient, notificationClient, new SecureRandom());

        String pin = realGenerator.generatePin();

        assertTrue(pin.matches(FOUR_DIGITS), () -> "PIN with an invalid format: " + pin);
    }

    // ---------- Send notification ----------

    @Test
    void sendNotificationShouldSendThePinToThePhoneNumberOfTheClient() {
        givenClientWithPhoneNumber();

        notificationGenerator.sendNotification(CLIENT_ID, PIN);

        InOrder order = inOrder(userClient, notificationClient);
        order.verify(userClient).getUserById(CLIENT_ID);
        order.verify(notificationClient).sendNotification(phoneNumberCaptor.capture(), pinCaptor.capture());
        assertEquals(PHONE_NUMBER, phoneNumberCaptor.getValue());
        assertEquals(PIN, pinCaptor.getValue());
    }

    @Test
    void sendNotificationShouldThrowInvalidUserExceptionWhenClientDoesNotExist() {
        when(userClient.getUserById(CLIENT_ID)).thenReturn(Optional.empty());

        InvalidUserException exception = assertThrows(InvalidUserException.class,
                () -> notificationGenerator.sendNotification(CLIENT_ID, PIN));

        assertEquals(CLIENT_NOT_FOUND_MESSAGE, exception.getMessage());
        verifyNoInteractions(notificationClient);
    }

    @Test
    void sendNotificationShouldPropagateExceptionWhenUsersServiceFails() {
        RuntimeException usersDown = new RuntimeException("users service down");
        when(userClient.getUserById(CLIENT_ID)).thenThrow(usersDown);

        RuntimeException thrown = assertThrows(RuntimeException.class,
                () -> notificationGenerator.sendNotification(CLIENT_ID, PIN));

        assertSame(usersDown, thrown);
        verifyNoInteractions(notificationClient);
    }

    @Test
    void sendNotificationShouldPropagateExceptionWhenTheSmsCannotBeSent() {
        givenClientWithPhoneNumber();
        RuntimeException smsFailed = new RuntimeException("sms not sent");
        doThrow(smsFailed).when(notificationClient).sendNotification(anyString(), anyString());

        RuntimeException thrown = assertThrows(RuntimeException.class,
                () -> notificationGenerator.sendNotification(CLIENT_ID, PIN));

        // the caller relies on this exception to avoid marking the order as ready
        assertSame(smsFailed, thrown);
    }

    // ---------- Helpers ----------

    private void givenClientWithPhoneNumber() {
        UserModel client = UserModelTestBuilder.aClient().withId(CLIENT_ID).withPhoneNumber(PHONE_NUMBER).build();
        when(userClient.getUserById(CLIENT_ID)).thenReturn(Optional.of(client));
    }
}
