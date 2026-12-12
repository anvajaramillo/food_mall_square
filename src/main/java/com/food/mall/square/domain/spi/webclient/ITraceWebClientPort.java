package com.food.mall.square.domain.spi.webclient;

import com.food.mall.square.domain.model.TraceModel;

public interface ITraceWebClientPort {

    // Fire and forget: the call is asynchronous and must never fail the caller
    void sendTrace(TraceModel trace);
}