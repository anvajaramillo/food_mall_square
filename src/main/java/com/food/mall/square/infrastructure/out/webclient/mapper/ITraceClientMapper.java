package com.food.mall.square.infrastructure.out.webclient.mapper;

import com.food.mall.square.domain.model.TraceModel;
import com.food.mall.square.infrastructure.out.webclient.dto.request.TraceClientRequestDto;
import org.mapstruct.Mapper;
import org.mapstruct.ReportingPolicy;

import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;

@Mapper(componentModel = "spring",
        unmappedTargetPolicy = ReportingPolicy.ERROR)
public interface ITraceClientMapper {

    ZoneId ZONE_ID = ZoneId.of("America/Bogota");
    // fixed length on purpose: the dates are sort keys in DynamoDB, so toString() is never used
    DateTimeFormatter TRACE_DATE_FORMATTER = DateTimeFormatter.ofPattern("yyyy-MM-dd'T'HH:mm:ss.SSSSSSSSSXXX'['VV']'");

    // status is mapped with OrderStatus.name(), the English constant
    TraceClientRequestDto toRequest(TraceModel trace);

    // used by MapStruct for every LocalDateTime -> String field (initAt and endAt)
    default String toTraceDate(LocalDateTime dateTime) {
        return dateTime == null ? null : dateTime.atZone(ZONE_ID).format(TRACE_DATE_FORMATTER);
    }
}