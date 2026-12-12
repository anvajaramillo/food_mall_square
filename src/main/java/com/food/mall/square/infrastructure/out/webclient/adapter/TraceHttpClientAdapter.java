package com.food.mall.square.infrastructure.out.webclient.adapter;

import com.food.mall.square.domain.model.TraceModel;
import com.food.mall.square.domain.spi.webclient.ITraceWebClientPort;
import com.food.mall.square.infrastructure.configuration.async.AsyncConfig;
import com.food.mall.square.infrastructure.out.webclient.http.ITraceHttpClient;
import com.food.mall.square.infrastructure.out.webclient.mapper.ITraceClientMapper;
import lombok.AllArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Component;

@Slf4j
@Component
@AllArgsConstructor
public class TraceHttpClientAdapter implements ITraceWebClientPort {

    private final ITraceClientMapper traceMapper;
    private final ITraceHttpClient traceClient;

    // Runs on the trace executor: the response to the user never waits for food_mall_traceability
    @Async(AsyncConfig.TRACE_EXECUTOR)
    @Override
    public void sendTrace(TraceModel trace) {
        try {
            traceClient.sendTrace(traceMapper.toRequest(trace));
        } catch (RuntimeException ex) {
            // 401, 4xx/5xx, service down, timeout: only logged, the status change already happened
            log.error("Traceability rejected the trace of order {} with status {}",
                    trace.getOrderId(), trace.getStatus(), ex);
        }
    }
}