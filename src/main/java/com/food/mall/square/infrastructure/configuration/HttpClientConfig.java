package com.food.mall.square.infrastructure.configuration;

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
    public WebClient usersWebClient(WebClient.Builder builder,
                                    @Value("${clients.users.base-url}") String baseUrl) {
        return builder.baseUrl(baseUrl)
                // forwards the caller's bearer token, because food_mall_users requires authentication
                .filter(new ServletBearerExchangeFilterFunction())
                .build();
    }

    @Bean
    public IUserHttpClient userClient(WebClient usersWebClient) {
        HttpServiceProxyFactory factory = HttpServiceProxyFactory
                .builderFor(WebClientAdapter.create(usersWebClient))
                .build();
        return factory.createClient(IUserHttpClient.class);
    }
}
