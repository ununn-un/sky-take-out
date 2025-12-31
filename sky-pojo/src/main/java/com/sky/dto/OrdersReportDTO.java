package com.sky.dto;


import lombok.Data;

import java.time.LocalDate;

@Data
public class OrdersReportDTO {
    //对应每天订单数
    private Integer orderCount;  // 对应 order_count
    //对应日期
    private LocalDate date;      // 对应 order_time
}
