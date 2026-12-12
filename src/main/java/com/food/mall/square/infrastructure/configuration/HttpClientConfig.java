package com.food.mall.square.infrastructure.configuration;

import com.food.mall.square.infrastructure.out.webclient.http.INotificationHttpClient;
import com.food.mall.square.infrastructure.out.webclient.http.ITraceHttpClient;
import com.food.mall.square.infrastructure.out.webclient.http.IUserHttpClient;
import io.netty.channel.ChannelOption;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.client.reactive.ReactorClientHttpConnector;
import org.springframework.security.oauth2.server.resource.web.reactive.function.client.ServletBearerExchangeFilterFunction;
import org.springframework.web.reactive.function.client.WebClient;
import org.springframework.web.reactive.function.client.support.WebClientAdapter;
import org.springframework.web.service.invoker.HttpServiceProxyFactory;
import reactor.netty.http.client.HttpClient;

import java.time.Duration;

@Configuration
public class HttpClientConfig {

    // shared by every client: users, messages and traceability
    private final Duration connectTimeout;
    private final Duration readTimeout;

    public HttpClientConfig(@Value("${clients.connect-timeout}") Duration connectTimeout,
                            @Value("${clients.read-timeout}") Duration readTimeout) {
        this.connectTimeout = connectTimeout;
        this.readTimeout = readTimeout;
    }

    @Bean
    public IUserHttpClient userClient(WebClient.Builder builder,
                                      @Value("${clients.users.base-url}") String baseUrl) {
        WebClient webClient = createWebClientWithBearerFromToken(builder, baseUrl);
        return createClient(webClient, IUserHttpClient.class);
    }

    @Bean
    public INotificationHttpClient notificationClient(WebClient.Builder builder,
                                                      @Value("${clients.messages.base-url}") String baseUrl) {
        WebClient webClient = createWebClientWithBearerFromToken(builder, baseUrl);
        return createClient(webClient, INotificationHttpClient.class);
    }

    @Bean
    public ITraceHttpClient traceClient(WebClient.Builder builder,
                                        @Value("${clients.traceability.base-url}") String baseUrl) {
        WebClient webClient = createWebClientWithBearerFromToken(builder, baseUrl);
        return createClient(webClient, ITraceHttpClient.class);
    }

    private WebClient createWebClientWithBearerFromToken(WebClient.Builder builder, String baseUrl) {
        return builder.baseUrl(baseUrl)
                .clientConnector(createConnectorWithTimeouts())
                // forwards the caller's bearer token, because every downstream service requires authentication
                .filter(new ServletBearerExchangeFilterFunction())
                .build();
    }

    // connect timeout: time to open the connection; response timeout: time to wait for the answer
    private ReactorClientHttpConnector createConnectorWithTimeouts() {
        HttpClient httpClient = HttpClient.create()
                .option(ChannelOption.CONNECT_TIMEOUT_MILLIS, (int) connectTimeout.toMillis())
                .responseTimeout(readTimeout);
        return new ReactorClientHttpConnector(httpClient);
    }

    private static <T> T createClient(WebClient webClient, Class<T> clientType) {
        HttpServiceProxyFactory factory = HttpServiceProxyFactory
                .builderFor(WebClientAdapter.create(webClient))
                .build();
        return factory.createClient(clientType);
    }
}