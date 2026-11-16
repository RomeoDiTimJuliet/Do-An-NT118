package com.studyy.study.dto;

import jakarta.validation.Valid;

import java.util.List;

/** Đẩy hàng loạt từ lịch thiết bị: sự kiện mới/sửa và các externalId đã bị xoá. */
public record DeviceSyncRequest(

        @Valid
        List<DeviceEventRequest> events,

        List<String> deletedExternalIds
) {
}
