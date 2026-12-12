package com.food.mall.square.infrastructure.out.webclient.adapter;

import com.food.mall.square.domain.model.TraceModel;
import com.food.mall.square.domain.model.builder.TraceModelTestBuilder;
import com.food.mall.square.infrastructure.out.webclient.dto.request.TraceClientRequestDto;
import com.food.mall.square.infrastructure.out.webclient.http.ITraceHttpClient;
import com.food.mall.square.infrastructure.out.webclient.mapper.ITraceClientMapper;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;
import org.mapstruct.factory.Mappers;
import org.mockito.ArgumentCaptor;
import org.mockito.Captor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.Spy;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.web.reactive.function.client.WebClientRequestException;
import org.springframework.web.reactive.function.client.WebClientResponseException;

import java.net.ConnectException;
import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.util.stream.Stream;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.verify;

@ExtendWith(MockitoExtension.class)
class TraceHttpClientAdapterTest {

    private static final URI TRACES_URI = URI.create("http://localhost:8084/api/v1/traces");

    // real mapper: the test checks the request that actually leaves the service
    @Spy
    private ITraceClientMapper traceMapper = Mappers.getMapper(ITraceClientMapper.class);
    @Mock
    private ITraceHttpClient traceClient;
    @InjectMocks
    private TraceHttpClientAdapter traceHttpClientAdapter;

    @Captor
    private ArgumentCaptor<TraceClientRequestDto> requestCaptor;

    private final TraceModel trace = TraceModelTestBuilder.aDeliveredTrace().build();

    @Test
    void sendTraceShouldSendTheMappedTraceToTheTraceabilityService() {
        traceHttpClientAdapter.sendTrace(trace);

        verify(traceMapper).toRequest(trace);
        verify(traceClient).sendTrace(requestCaptor.capture());
        assertThat(requestCaptor.getValue()).usingRecursiveComparison()
                .isEqualTo(Mappers.getMapper(ITraceClientMapper.class).toRequest(
                        TraceModelTestBuilder.aDeliveredTrace().build()));
    }

    // the status change already happened: a failed trace is only logged
    @ParameterizedTest
    @MethodSource("traceabilityFailures")
    void sendTraceShouldNotThrowWhenTheTraceabilityServiceFails(RuntimeException failure) {
        doThrow(failure).when(traceClient).sendTrace(any(TraceClientRequestDto.class));

        assertDoesNotThrow(() -> traceHttpClientAdapter.sendTrace(trace));
    }

    static Stream<RuntimeException> traceabilityFailures() {
        return Stream.of(
                errorResponse(HttpStatus.UNAUTHORIZED),
                errorResponse(HttpStatus.BAD_REQUEST),
                errorResponse(HttpStatus.SERVICE_UNAVAILABLE),
                // service down or timeout
                new WebClientRequestException(new ConnectException("Connection refused"),
                        HttpMethod.POST, TRACES_URI, new HttpHeaders()),
                new IllegalStateException("unexpected"));
    }

    private static WebClientResponseException errorResponse(HttpStatus status) {
        return WebClientResponseException.create(status.value(), status.getReasonPhrase(),
                new HttpHeaders(), new byte[0], StandardCharsets.UTF_8);
    }
}
