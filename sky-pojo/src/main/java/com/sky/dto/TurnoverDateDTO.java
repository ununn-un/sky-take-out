package com.sky.dto;

import lombok.Data;

import java.time.LocalDate;

@Data
public class TurnoverDateDTO {
    private LocalDate orderDate;
    private Double turnover;
}
