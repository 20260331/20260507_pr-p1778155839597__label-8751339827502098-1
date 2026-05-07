package com.library.entity;

import com.baomidou.mybatisplus.annotation.*;
import lombok.Data;

@Data
@TableName("reservations")
public class Reservation {

    @TableId(type = IdType.AUTO)
    private Long id;

    private Long userId;

    private Long bookId;

    private String status;

    private Integer queuePosition;

    @TableField(fill = FieldFill.INSERT)
    private String createdAt;

    @TableField(fill = FieldFill.INSERT_UPDATE)
    private String updatedAt;

    private String notifiedAt;

    @TableField(exist = false)
    private String username;

    @TableField(exist = false)
    private String bookTitle;

    @TableField(exist = false)
    private String bookAuthor;
}
