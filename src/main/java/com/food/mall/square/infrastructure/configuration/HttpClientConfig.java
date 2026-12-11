package com.food.mall.square.infrastructure.configuration;

import com.food.mall.square.infrastructure.out.webclient.http.INotificationHttpClient;
import com.food.mall.square.infrastructure.out.webclient.http.IUserHttpClient;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.oauth2.server.resource.web.reactive.function.client.ServletBearerExchangeFilterFunction;
import org.springframework.web.reactive.function.client.WebClient;
import org.springframework.web.reactive.function.client.support.WebClientAdapter;
import org.springframework.web.service.invoker.HttpServiceProxyFactory;

@Configuration
public class HttpClientConfig {

    @Bean
    public IUserHttpClient userClient(WebClient.Builder builder,
                                      @Value("${clients.users.base-url}") String baseUrl) {
        WebClient webClient = createWebClientWithBearerFromToken(builder, baseUrl);
        return createClient(webClient, IUserHttpClient.class);
    }

    @Bean
    public WebClient messagesWebClient(WebClient.Builder builder,
                                       @Value("${clients.messages.base-url}") String baseUrl) {
        return builder.baseUrl(baseUrl)
                // forwards the caller's bearer token, because food_mall_users requires authentication
                .filter(new ServletBearerExchangeFilterFunction())
                .build();
    }

    @Bean
    public INotificationHttpClient notificationClient(WebClient.Builder builder,
                                                      @Value("${clients.messages.base-url}") String baseUrl) {
        WebClient webClient = createWebClientWithBearerFromToken(builder, baseUrl);
        return createClient(webClient, INotificationHttpClient.class);
    }

    private static WebClient createWebClientWithBearerFromToken(WebClient.Builder builder, String baseUrl) {
        return builder.baseUrl(baseUrl)
                // forwards the caller's bearer token, because food_mall_users requires authentication
                .filter(new ServletBearerExchangeFilterFunction())
                .build();
    }

    private static <T> T createClient(WebClient webClient, Class<T> clientType) {
        HttpServiceProxyFactory factory = HttpServiceProxyFactory
                .builderFor(WebClientAdapter.create(webClient))
                .build();
        return factory.createClient(clientType);
    }
}
