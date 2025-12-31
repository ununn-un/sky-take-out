package com.sky.dto;

import com.sky.entity.User;
import lombok.Data;

import java.time.LocalDate;
import java.util.List;

@Data
public class UserDTO {
    //当前新增用户数量
    private Integer newUser;
    private LocalDate createTime;
}
